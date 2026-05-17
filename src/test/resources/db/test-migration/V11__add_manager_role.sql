ALTER TABLE users
    DROP CONSTRAINT chk_users_role;

ALTER TABLE users
    ADD CONSTRAINT chk_users_role
        CHECK (role IN ('SUPER_ADMIN', 'INSTITUTE_ADMIN', 'MANAGER', 'TEACHER', 'STUDENT'));
