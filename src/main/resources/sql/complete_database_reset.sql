-- Complete Database Reset Script
-- This script will completely wipe the database and recreate it fresh
-- WARNING: This will delete ALL DATA permanently!

-- Step 1: Drop the entire database
DROP DATABASE IF EXISTS SpotOn_db;

-- Step 2: Create a fresh database
CREATE DATABASE SpotOn_db;

-- Step 3: Use the new database
USE SpotOn_db;

-- Step 4: Verify the database is empty
SHOW TABLES;

-- Expected result: Empty set (0.00 sec)

-- Success message
SELECT 'Database SpotOn_db has been completely reset and is ready for fresh setup!' as status;

-- NEXT STEPS:
-- 1. Restart your Spring Boot application
-- 2. Spring Boot will automatically create all tables with the latest schema
-- 3. Sample data will be inserted if configured in your schema files
-- 4. Your application will be ready with a completely fresh database

-- Optional: If you want to manually run schema files, uncomment below:
-- SOURCE /path/to/your/parking_system_schema.sql;
-- SOURCE /path/to/your/migration_files.sql;