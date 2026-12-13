-- Fixed Payment System Migration with Coupon Integration
-- This script creates the payment system tables and integrates with existing coupon functionality
-- Fixes MySQL syntax issues and safe mode problems

-- Disable safe update mode temporarily
SET SQL_SAFE_UPDATES = 0;

-- Create payments table if it doesn't exist
CREATE TABLE IF NOT EXISTS payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reservation_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    payment_code VARCHAR(50) UNIQUE NOT NULL,
    total_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    discount_amount DECIMAL(10,2) DEFAULT 0.00,
    final_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    discount_coupon_id BIGINT NULL,
    discount_code_used VARCHAR(20) NULL,
    payment_status ENUM('PENDING', 'PROCESSING', 'COMPLETED', 'FAILED', 'CANCELLED', 'REFUNDED') NOT NULL DEFAULT 'PENDING',
    payment_method ENUM('CREDIT_CARD', 'DEBIT_CARD', 'DIGITAL_WALLET', 'BANK_TRANSFER', 'MOBILE_PAYMENT') NOT NULL,
    transaction_id VARCHAR(100) NULL,
    payment_gateway_response TEXT NULL,
    payment_processed_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    -- Indexes for better performance
    INDEX idx_payments_reservation_id (reservation_id),
    INDEX idx_payments_user_id (user_id),
    INDEX idx_payments_status (payment_status),
    INDEX idx_payments_method (payment_method),
    INDEX idx_payments_created_at (created_at),
    INDEX idx_payments_coupon_id (discount_coupon_id)
);

-- Create discount_coupons table if it doesn't exist
CREATE TABLE IF NOT EXISTS discount_coupons (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    coupon_code VARCHAR(20) UNIQUE NOT NULL,
    description VARCHAR(500) NULL,
    discount_type ENUM('PERCENTAGE', 'FIXED_AMOUNT') NOT NULL,
    discount_value DECIMAL(10,2) NOT NULL,
    minimum_amount DECIMAL(10,2) NULL,
    maximum_discount DECIMAL(10,2) NULL,
    usage_limit INT NULL,
    times_used INT NOT NULL DEFAULT 0,
    valid_from DATE NOT NULL,
    valid_until DATE NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    -- Indexes
    INDEX idx_coupon_code (coupon_code),
    INDEX idx_coupon_active (is_active),
    INDEX idx_coupon_valid_dates (valid_from, valid_until),
    INDEX idx_coupon_created_at (created_at)
);

-- Check if payment_id column exists in reservations table before adding
SET @column_exists = (
    SELECT COUNT(*) 
    FROM INFORMATION_SCHEMA.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'reservations' 
    AND COLUMN_NAME = 'payment_id'
);

-- Add payment_id column to reservations table if it doesn't exist
SET @sql = IF(@column_exists = 0, 
    'ALTER TABLE reservations ADD COLUMN payment_id BIGINT NULL', 
    'SELECT "Column payment_id already exists" as message'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Add foreign key constraints for payments table (with error handling)
-- First, check if the foreign key constraints already exist

-- Add reservation foreign key constraint
SET @fk_exists = (
    SELECT COUNT(*) 
    FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS 
    WHERE CONSTRAINT_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'payments' 
    AND CONSTRAINT_NAME = 'fk_payments_reservation'
);

SET @sql = IF(@fk_exists = 0, 
    'ALTER TABLE payments ADD CONSTRAINT fk_payments_reservation FOREIGN KEY (reservation_id) REFERENCES reservations(id) ON DELETE CASCADE', 
    'SELECT "Foreign key fk_payments_reservation already exists" as message'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Add user foreign key constraint
SET @fk_exists = (
    SELECT COUNT(*) 
    FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS 
    WHERE CONSTRAINT_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'payments' 
    AND CONSTRAINT_NAME = 'fk_payments_user'
);

SET @sql = IF(@fk_exists = 0, 
    'ALTER TABLE payments ADD CONSTRAINT fk_payments_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE', 
    'SELECT "Foreign key fk_payments_user already exists" as message'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Add discount coupon foreign key constraint
SET @fk_exists = (
    SELECT COUNT(*) 
    FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS 
    WHERE CONSTRAINT_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'payments' 
    AND CONSTRAINT_NAME = 'fk_payments_discount_coupon'
);

SET @sql = IF(@fk_exists = 0, 
    'ALTER TABLE payments ADD CONSTRAINT fk_payments_discount_coupon FOREIGN KEY (discount_coupon_id) REFERENCES discount_coupons(id) ON DELETE SET NULL', 
    'SELECT "Foreign key fk_payments_discount_coupon already exists" as message'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Add foreign key constraint from reservations to payments
SET @fk_exists = (
    SELECT COUNT(*) 
    FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS 
    WHERE CONSTRAINT_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'reservations' 
    AND CONSTRAINT_NAME = 'fk_reservations_payment'
);

SET @sql = IF(@fk_exists = 0, 
    'ALTER TABLE reservations ADD CONSTRAINT fk_reservations_payment FOREIGN KEY (payment_id) REFERENCES payments(id) ON DELETE SET NULL', 
    'SELECT "Foreign key fk_reservations_payment already exists" as message'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Create coupon_usage_log table for detailed tracking
CREATE TABLE IF NOT EXISTS coupon_usage_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    coupon_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    payment_id BIGINT NOT NULL,
    reservation_id BIGINT NOT NULL,
    discount_amount DECIMAL(10,2) NOT NULL,
    used_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_coupon_usage_coupon (coupon_id),
    INDEX idx_coupon_usage_user (user_id),
    INDEX idx_coupon_usage_used_at (used_at)
);

-- Add foreign key constraints for coupon_usage_log (with error handling)
SET @fk_exists = (
    SELECT COUNT(*) 
    FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS 
    WHERE CONSTRAINT_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'coupon_usage_log' 
    AND CONSTRAINT_NAME = 'fk_coupon_usage_coupon'
);

SET @sql = IF(@fk_exists = 0, 
    'ALTER TABLE coupon_usage_log ADD CONSTRAINT fk_coupon_usage_coupon FOREIGN KEY (coupon_id) REFERENCES discount_coupons(id) ON DELETE CASCADE', 
    'SELECT "Foreign key fk_coupon_usage_coupon already exists" as message'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @fk_exists = (
    SELECT COUNT(*) 
    FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS 
    WHERE CONSTRAINT_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'coupon_usage_log' 
    AND CONSTRAINT_NAME = 'fk_coupon_usage_user'
);

SET @sql = IF(@fk_exists = 0, 
    'ALTER TABLE coupon_usage_log ADD CONSTRAINT fk_coupon_usage_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE', 
    'SELECT "Foreign key fk_coupon_usage_user already exists" as message'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @fk_exists = (
    SELECT COUNT(*) 
    FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS 
    WHERE CONSTRAINT_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'coupon_usage_log' 
    AND CONSTRAINT_NAME = 'fk_coupon_usage_payment'
);

SET @sql = IF(@fk_exists = 0, 
    'ALTER TABLE coupon_usage_log ADD CONSTRAINT fk_coupon_usage_payment FOREIGN KEY (payment_id) REFERENCES payments(id) ON DELETE CASCADE', 
    'SELECT "Foreign key fk_coupon_usage_payment already exists" as message'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @fk_exists = (
    SELECT COUNT(*) 
    FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS 
    WHERE CONSTRAINT_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'coupon_usage_log' 
    AND CONSTRAINT_NAME = 'fk_coupon_usage_reservation'
);

SET @sql = IF(@fk_exists = 0, 
    'ALTER TABLE coupon_usage_log ADD CONSTRAINT fk_coupon_usage_reservation FOREIGN KEY (reservation_id) REFERENCES reservations(id) ON DELETE CASCADE', 
    'SELECT "Foreign key fk_coupon_usage_reservation already exists" as message'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Insert sample discount coupons if the table is empty
INSERT IGNORE INTO discount_coupons (coupon_code, description, discount_type, discount_value, minimum_amount, maximum_discount, usage_limit, valid_from, valid_until, is_active)
VALUES 
    ('WELCOME20', 'Welcome discount for new users', 'PERCENTAGE', 20.00, 100.00, 500.00, 100, CURDATE(), DATE_ADD(CURDATE(), INTERVAL 3 MONTH), TRUE),
    ('SAVE100', 'Fixed 100 LKR discount', 'FIXED_AMOUNT', 100.00, 200.00, NULL, 50, CURDATE(), DATE_ADD(CURDATE(), INTERVAL 2 MONTH), TRUE),
    ('WEEKEND15', 'Weekend special discount', 'PERCENTAGE', 15.00, 150.00, 300.00, NULL, CURDATE(), DATE_ADD(CURDATE(), INTERVAL 1 MONTH), TRUE),
    ('LOYALTY50', 'Loyalty customer discount', 'FIXED_AMOUNT', 50.00, 100.00, NULL, 200, CURDATE(), DATE_ADD(CURDATE(), INTERVAL 6 MONTH), TRUE);

-- Check if trigger already exists before creating
SET @trigger_exists = (
    SELECT COUNT(*) 
    FROM INFORMATION_SCHEMA.TRIGGERS 
    WHERE TRIGGER_SCHEMA = DATABASE() 
    AND TRIGGER_NAME = 'tr_update_coupon_usage'
);

-- Drop trigger if it exists and recreate it
SET @sql = IF(@trigger_exists > 0, 
    'DROP TRIGGER tr_update_coupon_usage', 
    'SELECT "Trigger does not exist, will create new" as message'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Create trigger to update coupon usage count when a payment is completed
DELIMITER //
CREATE TRIGGER tr_update_coupon_usage
    AFTER UPDATE ON payments
    FOR EACH ROW
BEGIN
    -- Only update when payment status changes to COMPLETED and a coupon was used
    IF NEW.payment_status = 'COMPLETED' 
       AND OLD.payment_status != 'COMPLETED' 
       AND NEW.discount_coupon_id IS NOT NULL THEN
        
        -- Update coupon usage count
        UPDATE discount_coupons 
        SET times_used = times_used + 1 
        WHERE id = NEW.discount_coupon_id;
        
        -- Log the usage
        INSERT INTO coupon_usage_log (coupon_id, user_id, payment_id, reservation_id, discount_amount)
        VALUES (NEW.discount_coupon_id, NEW.user_id, NEW.id, NEW.reservation_id, NEW.discount_amount);
    END IF;
END//
DELIMITER ;

-- Create or replace view for payment summary with coupon details
DROP VIEW IF EXISTS payment_summary;
CREATE VIEW payment_summary AS
SELECT 
    p.id,
    p.payment_code,
    p.total_amount,
    p.discount_amount,
    p.final_amount,
    p.payment_status,
    p.payment_method,
    p.created_at,
    p.payment_processed_at,
    COALESCE(u.full_name, u.first_name, u.username, 'Unknown User') as user_name,
    u.email as user_email,
    r.reservation_code,
    r.slot_number,
    r.start_time as reservation_start,
    r.end_time as reservation_end,
    dc.coupon_code,
    dc.discount_type,
    dc.discount_value as coupon_discount_value
FROM payments p
LEFT JOIN users u ON p.user_id = u.id
LEFT JOIN reservations r ON p.reservation_id = r.id
LEFT JOIN discount_coupons dc ON p.discount_coupon_id = dc.id;

-- Create additional indexes for better query performance
CREATE INDEX IF NOT EXISTS idx_payments_user_status ON payments(user_id, payment_status);
CREATE INDEX IF NOT EXISTS idx_discount_coupons_code_active ON discount_coupons(coupon_code, is_active);

-- Update any existing PAID reservation status to use the new payment system
-- This assumes there might be reservations marked as PAID without payment records
UPDATE reservations 
SET status = 'COMPLETED' 
WHERE status = 'PAID' 
AND id NOT IN (SELECT DISTINCT reservation_id FROM payments WHERE payments.reservation_id IS NOT NULL);

-- Re-enable safe update mode
SET SQL_SAFE_UPDATES = 1;

COMMIT;

-- Display migration completion message
SELECT 'Payment system migration completed successfully!' as migration_status,
       (SELECT COUNT(*) FROM payments) as total_payments,
       (SELECT COUNT(*) FROM discount_coupons) as total_coupons;