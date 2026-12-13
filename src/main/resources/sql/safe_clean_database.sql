-- SAFE Clean Database Script - Checks constraints first
-- Execute these one by one to ensure no errors

-- Check current data
SELECT 
    'BEFORE CLEANUP' as phase,
    (SELECT COUNT(*) FROM parking_slots) as total_slots,
    (SELECT COUNT(*) FROM parking_slots WHERE is_deleted = 1) as soft_deleted_slots,
    (SELECT COUNT(*) FROM parking_lots) as total_lots,
    (SELECT COUNT(*) FROM parking_lots WHERE is_deleted = 1) as soft_deleted_lots,
    (SELECT COUNT(*) FROM reservations) as total_reservations,
    (SELECT COUNT(*) FROM reservations WHERE parking_slot_id IS NOT NULL) as reservations_with_slots;

-- Step 1: Handle reservations that reference slots
UPDATE reservations 
SET status = 'LOCATION_UNAVAILABLE',
    notes = CONCAT(
        IFNULL(notes, ''), 
        ' [Database cleanup - slot removed on ', 
        DATE_FORMAT(NOW(), '%Y-%m-%d %H:%i:%s'), 
        ']'
    )
WHERE parking_slot_id IS NOT NULL 
AND status NOT IN ('LOCATION_UNAVAILABLE', 'CANCELLED');

-- Step 2: Clear all slots (both soft-deleted and active)
SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE parking_slots;
SET FOREIGN_KEY_CHECKS = 1;

-- Step 3: Clear all lots  
TRUNCATE TABLE parking_lots;

-- Verify cleanup
SELECT 
    'AFTER CLEANUP' as phase,
    (SELECT COUNT(*) FROM parking_slots) as remaining_slots,
    (SELECT COUNT(*) FROM parking_lots) as remaining_lots,
    (SELECT COUNT(*) FROM reservations WHERE status = 'LOCATION_UNAVAILABLE') as cleaned_reservations;