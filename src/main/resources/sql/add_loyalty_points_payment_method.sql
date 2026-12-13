-- Migration: Add LOYALTY_POINTS to payment_method ENUM and add loyalty tracking columns
-- Run this SQL against your MySQL database to support loyalty points payments

-- Step 1: Add LOYALTY_POINTS to the payment_method ENUM
ALTER TABLE payments 
MODIFY COLUMN payment_method ENUM('CREDIT_CARD', 'DEBIT_CARD', 'DIGITAL_WALLET', 'BANK_TRANSFER', 'MOBILE_PAYMENT', 'CASH', 'LOYALTY_POINTS') NOT NULL DEFAULT 'CREDIT_CARD';

-- Step 2: Add loyalty tracking columns
ALTER TABLE payments ADD COLUMN loyalty_points_used BIGINT DEFAULT 0;
ALTER TABLE payments ADD COLUMN loyalty_points_discount DECIMAL(10,2) DEFAULT 0.00;
