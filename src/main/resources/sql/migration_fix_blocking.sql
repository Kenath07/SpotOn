-- Database migration to fix slot blocking issues
-- Run this script to update your existing database

-- Add missing columns to parking_slots table if they don't exist
ALTER TABLE parking_slots 
ADD COLUMN IF NOT EXISTS is_blocked BOOLEAN DEFAULT FALSE,
ADD COLUMN IF NOT EXISTS blocked_until TIMESTAMP NULL,
ADD COLUMN IF NOT EXISTS blocked_by_user_id BIGINT NULL;

-- Increase the size of slot_status column to handle longer enum values
ALTER TABLE parking_slots 
MODIFY COLUMN slot_status VARCHAR(20) DEFAULT 'AVAILABLE';

-- Add foreign key constraint for blocked_by_user_id if it doesn't exist
-- (This may fail if the constraint already exists - ignore the error)
ALTER TABLE parking_slots 
ADD CONSTRAINT fk_blocked_by_user 
FOREIGN KEY (blocked_by_user_id) REFERENCES users(id) ON DELETE SET NULL;

-- Create reservations table if it doesn't exist
CREATE TABLE IF NOT EXISTS reservations (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    vehicle_id BIGINT NOT NULL,
    parking_slot_id BIGINT NOT NULL,
    start_time TIMESTAMP NOT NULL,
    end_time TIMESTAMP NOT NULL,
    actual_start_time TIMESTAMP NULL,
    actual_end_time TIMESTAMP NULL,
    status VARCHAR(20) DEFAULT 'PENDING', -- PENDING, CONFIRMED, IN_PROGRESS, COMPLETED, CANCELLED
    estimated_cost DECIMAL(10,2) NOT NULL,
    final_cost DECIMAL(10,2) NULL,
    hourly_rate DECIMAL(10,2) NOT NULL,
    is_vip_section BOOLEAN DEFAULT FALSE,
    notes TEXT NULL,
    qr_code VARCHAR(255) NULL,
    reservation_code VARCHAR(50) UNIQUE NOT NULL,
    created_by_admin BOOLEAN DEFAULT FALSE,
    admin_user_id BIGINT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (vehicle_id) REFERENCES vehicles(id) ON DELETE CASCADE,
    FOREIGN KEY (parking_slot_id) REFERENCES parking_slots(id) ON DELETE CASCADE,
    INDEX idx_user_reservations (user_id),
    INDEX idx_slot_reservations (parking_slot_id),
    INDEX idx_reservation_time (start_time, end_time),
    INDEX idx_reservation_status (status)
);

-- Insert sample parking slots for testing (if not exists)
INSERT IGNORE INTO parking_slots (lot_id, slot_number, slot_section, slot_type, slot_row, slot_column) VALUES
-- Garden Area Parking (lot_id = 1)
(1, 'A01', 'BLOCK_A', 'REGULAR', 1, 1),
(1, 'A02', 'BLOCK_A', 'REGULAR', 1, 2),
(1, 'A03', 'BLOCK_A', 'DISABLED', 1, 3),
(1, 'A04', 'BLOCK_A', 'REGULAR', 1, 4),
(1, 'A05', 'BLOCK_A', 'ELECTRIC', 1, 5),
(1, 'B01', 'BLOCK_B', 'REGULAR', 2, 1),
(1, 'B02', 'BLOCK_B', 'REGULAR', 2, 2),
(1, 'B03', 'BLOCK_B', 'REGULAR', 2, 3),
(1, 'V01', 'VIP', 'REGULAR', 3, 1),
(1, 'V02', 'VIP', 'REGULAR', 3, 2);

-- Insert sample lot pricing (if not exists)
INSERT IGNORE INTO lot_pricing (parking_lot_id, is_vip_section, hourly_rate) VALUES
(1, FALSE, 150.00),  -- Regular rate for Garden Area
(1, TRUE, 300.00),   -- VIP rate for Garden Area
(2, FALSE, 200.00),  -- Regular rate for Building Ground Floor
(2, TRUE, 400.00),   -- VIP rate for Building Ground Floor
(3, FALSE, 180.00),  -- Regular rate for Building 1st Floor
(3, TRUE, 350.00);   -- VIP rate for Building 1st Floor

-- Clean up any expired slot blocks
UPDATE parking_slots 
SET is_blocked = FALSE, 
    blocked_until = NULL, 
    blocked_by_user_id = NULL, 
    slot_status = 'AVAILABLE'
WHERE is_blocked = TRUE 
  AND blocked_until IS NOT NULL 
  AND blocked_until < NOW();

COMMIT;