ALTER TABLE revinfo
    ALTER COLUMN rev TYPE INTEGER;

DROP TABLE IF EXISTS users_aud;
DROP TABLE IF EXISTS wallets_aud;

CREATE TABLE users_aud
(
    id              UUID    NOT NULL,
    rev             INTEGER NOT NULL,
    revtype         SMALLINT,
    keycloak_id     VARCHAR(255),
    email           VARCHAR(255),
    full_name       VARCHAR(150),
    document_number VARCHAR(20),
    birth_date      DATE,
    user_status     VARCHAR(255),
    created_at      TIMESTAMP(6) WITHOUT TIME ZONE,
    updated_at      TIMESTAMP(6) WITHOUT TIME ZONE,
    last_login      TIMESTAMP(6) WITHOUT TIME ZONE,
    CONSTRAINT pk_users_aud PRIMARY KEY (id, rev),
    CONSTRAINT fk_users_aud_revinfo FOREIGN KEY (rev) REFERENCES revinfo (rev)
);

CREATE TABLE wallets_aud
(
    id         UUID    NOT NULL,
    rev        INTEGER NOT NULL,
    revtype    SMALLINT,
    user_id    UUID,
    balance    DECIMAL(19, 4),
    created_at TIMESTAMP(6) WITHOUT TIME ZONE,
    updated_at TIMESTAMP(6) WITHOUT TIME ZONE,
    CONSTRAINT pk_wallets_aud PRIMARY KEY (id, rev),
    CONSTRAINT fk_wallets_aud_revinfo FOREIGN KEY (rev) REFERENCES revinfo (rev)
);