-- Create Loyalty Points table for tracking user loyalty points
CREATE TABLE IF NOT EXISTS loyalty_points (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    total_points BIGINT NOT NULL DEFAULT 0,
    used_points BIGINT NOT NULL DEFAULT 0,
    remaining_points BIGINT NOT NULL DEFAULT 0,
    points_reason VARCHAR(50),
    related_reservation_id BIGINT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (related_reservation_id) REFERENCES reservations(id) ON DELETE SET NULL,
    INDEX idx_user_loyalty (user_id),
    INDEX idx_loyalty_created_at (created_at)
);

-- Insert sample loyalty points data for testing (optional)
INSERT IGNORE INTO loyalty_points (user_id, total_points, used_points, remaining_points, points_reason, is_active)
SELECT id, 10, 0, 10, 'BOOKING_EARNED', TRUE FROM users LIMIT 5;
