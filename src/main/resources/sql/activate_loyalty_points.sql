-- Fix Script: Activate all inactive loyalty points records
-- This script will mark all inactive loyalty points as active so they appear in the tracking page

-- Step 1: Check current status
SELECT 'BEFORE UPDATE:' as status;
SELECT is_active, COUNT(*) as count FROM loyalty_points GROUP BY is_active;

-- Step 2: Activate all inactive loyalty points records
UPDATE loyalty_points 
SET is_active = TRUE 
WHERE is_active = FALSE OR is_active IS NULL;

-- Step 3: Verify the fix
SELECT 'AFTER UPDATE:' as status;
SELECT is_active, COUNT(*) as count FROM loyalty_points GROUP BY is_active;

-- Step 4: Display all loyalty points with user details
SELECT 'ALL LOYALTY POINTS NOW ACTIVE:' as status;
SELECT 
    lp.id,
    u.username,
    u.full_name,
    u.email,
    lp.total_points,
    lp.used_points,
    lp.remaining_points,
    lp.points_reason,
    lp.is_active,
    lp.created_at
FROM loyalty_points lp
JOIN users u ON lp.user_id = u.id
ORDER BY lp.created_at DESC;
