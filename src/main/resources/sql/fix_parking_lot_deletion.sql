-- Emergency fix for parking lot deletion foreign key constraint issue
-- This script will remove all reservations that are blocking parking lot deletion

-- Step 1: Identify which parking lot is causing issues (replace 'Garden Area' with your lot name)
SET @lot_name = 'Garden Area';

-- Step 2: Find the lot ID
SELECT @lot_id := id FROM parking_lots WHERE location = @lot_name OR name = @lot_name;

-- Step 3: Show reservations that will be deleted
SELECT 
    r.id as reservation_id,
    r.status,
    r.created_at,
    ps.slot_number,
    pl.name as lot_name,
    pl.location as lot_location
FROM reservations r
JOIN parking_slots ps ON r.parking_slot_id = ps.id  
JOIN parking_lots pl ON ps.parking_lot_id = pl.id
WHERE pl.id = @lot_id;

-- Step 4: Delete all reservations for this parking lot
DELETE r FROM reservations r
JOIN parking_slots ps ON r.parking_slot_id = ps.id  
JOIN parking_lots pl ON ps.parking_lot_id = pl.id
WHERE pl.id = @lot_id;

-- Step 5: Verify deletion
SELECT 'Reservations remaining for this lot:' as message, COUNT(*) as count
FROM reservations r
JOIN parking_slots ps ON r.parking_slot_id = ps.id  
JOIN parking_lots pl ON ps.parking_lot_id = pl.id
WHERE pl.id = @lot_id;

-- Step 6: Now you should be able to delete the parking lot through the UI
SELECT 'You can now delete the parking lot through the admin interface' as status;