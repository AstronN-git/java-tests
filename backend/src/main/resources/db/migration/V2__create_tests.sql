CREATE TABLE tests (
    id UUID PRIMARY KEY,
    author_id UUID NOT NULL REFERENCES app_users(id),
    title VARCHAR(200) NOT NULL,
    questions JSONB NOT NULL CHECK (jsonb_typeof(questions) = 'array'),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);
