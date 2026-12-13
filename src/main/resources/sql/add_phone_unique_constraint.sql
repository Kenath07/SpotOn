-- Migration script to add unique constraint for phone numbers
-- Run this script to add unique constraint to the phone_number column in the users table

-- Step 1: Check for duplicate phone numbers before adding constraint
SELECT phone_number, COUNT(*) as count
FROM users 
WHERE phone_number IS NOT NULL AND phone_number != ''
GROUP BY phone_number 
HAVING COUNT(*) > 1;

-- If duplicates exist, you need to resolve them manually before proceeding
-- You can use the following query to see all duplicate entries:
-- SELECT * FROM users WHERE phone_number IN (
--     SELECT phone_number FROM users 
--     GROUP BY phone_number HAVING COUNT(*) > 1
-- ) ORDER BY phone_number;

-- Step 2: Add unique constraint for phone_number
-- Note: This will fail if there are duplicate phone numbers in the database
ALTER TABLE users 
ADD CONSTRAINT uk_users_phone_number UNIQUE (phone_number);

-- Step 3: Verify the constraint was added
SHOW INDEX FROM users WHERE Key_name = 'uk_users_phone_number';

-- Success message
SELECT 'Unique constraint for phone number has been successfully added to users table.' as status;