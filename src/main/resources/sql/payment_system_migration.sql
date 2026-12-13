-- Payment System Migration Script
-- Adds payment tables and related constraints

-- Create payments table
CREATE TABLE IF NOT EXISTS payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reservation_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    discount_coupon_id BIGINT NULL,
    
    -- Payment amounts
    total_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    discount_amount DECIMAL(10,2) NULL DEFAULT 0.00,
    final_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    
    -- Payment details
    payment_method ENUM('CREDIT_CARD', 'DEBIT_CARD', 'DIGITAL_WALLET', 'MOBILE_PAYMENT', 'CASH') NOT NULL DEFAULT 'CREDIT_CARD',
    payment_status ENUM('PENDING', 'PROCESSING', 'COMPLETED', 'FAILED', 'REFUNDED') NOT NULL DEFAULT 'PENDING',
    transaction_id VARCHAR(100) UNIQUE NOT NULL,
    
    -- Card details (encrypted/masked)
    card_number VARCHAR(20) NULL, -- Last 4 digits only
    card_holder_name VARCHAR(100) NULL,
    
    -- Discount information
    discount_code_used VARCHAR(50) NULL,
    
    -- Timestamps
    payment_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    -- Foreign key constraints
    CONSTRAINT fk_payment_reservation FOREIGN KEY (reservation_id) REFERENCES reservations(id) ON DELETE CASCADE,
    CONSTRAINT fk_payment_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_payment_discount FOREIGN KEY (discount_coupon_id) REFERENCES discount_coupons(id) ON DELETE SET NULL,
    
    -- Indexes for performance
    INDEX idx_payment_status (payment_status),
    INDEX idx_payment_date (payment_date),
    INDEX idx_payment_user (user_id),
    INDEX idx_payment_reservation (reservation_id),
    INDEX idx_transaction_id (transaction_id),
    INDEX idx_payment_method (payment_method)
);

-- Add payment_id to reservations table (check if column exists first)
-- Check if payment_id column exists, if not add it
SET @col_exists = 0;
SELECT COUNT(*) INTO @col_exists 
FROM INFORMATION_SCHEMA.COLUMNS 
WHERE TABLE_SCHEMA = DATABASE() 
AND TABLE_NAME = 'reservations' 
AND COLUMN_NAME = 'payment_id';

SET @sql = IF(@col_exists = 0, 
    'ALTER TABLE reservations ADD COLUMN payment_id BIGINT NULL', 
    'SELECT "Column payment_id already exists" as message');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Add foreign key constraint (check if it exists first)
SET @fk_exists = 0;
SELECT COUNT(*) INTO @fk_exists 
FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS 
WHERE TABLE_SCHEMA = DATABASE() 
AND TABLE_NAME = 'reservations' 
AND CONSTRAINT_NAME = 'fk_reservation_payment';

SET @sql = IF(@fk_exists = 0, 
    'ALTER TABLE reservations ADD CONSTRAINT fk_reservation_payment FOREIGN KEY (payment_id) REFERENCES payments(id) ON DELETE SET NULL', 
    'SELECT "Foreign key fk_reservation_payment already exists" as message');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Create payment_attempts table for tracking failed attempts
CREATE TABLE IF NOT EXISTS payment_attempts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    payment_id BIGINT NOT NULL,
    attempt_number INT NOT NULL DEFAULT 1,
    payment_method ENUM('CREDIT_CARD', 'DEBIT_CARD', 'DIGITAL_WALLET', 'MOBILE_PAYMENT', 'CASH') NOT NULL,
    error_code VARCHAR(50) NULL,
    error_message TEXT NULL,
    attempted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT fk_attempt_payment FOREIGN KEY (payment_id) REFERENCES payments(id) ON DELETE CASCADE,
    INDEX idx_attempt_payment (payment_id),
    INDEX idx_attempt_date (attempted_at)
);

-- Create payment_refunds table for tracking refunds
CREATE TABLE IF NOT EXISTS payment_refunds (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    payment_id BIGINT NOT NULL,
    refund_amount DECIMAL(10,2) NOT NULL,
    refund_reason TEXT NULL,
    refund_status ENUM('PENDING', 'PROCESSING', 'COMPLETED', 'FAILED') NOT NULL DEFAULT 'PENDING',
    refund_reference VARCHAR(100) NULL,
    refunded_by BIGINT NULL, -- Admin user who initiated refund (references users table)
    refunded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL,
    
    CONSTRAINT fk_refund_payment FOREIGN KEY (payment_id) REFERENCES payments(id) ON DELETE CASCADE,
    CONSTRAINT fk_refund_admin FOREIGN KEY (refunded_by) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_refund_payment (payment_id),
    INDEX idx_refund_status (refund_status),
    INDEX idx_refund_date (refunded_at)
);

-- Update discount_coupons table to track usage more accurately
-- Check if total_discount_given column exists, if not add it
SET @col_exists = 0;
SELECT COUNT(*) INTO @col_exists 
FROM INFORMATION_SCHEMA.COLUMNS 
WHERE TABLE_SCHEMA = DATABASE() 
AND TABLE_NAME = 'discount_coupons' 
AND COLUMN_NAME = 'total_discount_given';

SET @sql = IF(@col_exists = 0, 
    'ALTER TABLE discount_coupons ADD COLUMN total_discount_given DECIMAL(10,2) DEFAULT 0.00', 
    'SELECT "Column total_discount_given already exists" as message');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Add indexes for better performance
-- Check if idx_discount_usage index exists, if not create it
SET @index_exists = 0;
SELECT COUNT(*) INTO @index_exists 
FROM INFORMATION_SCHEMA.STATISTICS 
WHERE TABLE_SCHEMA = DATABASE() 
AND TABLE_NAME = 'discount_coupons' 
AND INDEX_NAME = 'idx_discount_usage';

SET @sql = IF(@index_exists = 0, 
    'CREATE INDEX idx_discount_usage ON discount_coupons (times_used)', 
    'SELECT "Index idx_discount_usage already exists" as message');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Check if idx_discount_active index exists, if not create it
SET @index_exists = 0;
SELECT COUNT(*) INTO @index_exists 
FROM INFORMATION_SCHEMA.STATISTICS 
WHERE TABLE_SCHEMA = DATABASE() 
AND TABLE_NAME = 'discount_coupons' 
AND INDEX_NAME = 'idx_discount_active';

SET @sql = IF(@index_exists = 0, 
    'CREATE INDEX idx_discount_active ON discount_coupons (active)', 
    'SELECT "Index idx_discount_active already exists" as message');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Insert some sample payment data (for testing - remove in production)
INSERT IGNORE INTO payments (
    reservation_id, user_id, total_amount, final_amount, 
    payment_method, payment_status, transaction_id, payment_date
) VALUES 
(1, 1, 100.00, 100.00, 'CREDIT_CARD', 'COMPLETED', 'TXN-TEST001', NOW() - INTERVAL 5 DAY),
(2, 2, 150.00, 120.00, 'DEBIT_CARD', 'COMPLETED', 'TXN-TEST002', NOW() - INTERVAL 3 DAY),
(3, 1, 200.00, 200.00, 'DIGITAL_WALLET', 'COMPLETED', 'TXN-TEST003', NOW() - INTERVAL 1 DAY);

-- Create view for payment analytics
CREATE OR REPLACE VIEW payment_analytics AS
SELECT 
    DATE(payment_date) as payment_day,
    COUNT(*) as total_payments,
    SUM(CASE WHEN payment_status = 'COMPLETED' THEN 1 ELSE 0 END) as successful_payments,
    SUM(CASE WHEN payment_status = 'FAILED' THEN 1 ELSE 0 END) as failed_payments,
    SUM(CASE WHEN payment_status = 'COMPLETED' THEN final_amount ELSE 0 END) as daily_revenue,
    SUM(CASE WHEN payment_status = 'COMPLETED' AND discount_amount > 0 THEN discount_amount ELSE 0 END) as daily_discounts,
    AVG(CASE WHEN payment_status = 'COMPLETED' THEN final_amount ELSE NULL END) as avg_payment_amount
FROM payments 
WHERE payment_date >= DATE_SUB(CURDATE(), INTERVAL 30 DAY)
GROUP BY DATE(payment_date)
ORDER BY payment_day DESC;

-- Create indexes for better query performance
-- Check if idx_payments_date_status index exists, if not create it
SET @index_exists = 0;
SELECT COUNT(*) INTO @index_exists 
FROM INFORMATION_SCHEMA.STATISTICS 
WHERE TABLE_SCHEMA = DATABASE() 
AND TABLE_NAME = 'payments' 
AND INDEX_NAME = 'idx_payments_date_status';

SET @sql = IF(@index_exists = 0, 
    'CREATE INDEX idx_payments_date_status ON payments(payment_date, payment_status)', 
    'SELECT "Index idx_payments_date_status already exists" as message');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Check if idx_payments_user_status index exists, if not create it
SET @index_exists = 0;
SELECT COUNT(*) INTO @index_exists 
FROM INFORMATION_SCHEMA.STATISTICS 
WHERE TABLE_SCHEMA = DATABASE() 
AND TABLE_NAME = 'payments' 
AND INDEX_NAME = 'idx_payments_user_status';

SET @sql = IF(@index_exists = 0, 
    'CREATE INDEX idx_payments_user_status ON payments(user_id, payment_status)', 
    'SELECT "Index idx_payments_user_status already exists" as message');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Check if idx_payments_method_date index exists, if not create it
SET @index_exists = 0;
SELECT COUNT(*) INTO @index_exists 
FROM INFORMATION_SCHEMA.STATISTICS 
WHERE TABLE_SCHEMA = DATABASE() 
AND TABLE_NAME = 'payments' 
AND INDEX_NAME = 'idx_payments_method_date';

SET @sql = IF(@index_exists = 0, 
    'CREATE INDEX idx_payments_method_date ON payments(payment_method, payment_date)', 
    'SELECT "Index idx_payments_method_date already exists" as message');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Add trigger to update reservation payment status
DROP TRIGGER IF EXISTS update_reservation_payment_status;
DELIMITER //
CREATE TRIGGER update_reservation_payment_status 
AFTER UPDATE ON payments
FOR EACH ROW
BEGIN
    IF NEW.payment_status = 'COMPLETED' AND OLD.payment_status != 'COMPLETED' THEN
        UPDATE reservations 
        SET payment_id = NEW.id 
        WHERE id = NEW.reservation_id;
    END IF;
END//
DELIMITER ;

-- Add trigger to update discount coupon statistics
DROP TRIGGER IF EXISTS update_discount_stats;
DELIMITER //
CREATE TRIGGER update_discount_stats 
AFTER INSERT ON payments
FOR EACH ROW
BEGIN
    IF NEW.discount_coupon_id IS NOT NULL AND NEW.payment_status = 'COMPLETED' THEN
        UPDATE discount_coupons 
        SET total_discount_given = total_discount_given + COALESCE(NEW.discount_amount, 0)
        WHERE id = NEW.discount_coupon_id;
    END IF;
END//
DELIMITER ;

-- Create stored procedure for payment reports
DROP PROCEDURE IF EXISTS GetPaymentReport;
DELIMITER //
CREATE PROCEDURE GetPaymentReport(
    IN start_date DATE,
    IN end_date DATE
)
BEGIN
    SELECT 
        'Revenue' as metric_type,
        'Total Revenue' as metric_name,
        SUM(CASE WHEN payment_status = 'COMPLETED' THEN final_amount ELSE 0 END) as value,
        'LKR' as unit
    FROM payments 
    WHERE DATE(payment_date) BETWEEN start_date AND end_date
    
    UNION ALL
    
    SELECT 
        'Payments' as metric_type,
        'Total Payments' as metric_name,
        COUNT(*) as value,
        'count' as unit
    FROM payments 
    WHERE DATE(payment_date) BETWEEN start_date AND end_date
    
    UNION ALL
    
    SELECT 
        'Success Rate' as metric_type,
        'Success Rate' as metric_name,
        ROUND(
            (SUM(CASE WHEN payment_status = 'COMPLETED' THEN 1 ELSE 0 END) * 100.0 / COUNT(*)), 
            2
        ) as value,
        '%' as unit
    FROM payments 
    WHERE DATE(payment_date) BETWEEN start_date AND end_date
    
    UNION ALL
    
    SELECT 
        'Discounts' as metric_type,
        'Total Discounts Given' as metric_name,
        SUM(CASE WHEN payment_status = 'COMPLETED' THEN COALESCE(discount_amount, 0) ELSE 0 END) as value,
        'LKR' as unit
    FROM payments 
    WHERE DATE(payment_date) BETWEEN start_date AND end_date;
END//
DELIMITER ;

-- Grant necessary permissions (adjust as needed for your environment)
-- GRANT SELECT, INSERT, UPDATE ON payments TO 'SpotOn_app'@'localhost';
-- GRANT SELECT, INSERT, UPDATE ON payment_attempts TO 'SpotOn_app'@'localhost';
-- GRANT SELECT, INSERT, UPDATE ON payment_refunds TO 'SpotOn_app'@'localhost';

COMMIT;

-- Payment system migration completed successfully
SELECT 'Payment system tables created successfully!' as status;