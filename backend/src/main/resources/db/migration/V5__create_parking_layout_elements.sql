create table parking_layout_elements (
                                         id uuid primary key,
                                         parking_level_id uuid not null,
                                         element_type varchar(32) not null,
                                         label varchar(255),
                                         x numeric(10, 3) not null,
                                         y numeric(10, 3) not null,
                                         display_width numeric(10, 3) not null,
                                         display_height numeric(10, 3) not null,
                                         rotation_deg numeric(8, 3) not null default 0,
                                         sort_order integer not null default 0,
                                         is_active boolean not null default true,
                                         created_at timestamp with time zone not null default now(),
                                         updated_at timestamp with time zone not null default now(),

                                         constraint fk_parking_layout_elements_level
                                             foreign key (parking_level_id) references parking_levels(id),

                                         constraint chk_parking_layout_elements_type
                                             check (element_type in ('ROAD', 'ENTRY', 'EXIT', 'GATE')),

                                         constraint chk_parking_layout_elements_positive_size
                                             check (display_width > 0 and display_height > 0)
);

create index idx_parking_layout_elements_level_id
    on parking_layout_elements(parking_level_id);
