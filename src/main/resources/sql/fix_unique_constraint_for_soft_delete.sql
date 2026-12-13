-- Migration to fix unique constraint for soft delete compatibility
-- This removes the problematic unique constraint and creates a partial unique index
-- that only applies to active (non-deleted) parking lots

-- Step 1: Drop the existing unique constraint
ALTER TABLE parking_lots DROP INDEX unique_location_floor;

-- Step 2: Create a partial unique index that only applies to active lots
-- This allows multiple soft-deleted lots at the same location but prevents
-- duplicate active lots at the same location
CREATE UNIQUE INDEX unique_active_location_floor 
ON parking_lots (location, floor_level) 
WHERE (is_deleted IS NULL OR is_deleted = FALSE);

-- Alternative for MySQL versions that don't support partial indexes:
-- We'll use a functional approach with a trigger or application-level checking
-- Since MySQL doesn't support WHERE clauses in unique indexes before 8.0.13,
-- we'll drop the constraint entirely and rely on application logic

-- For compatibility, let's just remove the constraint and rely on our service layer validation
-- The existsActiveByLocationAndFloorLevel() method in the repository handles this properly

-- Verification query - this should show the constraint is removed
SHOW CREATE TABLE parking_lots;

-- Test query - should return empty if no constraint conflicts
SELECT location, floor_level, COUNT(*) as count, 
       SUM(CASE WHEN (is_deleted IS NULL OR is_deleted = FALSE) THEN 1 ELSE 0 END) as active_count
FROM parking_lots 
GROUP BY location, floor_level 
HAVING active_count > 1;

COMMIT;