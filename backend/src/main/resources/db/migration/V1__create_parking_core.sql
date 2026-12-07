create table parking_lots (
                              id uuid primary key,
                              code varchar(64) not null,
                              name varchar(255) not null,
                              address varchar(500),
                              is_default boolean not null default false,
                              is_active boolean not null default true,
                              created_at timestamp with time zone not null default now(),
                              updated_at timestamp with time zone not null default now(),

                              constraint uq_parking_lots_code unique (code)
);

create table parking_levels (
                                id uuid primary key,
                                parking_lot_id uuid not null,
                                code varchar(64) not null,
                                name varchar(255) not null,
                                level_type varchar(32) not null,
                                sort_order integer not null default 0,
                                scheme_width numeric(10, 3) not null,
                                scheme_height numeric(10, 3) not null,
                                background_image_url varchar(1000),
                                is_active boolean not null default true,
                                created_at timestamp with time zone not null default now(),
                                updated_at timestamp with time zone not null default now(),

                                constraint fk_parking_levels_lot
                                    foreign key (parking_lot_id) references parking_lots(id),

                                constraint uq_parking_levels_lot_code
                                    unique (parking_lot_id, code),

                                constraint chk_parking_levels_type
                                    check (level_type in ('SURFACE', 'UNDERGROUND', 'MULTI_LEVEL'))
);

create table parking_spots (
                               id uuid primary key,
                               parking_level_id uuid not null,
                               code varchar(64) not null,
                               zone_code varchar(64),
                               spot_type varchar(32) not null,
                               placement_type varchar(32) not null,
                               width_meters numeric(8, 3) not null,
                               length_meters numeric(8, 3) not null,
                               x numeric(10, 3) not null,
                               y numeric(10, 3) not null,
                               display_width numeric(10, 3) not null,
                               display_height numeric(10, 3) not null,
                               rotation_deg numeric(8, 3) not null default 0,
                               is_active boolean not null default true,
                               created_at timestamp with time zone not null default now(),
                               updated_at timestamp with time zone not null default now(),

                               constraint fk_parking_spots_level
                                   foreign key (parking_level_id) references parking_levels(id),

                               constraint uq_parking_spots_level_code
                                   unique (parking_level_id, code),

                               constraint chk_parking_spots_type
                                   check (spot_type in ('STANDARD', 'LARGE', 'BUS', 'SERVICE')),

                               constraint chk_parking_spots_placement
                                   check (placement_type in ('PERPENDICULAR', 'PARALLEL', 'BUS', 'SERVICE')),

                               constraint chk_parking_spots_positive_size
                                   check (
                                       width_meters > 0
                                           and length_meters > 0
                                           and display_width > 0
                                           and display_height > 0
                                       )
);

create index idx_parking_levels_lot_id
    on parking_levels(parking_lot_id);

create index idx_parking_spots_level_id
    on parking_spots(parking_level_id);

create index idx_parking_spots_zone_code
    on parking_spots(zone_code);