CREATE DATABASE IF NOT EXISTS paddy_booking;
USE paddy_booking;

CREATE TABLE otp_requests (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  mobile VARCHAR(10) NOT NULL,
  otp_hash VARCHAR(64) NOT NULL,
  expires_at DATETIME NOT NULL,
  attempts INT NOT NULL DEFAULT 0,
  used BOOLEAN NOT NULL DEFAULT FALSE,
  created_at DATETIME NOT NULL,
  INDEX idx_otp_mobile (mobile)
);

CREATE TABLE farmers (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  mobile VARCHAR(10) NOT NULL UNIQUE,
  full_name VARCHAR(100),
  state VARCHAR(60),
  district VARCHAR(60),
  village VARCHAR(80),
  address VARCHAR(255),
  farmer_gov_id VARCHAR(30),
  bank_holder_name VARCHAR(100),
  bank_account_no VARCHAR(20),
  ifsc VARCHAR(11),
  document_path VARCHAR(255),
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL
);

CREATE TABLE procurement_centers (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(120) NOT NULL,
  location VARCHAR(200) NOT NULL,
  start_date DATE NOT NULL,
  end_date DATE NOT NULL,
  active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE time_slots (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  center_id BIGINT NOT NULL,
  slot_date DATE NOT NULL,
  start_time TIME NOT NULL,
  end_time TIME NOT NULL,
  capacity INT NOT NULL,
  booked INT NOT NULL DEFAULT 0,
  version INT NOT NULL DEFAULT 0,
  FOREIGN KEY (center_id) REFERENCES procurement_centers(id),
  UNIQUE KEY uq_slot (center_id, slot_date, start_time)
);

CREATE TABLE bookings (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  token_id VARCHAR(20) NOT NULL UNIQUE,
  farmer_id BIGINT NOT NULL,
  slot_id BIGINT NOT NULL,
  status VARCHAR(20) NOT NULL,
  created_at DATETIME NOT NULL,
  FOREIGN KEY (farmer_id) REFERENCES farmers(id),
  FOREIGN KEY (slot_id) REFERENCES time_slots(id),
  UNIQUE KEY uq_farmer_slot (farmer_id, slot_id)
);
