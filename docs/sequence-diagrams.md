# SecureRAG Gateway — Sequence Diagrams

As-built sequence diagrams for the implemented authentication, authorization, and dev-seeding flows on branch `jpa-migration` (commit `5a8f182`).

GitHub, VS Code (with Mermaid preview), and IntelliJ Markdown render these Mermaid diagrams natively.

---

## 1. Login Flow (`POST /api/v1/auth/login`)

```mermaid
sequenceDiagram
    autonumber
    actor Client
    participant Filter as SecurityFilterChain
    participant Ctrl as AuthController
    participant Advice as GlobalExceptionHandler
    participant AuthSvc as AuthService
    participant AuthMgr as AuthenticationManager
    participant UDS as AppUserDetailsService
    participant Repo as UserRepository
    participant DB as PostgreSQL
    participant Enc as BCryptPasswordEncoder
    participant JwtSvc as JwtTokenService

    Client->>Filter: POST /api/v1/auth/login {username, password}
    Note over Filter: permitAll() — skips Bearer JWT check
    Filter->>Ctrl: forward request

    alt Blank or unreadable LoginRequest (@Valid)
        Ctrl-->>Advice: MethodArgumentNotValidException / HttpMessageNotReadableException
        Advice-->>Client: 400 Bad Request {"error":"Invalid request"}
    else Valid JSON shape
        Ctrl->>AuthSvc: login(request)
        AuthSvc->>AuthMgr: authenticate(unauthenticated token)
        AuthMgr->>UDS: loadUserByUsername(username)
        UDS->>Repo: findByUsername(username)
        Repo->>DB: SELECT ... FROM app_user WHERE username = ?
        DB-->>Repo: AppUser row or empty
        Repo-->>UDS: Optional<AppUser>

        alt User not found
            UDS-->>AuthMgr: UsernameNotFoundException
            AuthMgr-->>AuthSvc: BadCredentialsException
            AuthSvc-->>Advice: InvalidCredentialsException
            Advice-->>Client: 401 Unauthorized {"error":"Invalid username or password"}
        else User found
            UDS-->>AuthMgr: AppUserDetails (id, role, passwordHash, enabled)
            AuthMgr->>Enc: matches(rawPassword, passwordHash)
            Enc-->>AuthMgr: true / false

            alt Wrong password or enabled = false
                AuthMgr-->>AuthSvc: AuthenticationException
                AuthSvc-->>Advice: InvalidCredentialsException
                Advice-->>Client: 401 Unauthorized {"error":"Invalid username or password"}
            else Authenticated
                AuthMgr-->>AuthSvc: Authentication (principal = AppUserDetails)
                AuthSvc->>JwtSvc: issueToken(id, role)
                Note over JwtSvc: HS256 JWT with only sub (UUID), role, iat, exp (900s)
                JwtSvc-->>AuthSvc: signed accessToken
                AuthSvc-->>Ctrl: LoginResponse(accessToken, "Bearer", 900)
                Ctrl-->>Client: 200 OK LoginResponse
            end
        end
    end
```

---

## 2. Protected Request Flow with Live DB Group Loading (`GET /api/v1/users/me`)

```mermaid
sequenceDiagram
    autonumber
    actor Client
    participant Bearer as BearerTokenAuthenticationFilter
    participant Decoder as NimbusJwtDecoder (HS256)
    participant Conv as DatabaseJwtAuthenticationConverter
    participant Repo as UserRepository
    participant DB as PostgreSQL
    participant AuthZ as AuthorizationFilter
    participant Ctrl as UserController

    Client->>Bearer: GET /api/v1/users/me (Authorization: Bearer <jwt>)

    alt Missing or malformed Authorization header
        Bearer-->>Client: 401 Unauthorized
    else Bearer token present
        Bearer->>Decoder: decode(token)
        Note over Decoder: Verifies HS256 signature (pinned) and exp timestamp

        alt Tampered signature, wrong alg, or expired token
            Decoder-->>Bearer: JwtException
            Bearer-->>Client: 401 Unauthorized
        else Valid JWT
            Decoder-->>Bearer: Jwt (sub, role, iat, exp)
            Bearer->>Conv: convert(jwt)
            Note over Conv: Validates sub is UUID and role claim is non-blank
            Conv->>Repo: findById(userId)
            Repo->>DB: Query 1: SELECT ... FROM app_user WHERE id = ?
            DB-->>Repo: AppUser row or empty
            Repo-->>Conv: Optional<AppUser>

            alt User missing or enabled = false
                Conv-->>Bearer: InvalidBearerTokenException
                Bearer-->>Client: 401 Unauthorized
            else User active
                Conv->>Repo: findGroupNamesByUserId(userId)
                Repo->>DB: Query 2: JPQL JOIN app_user / user_group / app_group
                DB-->>Repo: List<String> group names (live)
                Repo-->>Conv: groups
                Note over Conv: Builds AuthenticatedUser + ROLE_<user.role> (no passwordHash)
                Conv-->>Bearer: UsernamePasswordAuthenticationToken
                Bearer->>AuthZ: continue filter chain
                AuthZ->>Ctrl: me(@AuthenticationPrincipal AuthenticatedUser)
                Note over Ctrl: Calls UserMeResponse.from(user)
                Ctrl-->>Client: 200 OK UserMeResponse (id, username, role, clearance, groups)
            end
        end
    end
```

---

## 3. Admin-Only Authorization Flow (`GET /api/v1/admin/users`)

```mermaid
sequenceDiagram
    autonumber
    actor Client
    participant Security as Bearer Filter + Converter
    participant AuthZ as AuthorizationFilter
    participant Ctrl as AdminController
    participant Svc as UserAdminService
    participant Repo as UserRepository
    participant DB as PostgreSQL

    Client->>Security: GET /api/v1/admin/users (Authorization: Bearer <jwt>)

    alt Missing, invalid, tampered, expired JWT or disabled user
        Security-->>Client: 401 Unauthorized
    else Valid JWT & active user
        Security->>AuthZ: Authentication (ROLE_<user.role>)
        Note over AuthZ: Rule: /api/v1/admin/** requires hasRole("ADMIN")

        alt Caller role != ADMIN (e.g. alice with ROLE_USER)
            AuthZ-->>Client: 403 Forbidden
        else Caller has ROLE_ADMIN (e.g. dave)
            AuthZ->>Ctrl: listUsers()
            Ctrl->>Svc: listUsers()
            Note over Svc: @Transactional(readOnly = true) (open-in-view=false)
            Svc->>Repo: findAllByOrderByUsernameAsc()
            Repo->>DB: SELECT ... FROM app_user ORDER BY username
            DB-->>Repo: List<AppUser>
            Repo-->>Svc: List<AppUser>
            Note over Svc: Maps each entity via AdminUserSummary.from(user) (omits passwordHash)
            Svc-->>Ctrl: List<AdminUserSummary>
            Ctrl-->>Client: 200 OK List<AdminUserSummary>
        end
    end
```

---

## 4. Dev-Only Startup & User Seeding (`@Profile("dev")`)

```mermaid
sequenceDiagram
    autonumber
    participant Boot as Spring Boot Startup
    participant JwtCfg as JwtConfig
    participant Flyway as Flyway
    participant Hib as Hibernate (JPA)
    participant Seeder as DevUserSeeder
    participant Props as DevSeedProperties
    participant Enc as BCryptPasswordEncoder
    participant DB as PostgreSQL

    Boot->>JwtCfg: create SecretKey / JwtEncoder / JwtDecoder
    Note over JwtCfg: Fails fast if JWT_SECRET is blank or < 32 UTF-8 bytes
    Boot->>Flyway: run migrations (V1__init.sql, V2__users_groups.sql)
    Flyway->>DB: ensure vector ext, app_user, app_group, user_group
    DB-->>Flyway: schema up to date
    Boot->>Hib: initialize EntityManagerFactory (ddl-auto=validate)
    Hib->>DB: validate AppUser, AppGroup, user_group mappings
    DB-->>Hib: valid

    opt Active profile includes "dev"
        Boot->>Seeder: run(ApplicationArguments)
        Seeder->>DB: JdbcTemplate INSERT app_group ... ON CONFLICT DO NOTHING (hr, finance, engineering)
        loop For each persona (alice, bob, carol, dave, erin, mallory)
            Seeder->>Props: resolvePassword(username)
            Props-->>Seeder: env var password (fails fast if missing)
            Seeder->>Enc: encode(rawPassword)
            Enc-->>Seeder: bcrypt hash
            Seeder->>DB: JdbcTemplate INSERT app_user ... ON CONFLICT (username) DO UPDATE
            Seeder->>DB: JdbcTemplate INSERT user_group ... ON CONFLICT DO NOTHING
        end
    end

    Boot-->>Boot: Ready to accept HTTP requests
```
