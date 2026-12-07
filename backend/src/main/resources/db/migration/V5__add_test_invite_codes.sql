ALTER TABLE tests ADD COLUMN invite_code VARCHAR(12);
ALTER TABLE tests ADD CONSTRAINT uk_tests_invite_code UNIQUE (invite_code);

DO $$
DECLARE
    test_id UUID;
BEGIN
    FOR test_id IN SELECT id FROM tests LOOP
        LOOP
            BEGIN
                UPDATE tests
                SET invite_code = upper(substr(replace(gen_random_uuid()::text, '-', ''), 1, 12))
                WHERE id = test_id;
                EXIT;
            EXCEPTION WHEN unique_violation THEN
                NULL;
            END;
        END LOOP;
    END LOOP;
END;
$$;

ALTER TABLE tests ALTER COLUMN invite_code SET NOT NULL;
