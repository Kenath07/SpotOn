-- Payment System Migration with Coupon Integration
-- This script creates the payment system tables and integrates with existing coupon functionality

-- Create payments table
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
    
    -- Foreign key constraints
    CONSTRAINT fk_payments_reservation FOREIGN KEY (reservation_id) REFERENCES reservations(id) ON DELETE CASCADE,
    CONSTRAINT fk_payments_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_payments_discount_coupon FOREIGN KEY (discount_coupon_id) REFERENCES discount_coupons(id) ON DELETE SET NULL,
    
    -- Indexes for better performance
    INDEX idx_payments_reservation_id (reservation_id),
    INDEX idx_payments_user_id (user_id),
    INDEX idx_payments_status (payment_status),
    INDEX idx_payments_method (payment_method),
    INDEX idx_payments_created_at (created_at),
    INDEX idx_payments_coupon_id (discount_coupon_id)
);

-- Create discount_coupons table if it doesn't exist (in case it was deleted)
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

-- Add payment_id column to reservations table if it doesn't exist
ALTER TABLE reservations 
ADD COLUMN IF NOT EXISTS payment_id BIGINT NULL,
ADD CONSTRAINT fk_reservations_payment FOREIGN KEY (payment_id) REFERENCES payments(id) ON DELETE SET NULL;

-- Create coupon_usage_log table for detailed tracking (optional)
CREATE TABLE IF NOT EXISTS coupon_usage_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    coupon_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    payment_id BIGINT NOT NULL,
    reservation_id BIGINT NOT NULL,
    discount_amount DECIMAL(10,2) NOT NULL,
    used_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT fk_coupon_usage_coupon FOREIGN KEY (coupon_id) REFERENCES discount_coupons(id) ON DELETE CASCADE,
    CONSTRAINT fk_coupon_usage_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_coupon_usage_payment FOREIGN KEY (payment_id) REFERENCES payments(id) ON DELETE CASCADE,
    CONSTRAINT fk_coupon_usage_reservation FOREIGN KEY (reservation_id) REFERENCES reservations(id) ON DELETE CASCADE,
    
    INDEX idx_coupon_usage_coupon (coupon_id),
    INDEX idx_coupon_usage_user (user_id),
    INDEX idx_coupon_usage_used_at (used_at)
);

-- Insert sample discount coupons if the table is empty
INSERT IGNORE INTO discount_coupons (coupon_code, description, discount_type, discount_value, minimum_amount, maximum_discount, usage_limit, valid_from, valid_until, is_active)
VALUES 
    ('WELCOME20', 'Welcome discount for new users', 'PERCENTAGE', 20.00, 100.00, 500.00, 100, CURDATE(), DATE_ADD(CURDATE(), INTERVAL 3 MONTH), TRUE),
    ('SAVE100', 'Fixed 100 LKR discount', 'FIXED_AMOUNT', 100.00, 200.00, NULL, 50, CURDATE(), DATE_ADD(CURDATE(), INTERVAL 2 MONTH), TRUE),
    ('WEEKEND15', 'Weekend special discount', 'PERCENTAGE', 15.00, 150.00, 300.00, NULL, CURDATE(), DATE_ADD(CURDATE(), INTERVAL 1 MONTH), TRUE),
    ('LOYALTY50', 'Loyalty customer discount', 'FIXED_AMOUNT', 50.00, 100.00, NULL, 200, CURDATE(), DATE_ADD(CURDATE(), INTERVAL 6 MONTH), TRUE);

-- Create trigger to update coupon usage count when a payment is completed
DELIMITER //
CREATE TRIGGER IF NOT EXISTS tr_update_coupon_usage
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

-- Create view for payment summary with coupon details
CREATE OR REPLACE VIEW payment_summary AS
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
    u.name as user_name,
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

-- Create indexes for better query performance
CREATE INDEX IF NOT EXISTS idx_payments_user_status ON payments(user_id, payment_status);
CREATE INDEX IF NOT EXISTS idx_payments_reservation_unique ON payments(reservation_id);
CREATE INDEX IF NOT EXISTS idx_discount_coupons_code_active ON discount_coupons(coupon_code, is_active);

-- Update any existing PAID reservation status to use the new payment system
-- This assumes there might be reservations marked as PAID without payment records
UPDATE reservations 
SET status = 'COMPLETED' 
WHERE status = 'PAID' 
AND id NOT IN (SELECT DISTINCT reservation_id FROM payments WHERE payments.reservation_id IS NOT NULL);

COMMIT;

-- Display migration completion message
SELECT 'Payment system migration completed successfully!' as migration_status;