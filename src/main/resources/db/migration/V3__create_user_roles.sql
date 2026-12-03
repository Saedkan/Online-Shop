CREATE TABLE app_user_role (
                               user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
                               role    VARCHAR(32) NOT NULL,
                               PRIMARY KEY (user_id, role)
);