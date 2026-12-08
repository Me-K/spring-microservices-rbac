-- Seed local demonstration accounts and upgrade the two original demo rows.
INSERT INTO users (first_name, last_name, email, password, role)
VALUES
    ('Admin', 'TP5', 'admin@tp5.local', '$2a$10$kElbYvU8QoE0gWhMvQa0hOgFsRK6qzpb5vhi4DCc0MdxNt2poo13u', 'ADMIN'),
    ('User', 'TP5', 'user@tp5.local', '$2a$10$/jaU2/M8U4WXpsyWWBacaOm1Jy1fBhdfjfA/Fma/qWVexlW0pQ9i6', 'USER')
ON CONFLICT (email) DO UPDATE SET password = EXCLUDED.password
WHERE users.password = CASE EXCLUDED.email
    WHEN 'admin@tp5.local' THEN 'admin123'
    WHEN 'user@tp5.local' THEN 'user123'
END;
