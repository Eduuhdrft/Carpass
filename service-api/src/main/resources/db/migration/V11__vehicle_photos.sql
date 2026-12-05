CREATE TABLE vehicle_photos (
    id          uuid        NOT NULL,
    workshop_id uuid        NOT NULL,
    vehicle_id  uuid        NOT NULL,
    image_url   text        NOT NULL,
    is_cover    boolean     NOT NULL DEFAULT false,
    sort_order  integer     NOT NULL DEFAULT 0,
    created_at  timestamp   NOT NULL DEFAULT now(),
    updated_at  timestamp,
    CONSTRAINT pk_vehicle_photos PRIMARY KEY (id),
    CONSTRAINT fk_vehicle_photos_workshop FOREIGN KEY (workshop_id) REFERENCES workshops (id),
    CONSTRAINT fk_vehicle_photos_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id) ON DELETE CASCADE
);

CREATE INDEX idx_vehicle_photos_workshop_vehicle
    ON vehicle_photos (workshop_id, vehicle_id, is_cover DESC, sort_order ASC, created_at ASC);
