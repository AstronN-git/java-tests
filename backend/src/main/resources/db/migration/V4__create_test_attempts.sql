ALTER TABLE tests ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

CREATE TABLE test_attempts (
    id UUID PRIMARY KEY,
    test_id UUID NOT NULL REFERENCES tests(id) ON DELETE CASCADE,
    participant_id UUID NOT NULL REFERENCES app_users(id),
    submission_id UUID NOT NULL,
    answers JSONB NOT NULL CHECK (jsonb_typeof(answers) = 'array'),
    correct_count INTEGER NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_attempt_submission UNIQUE (test_id, participant_id, submission_id)
);

CREATE INDEX idx_attempts_test_created_at ON test_attempts (test_id, created_at DESC, id DESC);
