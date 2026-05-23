CREATE TABLE workers (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hostname        VARCHAR(255) NOT NULL,
    status          VARCHAR(50)  NOT NULL DEFAULT 'ACTIVE',
    registered_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    last_heartbeat  TIMESTAMPTZ
);
