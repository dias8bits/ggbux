create table admin_account (
    id                  smallint     primary key check (id = 1),
    username            varchar(100) not null,
    password_hash       varchar(100) not null,
    token_version       bigint       not null default 0,
    password_changed_at timestamptz
);
