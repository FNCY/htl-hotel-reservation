-- HTL: schemat bazy danych MVP (HTL-24, HTL-26)

CREATE TABLE users (
    id                    BIGSERIAL PRIMARY KEY,
    email                 VARCHAR(254) NOT NULL,
    password_hash         VARCHAR(255) NOT NULL,
    first_name            VARCHAR(100),
    last_name             VARCHAR(100),
    role                  VARCHAR(20)  NOT NULL,
    active                BOOLEAN      NOT NULL DEFAULT TRUE,
    failed_login_attempts INTEGER      NOT NULL DEFAULT 0,
    locked_until          TIMESTAMP WITH TIME ZONE,
    token_version         INTEGER      NOT NULL DEFAULT 0,
    created_at            TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_users_email UNIQUE (email)
);

CREATE TABLE rooms (
    id              BIGSERIAL PRIMARY KEY,
    number          VARCHAR(10)   NOT NULL,
    category        VARCHAR(20)   NOT NULL,
    max_guests      INTEGER       NOT NULL,
    price_per_night NUMERIC(10, 2) NOT NULL,
    area_m2         INTEGER,
    amenities       VARCHAR(500),
    photo_urls      VARCHAR(2000),
    active          BOOLEAN       NOT NULL DEFAULT TRUE,
    state           VARCHAR(30)   NOT NULL,
    CONSTRAINT uq_rooms_number UNIQUE (number),
    CONSTRAINT ck_rooms_guests CHECK (max_guests BETWEEN 1 AND 6),
    CONSTRAINT ck_rooms_price CHECK (price_per_night > 0)
);

CREATE TABLE reservations (
    id               BIGSERIAL PRIMARY KEY,
    number           VARCHAR(20)   NOT NULL,
    room_id          BIGINT        NOT NULL REFERENCES rooms (id),
    client_id        BIGINT        NOT NULL REFERENCES users (id),
    check_in         DATE          NOT NULL,
    check_out        DATE          NOT NULL,
    guests           INTEGER       NOT NULL,
    guest_first_name VARCHAR(100)  NOT NULL,
    guest_last_name  VARCHAR(100)  NOT NULL,
    guest_phone      VARCHAR(9)    NOT NULL,
    total_price      NUMERIC(10, 2) NOT NULL,
    status           VARCHAR(20)   NOT NULL,
    payment_method   VARCHAR(20),
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    checked_in_at    TIMESTAMP WITH TIME ZONE,
    checked_in_by    BIGINT REFERENCES users (id),
    checked_out_at   TIMESTAMP WITH TIME ZONE,
    CONSTRAINT uq_reservations_number UNIQUE (number),
    CONSTRAINT ck_reservations_dates CHECK (check_out > check_in)
);

CREATE INDEX ix_reservations_room_dates ON reservations (room_id, check_in, check_out);
CREATE INDEX ix_reservations_client ON reservations (client_id);

CREATE TABLE reservation_changes (
    id             BIGSERIAL PRIMARY KEY,
    reservation_id BIGINT       NOT NULL REFERENCES reservations (id),
    changed_by     BIGINT       NOT NULL REFERENCES users (id),
    changed_at     TIMESTAMP WITH TIME ZONE NOT NULL,
    description    VARCHAR(500) NOT NULL
);

CREATE SEQUENCE reservation_number_seq START WITH 1 INCREMENT BY 1;
