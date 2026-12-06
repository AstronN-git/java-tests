CREATE TABLE app_users (
    id UUID PRIMARY KEY,
    login VARCHAR(64) NOT NULL,
    password_hash VARCHAR(60) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_app_users_login UNIQUE (login)
);
