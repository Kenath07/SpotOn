-- Test script to verify the soft delete and recreation fix
-- This script demonstrates the problem and solution

-- 1. Check current state of parking lots
SELECT id, lot_name, location, floor_level, is_active, is_deleted, deleted_reason 
FROM parking_lots 
ORDER BY id;

-- 2. Example: If you had a deleted lot and want to create a new one at the same location
-- The old system would fail, but now it should work

-- Show any soft-deleted lots that might be blocking creation
SELECT id, lot_name, location, floor_level, is_deleted, deleted_at, deleted_reason
FROM parking_lots 
WHERE is_deleted = TRUE;

-- 3. Test query that the new repository method uses
-- This should only return active (non-deleted) lots
SELECT COUNT(*) as active_lots_at_location
FROM parking_lots 
WHERE location = 'Main Building' 
  AND floor_level = 'Ground Floor' 
  AND (is_deleted IS NULL OR is_deleted = FALSE);

-- 4. Test query that the old method was using (problematic)
-- This would include deleted lots and cause the creation to fail
SELECT COUNT(*) as all_lots_at_location_including_deleted
FROM parking_lots 
WHERE location = 'Main Building' 
  AND floor_level = 'Ground Floor';

-- 5. Verify that reservations are preserved for deleted lots
SELECT r.id, r.status, r.reservation_code, 
       CASE 
         WHEN pl.is_deleted = TRUE THEN '[DELETED] ' || pl.lot_name
         ELSE pl.lot_name 
       END as lot_status,
       r.notes
FROM reservations r
JOIN parking_slots ps ON r.parking_slot_id = ps.id
JOIN parking_lots pl ON ps.parking_lot_id = pl.id
WHERE pl.is_deleted = TRUE
ORDER BY r.created_at DESC;

-- Expected results:
-- 1. You should see the soft-deleted lot with is_deleted = TRUE
-- 2. active_lots_at_location should be 0 (allowing new creation)
-- 3. all_lots_at_location_including_deleted should be 1 (old problematic count)
-- 4. Reservations should show with LOCATION_UNAVAILABLE status and explanatory notes