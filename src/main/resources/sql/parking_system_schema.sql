-- Enhanced Parking Lots Table
CREATE TABLE IF NOT EXISTS parking_lots (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    lot_name VARCHAR(255) NOT NULL,
    location VARCHAR(100) NOT NULL,
    floor_level VARCHAR(50) NOT NULL,
    description TEXT,
    total_slots INTEGER NOT NULL,
    available_slots INTEGER NOT NULL DEFAULT 0,
    lot_status VARCHAR(50) NOT NULL DEFAULT 'AVAILABLE',
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY unique_location_floor (location, floor_level)
);

-- Clean up and recreate parking_slots table to match entity exactly
DROP TABLE IF EXISTS parking_slots;
CREATE TABLE parking_slots (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    lot_id BIGINT NOT NULL,
    slot_number VARCHAR(50) NOT NULL UNIQUE,
    slot_section VARCHAR(30) DEFAULT 'BLOCK_A',
    slot_type VARCHAR(30) DEFAULT 'REGULAR',
    slot_status VARCHAR(20) DEFAULT 'AVAILABLE',
    slot_row INTEGER,
    slot_column INTEGER,
    is_active BOOLEAN DEFAULT TRUE,
    -- Blocking mechanism columns
    is_blocked BOOLEAN DEFAULT FALSE,
    blocked_until TIMESTAMP NULL,
    blocked_by_user_id BIGINT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (lot_id) REFERENCES parking_lots(id) ON DELETE CASCADE,
    FOREIGN KEY (blocked_by_user_id) REFERENCES users(id) ON DELETE SET NULL
);

-- Lot Pricing Table
CREATE TABLE IF NOT EXISTS lot_pricing (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    parking_lot_id BIGINT NOT NULL,
    is_vip_section BOOLEAN DEFAULT FALSE,
    hourly_rate DECIMAL(10,2) NOT NULL,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (parking_lot_id) REFERENCES parking_lots(id) ON DELETE CASCADE,
    UNIQUE KEY unique_lot_pricing (parking_lot_id, is_vip_section)
);

-- Vehicle Management Tables with ISA Relationship
-- Base Vehicle Table
CREATE TABLE IF NOT EXISTS vehicles (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    vehicle_type VARCHAR(20) NOT NULL, -- CAR, BIKE, JEEP, VAN
    license_plate VARCHAR(20) NOT NULL UNIQUE,
    brand VARCHAR(50) NOT NULL,
    model VARCHAR(50) NOT NULL,
    color VARCHAR(30) NOT NULL,
    year_manufactured INTEGER,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_user_vehicles (user_id),
    INDEX idx_vehicle_type (vehicle_type)
);

-- Cars Table (extends Vehicle)
CREATE TABLE IF NOT EXISTS cars (
    vehicle_id BIGINT PRIMARY KEY,
    number_of_doors INTEGER DEFAULT 4,
    engine_type VARCHAR(30), -- PETROL, DIESEL, HYBRID, ELECTRIC
    transmission_type VARCHAR(20), -- MANUAL, AUTOMATIC
    fuel_capacity DECIMAL(5,2),
    FOREIGN KEY (vehicle_id) REFERENCES vehicles(id) ON DELETE CASCADE
);

-- Bikes Table (extends Vehicle)
CREATE TABLE IF NOT EXISTS bikes (
    vehicle_id BIGINT PRIMARY KEY,
    engine_capacity INTEGER, -- Engine capacity in CC
    bike_type VARCHAR(30), -- SPORT, CRUISER, TOURING, SCOOTER
    has_sidecar BOOLEAN DEFAULT FALSE,
    fuel_capacity DECIMAL(5,2),
    FOREIGN KEY (vehicle_id) REFERENCES vehicles(id) ON DELETE CASCADE
);

-- Jeeps Table (extends Vehicle)
CREATE TABLE IF NOT EXISTS jeeps (
    vehicle_id BIGINT PRIMARY KEY,
    drive_type VARCHAR(20), -- 2WD, 4WD, AWD
    ground_clearance DECIMAL(5,2), -- in mm
    towing_capacity DECIMAL(8,2), -- in kg
    has_winch BOOLEAN DEFAULT FALSE,
    FOREIGN KEY (vehicle_id) REFERENCES vehicles(id) ON DELETE CASCADE
);

-- Vans Table (extends Vehicle)
CREATE TABLE IF NOT EXISTS vans (
    vehicle_id BIGINT PRIMARY KEY,
    cargo_capacity DECIMAL(8,2), -- in cubic meters
    max_payload DECIMAL(8,2), -- in kg
    number_of_seats INTEGER DEFAULT 2,
    has_sliding_door BOOLEAN DEFAULT FALSE,
    van_type VARCHAR(30), -- CARGO, PASSENGER, MINIVAN
    FOREIGN KEY (vehicle_id) REFERENCES vehicles(id) ON DELETE CASCADE
);

-- Users table (ensure it exists with proper structure)
CREATE TABLE IF NOT EXISTS users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) UNIQUE NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    phone_number VARCHAR(20) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- Insert sample data if not exists
INSERT IGNORE INTO parking_lots (lot_name, location, floor_level, description, total_slots, available_slots, lot_status) VALUES
('Garden Area Parking', 'Garden Area', 'Ground Level', 'Open air parking in garden area', 50, 50, 'AVAILABLE'),
('Building Ground Floor', 'Main Building', 'Ground Floor', 'Covered parking on ground floor', 30, 30, 'AVAILABLE'),
('Building 1st Floor', 'Main Building', '1st Floor', 'Indoor parking on 1st floor', 40, 40, 'AVAILABLE');

-- Insert sample parking slots for testing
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

-- Insert sample lot pricing
INSERT IGNORE INTO lot_pricing (parking_lot_id, is_vip_section, hourly_rate) VALUES
(1, FALSE, 150.00),  -- Regular rate for Garden Area
(1, TRUE, 300.00),   -- VIP rate for Garden Area
(2, FALSE, 200.00),  -- Regular rate for Building Ground Floor
(2, TRUE, 400.00),   -- VIP rate for Building Ground Floor
(3, FALSE, 180.00),  -- Regular rate for Building 1st Floor
(3, TRUE, 350.00);   -- VIP rate for Building 1st Floor

-- Reservations Table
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
--     slot_type VARCHAR(30) DEFAULT 'REGULAR', -- REGULAR, DISABLED, VIP, ELECTRIC
--     created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
--     updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
--     FOREIGN KEY (lot_id) REFERENCES parking_lots(id) ON DELETE CASCADE,
--     UNIQUE KEY unique_lot_slot (lot_id, slot_number)
-- );

-- -- Insert sample data
-- INSERT INTO parking_lots (lot_name, location, floor_level, description, total_slots, available_slots, lot_status) VALUES
-- ('Garden Area Parking', 'Garden Area', 'Ground Level', 'Open air parking in garden area', 50, 50, 'AVAILABLE'),
-- ('Building Ground Floor', 'Main Building', 'Ground Floor', 'Covered parking on ground floor', 30, 30, 'AVAILABLE'),
-- ('Building 1st Floor', 'Main Building', '1st Floor', 'Indoor parking on 1st floor', 40, 40, 'AVAILABLE');
