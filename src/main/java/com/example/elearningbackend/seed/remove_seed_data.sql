-- Run this in query tool or pgAdmin to delete all the seed data

DELETE FROM courses WHERE instructor_id IN (
    SELECT id FROM instructor_profiles WHERE user_id IN (
        SELECT id FROM users WHERE email LIKE '%@demo.test'));
DELETE FROM audit_logs WHERE admin_id IN (SELECT id FROM users WHERE email LIKE '%@demo.test');
DELETE FROM users WHERE email LIKE '%@demo.test';