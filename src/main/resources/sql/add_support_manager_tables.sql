-- Migration script to add feedback and inquiry tables to SpotOn database
-- Date: 2025-09-21
-- Description: Support manager functionality - feedback and inquiries

-- ======================================
-- 1. CREATE FEEDBACK TABLE
-- ======================================

CREATE TABLE IF NOT EXISTS feedback (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reservation_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    rating INT NOT NULL CHECK (rating >= 1 AND rating <= 5),
    title VARCHAR(200) NOT NULL,
    comment TEXT,
    category ENUM(
        'PARKING_EXPERIENCE',
        'FACILITY_CLEANLINESS', 
        'STAFF_SERVICE',
        'APP_EXPERIENCE',
        'PRICING',
        'SECURITY',
        'ACCESSIBILITY',
        'OTHER'
    ) NOT NULL,
    parking_lot_name VARCHAR(255),
    slot_number VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    -- Foreign key constraints
    CONSTRAINT fk_feedback_reservation FOREIGN KEY (reservation_id) REFERENCES reservations(id) ON DELETE CASCADE,
    CONSTRAINT fk_feedback_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    
    -- Unique constraint - one feedback per reservation
    CONSTRAINT uk_feedback_reservation UNIQUE (reservation_id),
    
    -- Indexes for performance
    INDEX idx_feedback_user (user_id),
    INDEX idx_feedback_rating (rating),
    INDEX idx_feedback_category (category),
    INDEX idx_feedback_created_at (created_at),
    INDEX idx_feedback_parking_lot (parking_lot_name)
);

-- ======================================
-- 2. CREATE INQUIRIES TABLE
-- ======================================

CREATE TABLE IF NOT EXISTS inquiries (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    subject VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    category ENUM(
        'GENERAL_INQUIRY',
        'BOOKING_ISSUE',
        'PAYMENT_PROBLEM',
        'TECHNICAL_SUPPORT',
        'REFUND_REQUEST',
        'COMPLAINT',
        'FEATURE_REQUEST',
        'ACCOUNT_HELP',
        'PARKING_FACILITY',
        'OTHER'
    ) NOT NULL,
    priority ENUM('LOW', 'MEDIUM', 'HIGH', 'URGENT') NOT NULL DEFAULT 'MEDIUM',
    status ENUM('OPEN', 'IN_PROGRESS', 'WAITING_FOR_CUSTOMER', 'RESOLVED', 'CLOSED') NOT NULL DEFAULT 'OPEN',
    ticket_number VARCHAR(50) NOT NULL UNIQUE,
    support_response TEXT,
    support_staff_name VARCHAR(100),
    responded_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    contact_email VARCHAR(255),
    contact_phone VARCHAR(20),
    reservation_id BIGINT NULL, -- Optional reference to related reservation
    
    -- Foreign key constraints
    CONSTRAINT fk_inquiry_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_inquiry_reservation FOREIGN KEY (reservation_id) REFERENCES reservations(id) ON DELETE SET NULL,
    
    -- Indexes for performance
    INDEX idx_inquiry_user (user_id),
    INDEX idx_inquiry_status (status),
    INDEX idx_inquiry_priority (priority),
    INDEX idx_inquiry_category (category),
    INDEX idx_inquiry_created_at (created_at),
    INDEX idx_inquiry_ticket_number (ticket_number),
    INDEX idx_inquiry_support_staff (support_staff_name),
    INDEX idx_inquiry_reservation (reservation_id)
);

-- ======================================
-- 3. CREATE TRIGGERS FOR AUTO-GENERATING TICKET NUMBERS
-- ======================================

DELIMITER $$

CREATE TRIGGER before_inquiry_insert 
BEFORE INSERT ON inquiries
FOR EACH ROW
BEGIN
    IF NEW.ticket_number IS NULL OR NEW.ticket_number = '' THEN
        SET NEW.ticket_number = CONCAT('TKT-', UNIX_TIMESTAMP(NOW()), '-', NEW.user_id);
    END IF;
END$$

DELIMITER ;

-- ======================================
-- 4. INSERT SAMPLE DATA (Optional - for testing)
-- ======================================

-- Note: This section is commented out by default
-- Uncomment only if you want to insert sample data for testing

/*
-- Sample feedback (assuming user ID 1 and reservation ID 1 exist)
INSERT INTO feedback (reservation_id, user_id, rating, title, comment, category, parking_lot_name, slot_number)
VALUES 
(1, 1, 5, 'Excellent parking experience', 'Very convenient location and clean facilities.', 'PARKING_EXPERIENCE', 'Main Parking Lot', 'A-01'),
(2, 1, 4, 'Good but could be better', 'The app was easy to use but the slot was a bit far from the entrance.', 'APP_EXPERIENCE', 'Main Parking Lot', 'B-05');

-- Sample inquiries (assuming user ID 1 exists)
INSERT INTO inquiries (user_id, subject, message, category, priority, contact_email, contact_phone)
VALUES 
(1, 'Payment issue with reservation', 'I was charged twice for my parking reservation. Please help resolve this.', 'PAYMENT_PROBLEM', 'HIGH', 'user@example.com', '+1234567890'),
(1, 'Feature request for mobile app', 'Would love to see a feature to extend parking time remotely.', 'FEATURE_REQUEST', 'LOW', 'user@example.com', '+1234567890');
*/

-- ======================================
-- 5. VERIFY TABLES CREATED SUCCESSFULLY
-- ======================================

-- Check if tables were created
SELECT 
    TABLE_NAME, 
    CREATE_TIME,
    TABLE_ROWS
FROM information_schema.TABLES 
WHERE TABLE_SCHEMA = DATABASE() 
AND TABLE_NAME IN ('feedback', 'inquiries');

-- Show table structures
DESCRIBE feedback;
DESCRIBE inquiries;

-- ======================================
-- 6. GRANT PERMISSIONS (if needed)
-- ======================================

-- Uncomment if you need to grant specific permissions
-- GRANT SELECT, INSERT, UPDATE, DELETE ON feedback TO 'SpotOn_user'@'localhost';
-- GRANT SELECT, INSERT, UPDATE, DELETE ON inquiries TO 'SpotOn_user'@'localhost';

-- ======================================
-- MIGRATION COMPLETE
-- ======================================

SELECT 'Feedback and Inquiry tables created successfully!' as Status;