create table store_settings (
    id                   smallint     primary key check (id = 1),
    open                 boolean      not null default false,
    stock                bigint       not null default 0 check (stock >= 0),
    price_cents_per_unit bigint       not null default 100 check (price_cents_per_unit > 0),
    min_quantity         integer      not null default 1 check (min_quantity > 0),
    max_quantity         integer      not null default 1000 check (max_quantity >= min_quantity),
    closed_message       varchar(500) not null default 'A loja está fechada no momento. Volte mais tarde!'
);

insert into store_settings (id) values (1);

create table orders (
    id                          uuid         primary key,
    quantity                    integer      not null check (quantity > 0),
    amount_cents                bigint       not null check (amount_cents > 0),
    email                       varchar(254) not null,
    discord                     varchar(32)  not null,
    game_nick                   varchar(32)  not null,
    status                      varchar(20)  not null,
    stripe_payment_intent_id    varchar(255) unique,
    pix_copy_paste              text,
    pix_qr_image_url            text,
    pix_hosted_instructions_url text,
    client_ip                   varchar(45),
    expires_at                  timestamptz  not null,
    created_at                  timestamptz  not null,
    paid_at                     timestamptz,
    delivered_at                timestamptz
);

create index idx_orders_status_expires_at on orders (status, expires_at);

create table processed_webhook_events (
    event_id    varchar(255) primary key,
    type        varchar(100) not null,
    received_at timestamptz  not null
);
