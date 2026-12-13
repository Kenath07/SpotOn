-- Fix inquiry enum values to match the Java InquiryCategory enum
-- This script updates any existing inquiry records and modifies the table structure

-- First, update any existing data to use the new enum values
UPDATE inquiries SET category = 'TECHNICAL_SUPPORT' WHERE category = 'TECHNICAL_ISSUE';
UPDATE inquiries SET category = 'PAYMENT_PROBLEM' WHERE category = 'BILLING_INQUIRY';
UPDATE inquiries SET category = 'BOOKING_ISSUE' WHERE category = 'RESERVATION_PROBLEM';
UPDATE inquiries SET category = 'ACCOUNT_HELP' WHERE category = 'ACCOUNT_ISSUE';
UPDATE inquiries SET category = 'GENERAL_INQUIRY' WHERE category = 'GENERAL_QUESTION';

-- Now modify the column to use the correct enum values
ALTER TABLE inquiries MODIFY COLUMN category 
ENUM('GENERAL_INQUIRY', 'BOOKING_ISSUE', 'PAYMENT_PROBLEM', 'TECHNICAL_SUPPORT', 'REFUND_REQUEST', 'COMPLAINT', 'FEATURE_REQUEST', 'ACCOUNT_HELP', 'PARKING_FACILITY', 'OTHER') NOT NULL;

-- Verify the changes
SELECT DISTINCT category FROM inquiries;

SELECT 'Inquiry enum values fixed successfully' as status;