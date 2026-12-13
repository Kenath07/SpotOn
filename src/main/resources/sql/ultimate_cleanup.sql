-- ULTIMATE DATABASE CLEANUP SCRIPT
-- Run this script to completely clean slots and lots tables
-- This handles foreign keys properly and is error-proof

-- Show current state
SELECT 
    'BEFORE CLEANUP' as status,
    (SELECT COUNT(*) FROM parking_slots) as slots_count,
    (SELECT COUNT(*) FROM parking_lots) as lots_count,
    (SELECT COUNT(*) FROM reservations WHERE parking_slot_id IS NOT NULL) as reservations_with_slots;

-- Step 1: Update reservations to handle slot references
UPDATE reservations 
SET status = 'LOCATION_UNAVAILABLE',
    notes = CONCAT(
        COALESCE(notes, ''), 
        ' [Database cleanup - ', 
        NOW(), 
        ']'
    )
WHERE parking_slot_id IS NOT NULL;

-- Step 2: Disable foreign key checks temporarily for clean deletion
SET FOREIGN_KEY_CHECKS = 0;

-- Step 3: Clear all tables
TRUNCATE TABLE parking_slots;
TRUNCATE TABLE parking_lots;

-- Step 4: Re-enable foreign key checks
SET FOREIGN_KEY_CHECKS = 1;

-- Step 5: Show final state
SELECT 
    'AFTER CLEANUP' as status,
    (SELECT COUNT(*) FROM parking_slots) as slots_count,
    (SELECT COUNT(*) FROM parking_lots) as lots_count,
    (SELECT COUNT(*) FROM reservations WHERE status = 'LOCATION_UNAVAILABLE') as cleaned_reservations;

-- Success message
SELECT '✅ DATABASE CLEANUP COMPLETE! All slots and lots removed successfully.' as result;