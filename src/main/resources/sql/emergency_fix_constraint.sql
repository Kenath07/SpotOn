-- EMERGENCY FIX: Remove unique constraint blocking soft delete functionality
-- Run this immediately to fix the "Duplicate entry" error

-- Remove the problematic unique constraint
ALTER TABLE parking_lots DROP INDEX unique_location_floor;

-- Verify the constraint is removed
SHOW CREATE TABLE parking_lots;

-- This should now allow creating new lots at the same location as soft-deleted ones
-- The application logic in existsActiveByLocationAndFloorLevel() will handle uniqueness properly

SELECT 'Constraint removed successfully - you can now create new lots at deleted locations' as status;