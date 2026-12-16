

create table app_user (
id UUID primary key,

username text not null unique,

password_hash text not null,


--it determines what operations a user can perform
role text not null,



--it determines what document classification level a user can access
--suppose a person has clearance 1 then he can acesss all documents which fall under 0 and 1
--provided he also satisfy the group access
clearance smallint not null default 0,


--it tells if a person is active or not , suppose someone leaves the organization then we can simply do boolean false
--account will be disable but the data will be not lost
enabled boolean not null default true,


created_at TIMESTAMPTZ not null default now(),


--without this anyone can insert values like superadmin , but superadmin is no such role
--so we used used a check so that they can insert one among these 4
constraint chk_app_user_role
      CHECK (role IN ('USER', 'CONTRIBUTOR', 'ADMIN', 'AUDITOR'))

);


create table app_group(

id UUID primary key,

name text not null unique



);


--this is junction table , used to connect user with group
--table will be like
--U1---G1
--U2--G1
---U1---G4

CREATE TABLE user_group (

    user_id UUID NOT NULL,

    group_id UUID NOT NULL,



     --constraint is like a rule which postgres must enforce in database
     --foreign key is from this table, and it should refer to app.user.id , means there should exist same user_id in app.user
     --or else it will be rejected
     --once the user is removed , postgres also delete this relation, its purpose of on delete cascade
    CONSTRAINT fk_user_group_user
        FOREIGN KEY (user_id)
        REFERENCES app_user(id)
        ON DELETE CASCADE,


    CONSTRAINT fk_user_group_group
        FOREIGN KEY (group_id)
        REFERENCES app_group(id)
        ON DELETE CASCADE,


      --it tells like user_id and group_id relation must be unique , no two same should exist
    CONSTRAINT pk_user_group
        PRIMARY KEY (user_id, group_id)

);