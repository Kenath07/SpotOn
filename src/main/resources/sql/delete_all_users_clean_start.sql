-- SQL Script to Delete All Users and Start Fresh
-- This script safely deletes all users by handling foreign key constraints in the correct order
-- Run this script in your MySQL database to clean all user data

-- Disable foreign key checks temporarily for faster deletion
SET FOREIGN_KEY_CHECKS = 0;

-- Step 1: Delete from tables that reference reservations
DELETE FROM inquiries WHERE reservation_id IS NOT NULL;
DELETE FROM feedback WHERE reservation_id IS NOT NULL;

-- Step 2: Delete all reservations (this will handle the foreign key to users, vehicles, parking_slots)
DELETE FROM reservations;

-- Step 3: Delete from vehicle subtype tables (these reference vehicles)
DELETE FROM cars;
DELETE FROM bikes; 
DELETE FROM jeeps;
DELETE FROM vans;

-- Step 4: Delete all vehicles (this references users)
DELETE FROM vehicles;

-- Step 5: Delete from tables that directly reference users
DELETE FROM inquiries;
DELETE FROM feedback;

-- Step 6: Reset any blocked parking slots
UPDATE parking_slots SET 
    is_blocked = FALSE, 
    blocked_until = NULL, 
    blocked_by_user_id = NULL 
WHERE blocked_by_user_id IS NOT NULL;

-- Step 7: Finally delete all users
DELETE FROM users;

-- Re-enable foreign key checks
SET FOREIGN_KEY_CHECKS = 1;

-- Reset auto-increment counters to start fresh with ID 1
ALTER TABLE users AUTO_INCREMENT = 1;
ALTER TABLE vehicles AUTO_INCREMENT = 1;
ALTER TABLE reservations AUTO_INCREMENT = 1;
ALTER TABLE inquiries AUTO_INCREMENT = 1;
ALTER TABLE feedback AUTO_INCREMENT = 1;

-- Verification queries (run these to confirm deletion)
-- SELECT COUNT(*) as user_count FROM users;
-- SELECT COUNT(*) as vehicle_count FROM vehicles;
-- SELECT COUNT(*) as reservation_count FROM reservations;
-- SELECT COUNT(*) as inquiry_count FROM inquiries;
-- SELECT COUNT(*) as feedback_count FROM feedback;

-- Success message
SELECT 'All users and related data have been successfully deleted. System is ready for fresh start.' as status;