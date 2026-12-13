-- Clean up loyalty points records with invalid user IDs (user_id = 0 or non-existent users)
-- Run this to fix the issue where points were awarded to user_id=0

-- First, check if there are any records with user_id = 0
SELECT COUNT(*) as invalid_records_count FROM loyalty_points WHERE user_id = 0;

-- Delete loyalty points records with user_id = 0
DELETE FROM loyalty_points WHERE user_id = 0;

-- Verify the deletion
SELECT COUNT(*) as remaining_invalid_records FROM loyalty_points WHERE user_id = 0;

-- Check all loyalty points records to ensure they belong to valid users
SELECT lp.id, lp.user_id, u.username, lp.total_points, lp.points_reason, lp.created_at
FROM loyalty_points lp
LEFT JOIN users u ON lp.user_id = u.id
ORDER BY lp.created_at DESC;
