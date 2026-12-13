-- Support System Migration Script
-- This script creates the necessary tables for the feedback and inquiry system
-- Run this script after ensuring the base parking system tables exist

-- Create Feedback table
CREATE TABLE IF NOT EXISTS feedback (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    reservation_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    rating INTEGER NOT NULL CHECK (rating >= 1 AND rating <= 5),
    title VARCHAR(200) NOT NULL,
    comment TEXT,
    category ENUM('PARKING_EXPERIENCE', 'FACILITY_CLEANLINESS', 'STAFF_SERVICE', 'APP_EXPERIENCE', 'PRICING', 'SECURITY', 'ACCESSIBILITY', 'OTHER') NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    -- Foreign key constraints (uncomment if referential integrity is needed)
    -- FOREIGN KEY (reservation_id) REFERENCES reservations(id) ON DELETE CASCADE,
    -- FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    
    -- Ensure only one feedback per reservation
    UNIQUE KEY unique_feedback_per_reservation (reservation_id),
    
    -- Index for performance
    INDEX idx_feedback_user_id (user_id),
    INDEX idx_feedback_created_at (created_at),
    INDEX idx_feedback_rating (rating),
    INDEX idx_feedback_category (category)
);

-- Create Inquiry table
CREATE TABLE IF NOT EXISTS inquiry (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    related_reservation_id BIGINT NULL,
    ticket_number VARCHAR(20) NOT NULL UNIQUE,
    subject VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    category ENUM('GENERAL_INQUIRY', 'BOOKING_ISSUE', 'PAYMENT_PROBLEM', 'TECHNICAL_SUPPORT', 'REFUND_REQUEST', 'COMPLAINT', 'FEATURE_REQUEST', 'ACCOUNT_HELP', 'PARKING_FACILITY', 'OTHER') NOT NULL,
    priority ENUM('LOW', 'MEDIUM', 'HIGH') NOT NULL DEFAULT 'MEDIUM',
    status ENUM('OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED') NOT NULL DEFAULT 'OPEN',
    response TEXT NULL,
    responded_by BIGINT NULL,
    responded_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    -- Foreign key constraints (uncomment if referential integrity is needed)
    -- FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    -- FOREIGN KEY (related_reservation_id) REFERENCES reservations(id) ON DELETE SET NULL,
    -- FOREIGN KEY (responded_by) REFERENCES users(id) ON DELETE SET NULL,
    
    -- Indexes for performance
    INDEX idx_inquiry_user_id (user_id),
    INDEX idx_inquiry_ticket_number (ticket_number),
    INDEX idx_inquiry_status (status),
    INDEX idx_inquiry_priority (priority),
    INDEX idx_inquiry_category (category),
    INDEX idx_inquiry_created_at (created_at)
);

-- Insert some sample data for testing (optional)
-- You can uncomment these if you want some test data

/*
-- Sample feedback data (requires existing reservations and users)
INSERT INTO feedback (reservation_id, user_id, rating, title, comment, category) VALUES
(1, 1, 5, 'Excellent parking experience', 'Very clean facility and easy to find my slot', 'PARKING_EXPERIENCE'),
(2, 2, 4, 'Good but could be better', 'The app worked well but the pricing could be more competitive', 'APP_EXPERIENCE'),
(3, 1, 3, 'Average experience', 'Parking was fine but the facility could be cleaner', 'FACILITY_CLEANLINESS');

-- Sample inquiry data (requires existing users)
INSERT INTO inquiry (user_id, ticket_number, subject, message, category, priority) VALUES
(1, 'TKT-001-2024', 'Unable to cancel reservation', 'I am trying to cancel my reservation but the cancel button is not working in the app.', 'TECHNICAL_SUPPORT', 'HIGH'),
(2, 'TKT-002-2024', 'Question about pricing', 'Could you please explain how the hourly rates are calculated?', 'PAYMENT_PROBLEM', 'LOW'),
(1, 'TKT-003-2024', 'App feature request', 'It would be great to have push notifications when my reservation is about to expire.', 'FEATURE_REQUEST', 'MEDIUM');
*/

-- Verify table creation
SELECT 'Feedback table created successfully' as status;
SELECT 'Inquiry table created successfully' as status;

-- Show table structures
DESCRIBE feedback;
DESCRIBE inquiry;

-- Show initial record counts
SELECT COUNT(*) as feedback_count FROM feedback;
SELECT COUNT(*) as inquiry_count FROM inquiry;

COMMIT;