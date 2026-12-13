-- Migration: Add CASH to payment_method ENUM
-- Run this SQL against your MySQL database to allow cash payments

ALTER TABLE payments 
MODIFY COLUMN payment_method ENUM('CREDIT_CARD', 'DEBIT_CARD', 'DIGITAL_WALLET', 'BANK_TRANSFER', 'MOBILE_PAYMENT', 'CASH') NOT NULL;

-- Verify the change
SHOW COLUMNS FROM payments LIKE 'payment_method';
