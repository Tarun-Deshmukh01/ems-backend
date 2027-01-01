CREATE TABLE token_session (
    id UUID PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES ems_users(id) ON DELETE CASCADE,
    refresh_hash VARCHAR(44) NOT NULL UNIQUE,
    access_id VARCHAR(36) NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX token_user_idx ON token_session(user_id);
CREATE INDEX token_expiry_idx ON token_session(expires_at);
ALTER TABLE ems_users ADD COLUMN credential_version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE token_session ADD COLUMN credential_version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE ems_users ADD COLUMN row_version BIGINT NOT NULL DEFAULT 0;
