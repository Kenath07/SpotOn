-- Unblock all parking slots that have expired blocked_until times
-- This is an emergency script to fix stuck blocked slots

UPDATE parking_slots 
SET 
    slot_status = 'AVAILABLE',
    is_blocked = 0,
    blocked_until = NULL,
    blocked_by_user_id = NULL,
    updated_at = NOW()
WHERE 
    slot_status = 'BLOCKED' 
    AND blocked_until IS NOT NULL 
    AND blocked_until < NOW();

-- Show the slots that were updated
SELECT 
    id,
    slot_number,
    slot_status,
    blocked_until,
    TIMESTAMPDIFF(MINUTE, blocked_until, NOW()) AS minutes_expired
FROM parking_slots 
WHERE 
    slot_status = 'AVAILABLE' 
    AND updated_at > DATE_SUB(NOW(), INTERVAL 1 MINUTE);