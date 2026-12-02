DROP DATABASE IF EXISTS campus_atm_db;
CREATE DATABASE campus_atm_db;
USE campus_atm_db;

CREATE TABLE accounts (
    account_id INT PRIMARY KEY AUTO_INCREMENT,
    account_number VARCHAR(20) NOT NULL UNIQUE,
    customer_name VARCHAR(100) NOT NULL,
    pin_hash VARCHAR(255) NOT NULL,
    balance DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE transactions (
    transaction_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    account_id INT NOT NULL,
    transaction_type VARCHAR(20) NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    balance_after DECIMAL(12,2) NOT NULL,
    transaction_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (account_id) REFERENCES accounts(account_id)
);

-- Fictional sample accounts (PINs are stored as SHA-256 hashes)
INSERT INTO accounts (account_number, customer_name, pin_hash, balance) VALUES
('1000000001', 'Alice Johnson', SHA2('1234', 256), 500.00),
('1000000002', 'Bob Smith',     SHA2('5678', 256), 1000.00);