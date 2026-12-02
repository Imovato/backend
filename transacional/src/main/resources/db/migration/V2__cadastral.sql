ALTER TABLE accommodation RENAME COLUMN guest_capacity TO max_occupancy;

ALTER TABLE accommodation
    ALTER COLUMN price TYPE numeric(12,2) USING round(price::numeric, 2),
    ADD COLUMN title character varying(255),
    ADD COLUMN description text,
    ADD COLUMN type character varying(20),
    ADD COLUMN city character varying(255),
    ADD COLUMN state character varying(255),
    ADD COLUMN neighborhood character varying(255),
    ADD COLUMN address character varying(255),
    ADD COLUMN zip_code character varying(255),
    ADD COLUMN street_number integer NOT NULL DEFAULT 0,
    ADD COLUMN room_count integer NOT NULL DEFAULT 0,
    ADD COLUMN bathroom_count integer NOT NULL DEFAULT 0,
    ADD COLUMN image_count integer NOT NULL DEFAULT 0,
    ADD COLUMN allows_pets boolean NOT NULL DEFAULT false,
    ADD COLUMN allows_children boolean NOT NULL DEFAULT false,
    ADD COLUMN is_shared_hosting boolean NOT NULL DEFAULT false,
    ADD COLUMN is_authorized_announcement boolean NOT NULL DEFAULT false,
    ADD COLUMN host_id character varying(255),
    ADD CONSTRAINT accommodation_type_check CHECK (type IS NULL OR type IN ('APARTMENT', 'HOUSE')),
    ADD CONSTRAINT fk_accommodation_host FOREIGN KEY (host_id) REFERENCES users(id);

CREATE TABLE accommodation_images (
    accommodation_id character varying(255) NOT NULL,
    position integer NOT NULL,
    url text,
    CONSTRAINT accommodation_images_pkey PRIMARY KEY (accommodation_id, position),
    CONSTRAINT fk_accommodation_images FOREIGN KEY (accommodation_id) REFERENCES accommodation(id) ON DELETE CASCADE
);

CREATE INDEX idx_accommodation_search ON accommodation (status, city, state, type);
CREATE INDEX idx_accommodation_price ON accommodation (price);
CREATE UNIQUE INDEX uq_house_address ON accommodation (zip_code, street_number) WHERE type = 'HOUSE';

ALTER TABLE users
    ADD COLUMN user_name character varying(255),
    ADD COLUMN cpf character varying(32),
    ADD COLUMN password character varying(100),
    ADD COLUMN creation_date timestamp(6) without time zone,
    ADD COLUMN last_update_date timestamp(6) without time zone;

CREATE UNIQUE INDEX uq_users_email ON users (email);
CREATE UNIQUE INDEX uq_users_user_name ON users (user_name);
CREATE UNIQUE INDEX uq_users_cpf ON users (cpf);
