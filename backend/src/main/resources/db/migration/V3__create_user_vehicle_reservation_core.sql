create extension if not exists "uuid-ossp";
create extension if not exists btree_gist;

create table users (
                       id uuid primary key,
                       email varchar(255) not null,
                       password_hash varchar(255) not null,
                       full_name varchar(255) not null,
                       phone varchar(64),
                       department varchar(255),
                       is_active boolean not null default true,
                       created_at timestamp with time zone not null default now(),
                       updated_at timestamp with time zone not null default now()
);

create unique index uq_users_email_lower
    on users (lower(email));

create table roles (
                       id uuid primary key,
                       code varchar(64) not null,
                       name varchar(255) not null,
                       description varchar(500),
                       is_active boolean not null default true,
                       created_at timestamp with time zone not null default now(),
                       updated_at timestamp with time zone not null default now(),

                       constraint uq_roles_code unique (code)
);

create table user_roles (
                            user_id uuid not null,
                            role_id uuid not null,
                            created_at timestamp with time zone not null default now(),

                            constraint pk_user_roles primary key (user_id, role_id),

                            constraint fk_user_roles_user
                                foreign key (user_id) references users(id),

                            constraint fk_user_roles_role
                                foreign key (role_id) references roles(id)
);

create table vehicles (
                          id uuid primary key,
                          user_id uuid not null,
                          license_plate varchar(32) not null,
                          brand varchar(128),
                          model varchar(128),
                          width_meters numeric(8, 3) not null,
                          length_meters numeric(8, 3) not null,
                          height_meters numeric(8, 3),
                          is_active boolean not null default true,
                          created_at timestamp with time zone not null default now(),
                          updated_at timestamp with time zone not null default now(),

                          constraint fk_vehicles_user
                              foreign key (user_id) references users(id),

                          constraint uq_vehicles_user_license_plate
                              unique (user_id, license_plate),

                          constraint uq_vehicles_id_user
                              unique (id, user_id),

                          constraint chk_vehicles_positive_size
                              check (
                                  width_meters > 0
                                      and length_meters > 0
                                      and (height_meters is null or height_meters > 0)
                                  )
);

create table reservations (
                              id uuid primary key,
                              user_id uuid not null,
                              vehicle_id uuid not null,
                              parking_spot_id uuid not null,
                              starts_at timestamp with time zone not null,
                              ends_at timestamp with time zone not null,
                              status varchar(32) not null,
                              created_by_user_id uuid not null,
                              cancelled_at timestamp with time zone,
                              cancel_reason varchar(500),
                              created_at timestamp with time zone not null default now(),
                              updated_at timestamp with time zone not null default now(),

                              constraint fk_reservations_user
                                  foreign key (user_id) references users(id),

                              constraint fk_reservations_vehicle_user
                                  foreign key (vehicle_id, user_id) references vehicles(id, user_id),

                              constraint fk_reservations_spot
                                  foreign key (parking_spot_id) references parking_spots(id),

                              constraint fk_reservations_created_by_user
                                  foreign key (created_by_user_id) references users(id),

                              constraint chk_reservations_status
                                  check (status in ('RESERVED', 'CANCELLED', 'COMPLETED', 'EXPIRED')),

                              constraint chk_reservations_period
                                  check (starts_at < ends_at)
);

alter table reservations
    add constraint ex_reservations_spot_reserved_period
        exclude using gist (
            parking_spot_id with =,
            tstzrange(starts_at, ends_at, '[)') with &&
        )
        where (status = 'RESERVED');

create index idx_user_roles_role_id
    on user_roles(role_id);

create index idx_vehicles_user_id
    on vehicles(user_id);

create index idx_reservations_user_id
    on reservations(user_id);

create index idx_reservations_vehicle_id
    on reservations(vehicle_id);

create index idx_reservations_spot_id
    on reservations(parking_spot_id);

create index idx_reservations_period
    on reservations(starts_at, ends_at);

insert into roles (id, code, name, description, is_active)
values
    (
        uuid_generate_v5('00000000-0000-0000-0000-000000000000'::uuid, 'role:TEACHER'),
        'TEACHER',
        'Преподаватель',
        'Пользователь, который может бронировать парковочное место для своего транспортного средства.',
        true
    ),
    (
        uuid_generate_v5('00000000-0000-0000-0000-000000000000'::uuid, 'role:TECHNICAL_STAFF'),
        'TECHNICAL_STAFF',
        'Технический работник',
        'Пользователь, который может бронировать парковочное место для своего транспортного средства.',
        true
    ),
    (
        uuid_generate_v5('00000000-0000-0000-0000-000000000000'::uuid, 'role:PARKING_ADMIN'),
        'PARKING_ADMIN',
        'Администратор парковки',
        'Пользователь, который управляет парковочными местами и специальными бронированиями.',
        true
    );
