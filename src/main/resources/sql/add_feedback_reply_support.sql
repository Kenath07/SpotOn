-- Add feedback reply support columns to feedback table
-- Run this migration to add support for admin feedback responses

ALTER TABLE feedback ADD COLUMN support_response TEXT;
ALTER TABLE feedback ADD COLUMN support_staff_name VARCHAR(255);
ALTER TABLE feedback ADD COLUMN responded_at TIMESTAMP;
