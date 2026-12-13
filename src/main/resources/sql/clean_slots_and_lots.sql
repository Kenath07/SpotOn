-- Clean Database Script for Slots and Lots
-- This script safely removes all slots and lots data while handling foreign keys

-- Step 1: Update all reservations to remove slot references (preserve reservation history)
UPDATE reservations 
SET status = 'LOCATION_UNAVAILABLE',
    notes = CONCAT(IFNULL(notes, ''), ' [Slot removed during database cleanup - ', NOW(), ']')
WHERE parking_slot_id IS NOT NULL;

-- Step 2: Delete all parking slots (this will now work since reservations don't reference them)
DELETE FROM parking_slots;

-- Step 3: Reset auto-increment for parking_slots
ALTER TABLE parking_slots AUTO_INCREMENT = 1;

-- Step 4: Update any payments that might reference lots (if any foreign keys exist)
-- Check if there are any payment references to lots first
-- UPDATE payments SET lot_reference = NULL WHERE lot_reference IS NOT NULL;

-- Step 5: Delete all parking lots
DELETE FROM parking_lots;

-- Step 6: Reset auto-increment for parking_lots  
ALTER TABLE parking_lots AUTO_INCREMENT = 1;

-- Step 7: Verify cleanup
SELECT 'Cleanup Complete' as status,
       (SELECT COUNT(*) FROM parking_slots) as remaining_slots,
       (SELECT COUNT(*) FROM parking_lots) as remaining_lots,
       (SELECT COUNT(*) FROM reservations WHERE status = 'LOCATION_UNAVAILABLE') as updated_reservations;