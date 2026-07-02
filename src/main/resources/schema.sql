-- Relational schema for the Real-Time Bidding Platform.
-- Users and auction metadata live in MySQL (accessed via MyBatis).
-- Individual bid records live in DynamoDB instead (see BidRepository),
-- since bid writes are high-frequency, append-only, and benefit from
-- DynamoDB's key-value access pattern (auctionId -> bid history).

CREATE DATABASE IF NOT EXISTS bidding_platform;
USE bidding_platform;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS auctions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(150) NOT NULL,
    description TEXT,
    seller_id BIGINT NOT NULL,
    starting_price DECIMAL(12, 2) NOT NULL,
    start_time TIMESTAMP NOT NULL,
    end_time TIMESTAMP NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE, CLOSED
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_auctions_seller FOREIGN KEY (seller_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Seed a demo user (password is "password123", bcrypt-hashed) and
-- a couple of sample auctions so the app has data on first run.
INSERT IGNORE INTO users (id, username, email, password_hash)
VALUES (1, 'demo_seller', 'demo_seller@example.com',
        '$2a$10$7EqJtq98hPqEX7fNZaFWoOa8s1SapNhBk4a9Bq/vCXTlvbfXfXqW6');

INSERT IGNORE INTO auctions (id, title, description, seller_id, starting_price, start_time, end_time, status)
VALUES
  (1, 'Vintage Mechanical Keyboard', 'IBM Model M, fully refurbished.', 1, 50.00, NOW(), DATE_ADD(NOW(), INTERVAL 7 DAY), 'ACTIVE'),
  (2, 'Signed First-Edition Novel', 'Rare collector item.', 1, 120.00, NOW(), DATE_ADD(NOW(), INTERVAL 3 DAY), 'ACTIVE');
