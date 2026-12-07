create table user_parking_lot_access (
    id uuid primary key,
    user_id uuid not null,
    parking_lot_id uuid not null,
    granted_by_user_id uuid,
    created_at timestamp with time zone not null default now(),

    constraint fk_user_parking_lot_access_user
        foreign key (user_id) references users(id) on delete cascade,

    constraint fk_user_parking_lot_access_lot
        foreign key (parking_lot_id) references parking_lots(id) on delete cascade,

    constraint fk_user_parking_lot_access_granted_by
        foreign key (granted_by_user_id) references users(id) on delete set null,

    constraint uq_user_parking_lot_access_user_lot
        unique (user_id, parking_lot_id)
);

create index idx_user_parking_lot_access_user_id
    on user_parking_lot_access(user_id);

create index idx_user_parking_lot_access_parking_lot_id
    on user_parking_lot_access(parking_lot_id);
