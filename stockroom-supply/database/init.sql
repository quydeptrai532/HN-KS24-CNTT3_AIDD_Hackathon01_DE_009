-- Reset the whole database (also removes tables you created yourself), then reload sample data.
-- Stop the backend before running this file, start it again afterwards.
DROP DATABASE IF EXISTS stockroom_db;
CREATE DATABASE stockroom_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE stockroom_db;

CREATE TABLE materials (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  category VARCHAR(10) NOT NULL,
  unit VARCHAR(20) NOT NULL,
  pack_size INT NOT NULL,
  unit_price INT NOT NULL,
  stock_quantity INT NOT NULL
);

CREATE TABLE issue_requests (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  material_id BIGINT NOT NULL,
  department_name VARCHAR(100) NOT NULL,
  needed_date DATE NOT NULL,
  quantity INT NOT NULL,
  unit_price INT NOT NULL,
  base_amount INT NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
  modify_count INT NOT NULL DEFAULT 0,
  added_amount INT NOT NULL DEFAULT 0,
  delivery_type VARCHAR(10) NULL,
  handling_fee INT NOT NULL DEFAULT 0,
  delivery_fee INT NOT NULL DEFAULT 0,
  total_amount INT NOT NULL DEFAULT 0,
  issued_date DATE NULL,
  CONSTRAINT fk_requests_material FOREIGN KEY (material_id) REFERENCES materials(id)
);

-- Default system date (STOCKROOM_TODAY): 2026-12-18

INSERT INTO materials (id, name, category, unit, pack_size, unit_price, stock_quantity) VALUES
  (1, 'Giay A4 Double A', 'OFFICE', 'ram', 5, 72000, 150),
  (2, 'But bi Thien Long', 'OFFICE', 'cay', 10, 4000, 300),
  (3, 'Bang keo trong', 'OFFICE', 'cuon', 6, 9000, 96),
  (4, 'Nuoc lau san', 'CLEANING', 'chai', 4, 52000, 60),
  (5, 'Giay ve sinh cuon', 'CLEANING', 'cuon', 10, 6000, 400),
  (6, 'Gang tay cao su', 'CLEANING', 'doi', 2, 18000, 30),
  (7, 'Chuot khong day', 'IT', 'cai', 1, 250000, 25),
  (8, 'Muc in HP 05A', 'IT', 'hop', 1, 1150000, 12);

INSERT INTO issue_requests (id, material_id, department_name, needed_date, quantity, unit_price, base_amount, status, modify_count, added_amount, delivery_type, handling_fee, delivery_fee, total_amount, issued_date) VALUES
  ( 1, 1, 'Ke toan', '2026-12-18', 20, 72000, 1440000, 'PENDING', 0, 0, NULL, 0, 0, 0, NULL),
  ( 2, 2, 'Nhan su', '2026-12-22', 50, 4000, 200000, 'PENDING', 0, 0, NULL, 0, 0, 0, NULL),
  ( 3, 4, 'Hanh chinh', '2026-12-17', 8, 52000, 416000, 'PENDING', 0, 0, NULL, 0, 0, 0, NULL),
  ( 4, 7, 'Phong IT', '2026-12-21', 10, 250000, 2500000, 'APPROVED', 0, 0, NULL, 0, 0, 0, NULL),
  ( 5, 5, 'Hanh chinh', '2026-12-23', 100, 6000, 600000, 'APPROVED', 0, 0, NULL, 0, 0, 0, NULL),
  ( 6, 8, 'Ke toan', '2026-12-28', 6, 1150000, 6900000, 'PENDING', 0, 0, NULL, 0, 0, 0, NULL),
  ( 7, 5, 'Kinh doanh', '2026-12-29', 60, 6000, 120000, 'PENDING', 3, 240000, NULL, 0, 0, 0, NULL),
  ( 8, 6, 'Marketing', '2026-12-24', 40, 18000, 720000, 'APPROVED', 0, 0, NULL, 0, 0, 0, NULL),
  ( 9, 1, 'Kinh doanh', '2027-01-05', 30, 72000, 2160000, 'APPROVED', 0, 0, NULL, 0, 0, 0, NULL),
  (10, 2, 'Marketing', '2027-01-06', 40, 4000, 160000, 'PENDING', 0, 0, NULL, 0, 0, 0, NULL),
  (11, 4, 'Nhan su', '2026-12-20', 12, 52000, 624000, 'REJECTED', 0, 0, NULL, 0, 0, 0, NULL),
  (12, 7, 'Ke toan', '2026-12-19', 3, 250000, 500000, 'PENDING', 1, 250000, NULL, 0, 0, 0, NULL),
  (13, 1, 'Hanh chinh', '2026-12-02', 40, 72000, 2880000, 'ISSUED', 0, 0, 'PICKUP', 57000, 0, 2937000, '2026-12-02'),
  (14, 5, 'Hanh chinh', '2026-12-05', 200, 6000, 900000, 'ISSUED', 1, 276000, 'DOOR', 23000, 30000, 1229000, '2026-12-04'),
  (15, 6, 'Marketing', '2026-12-15', 20, 18000, 360000, 'ISSUED', 0, 0, 'PICKUP', 10000, 0, 370000, '2026-12-15'),
  (16, 8, 'Phong IT', '2026-12-10', 2, 1150000, 1150000, 'ISSUED', 1, 1150000, 'DOOR', 46000, 0, 2346000, '2026-12-10'),
  (17, 2, 'Kinh doanh', '2026-12-11', 60, 4000, 240000, 'ISSUED', 0, 0, 'PICKUP', 10000, 0, 250000, '2026-12-12'),
  (18, 7, 'Nhan su', '2026-12-16', 4, 250000, 1000000, 'ISSUED', 0, 0, 'DOOR', 20000, 30000, 1050000, '2026-12-16'),
  (19, 3, 'Ke toan', '2026-11-27', 24, 9000, 216000, 'ISSUED', 0, 0, 'PICKUP', 10000, 0, 226000, '2026-11-27'),
  (20, 1, 'Ke toan', '2025-12-10', 50, 72000, 3600000, 'ISSUED', 0, 0, 'PICKUP', 72000, 0, 3672000, '2025-12-10'),
  (21, 4, 'Hanh chinh', '2025-12-19', 16, 52000, 832000, 'ISSUED', 0, 0, 'DOOR', 16000, 30000, 878000, '2025-12-19'),
  (22, 3, 'Kinh doanh', '2026-12-21', 18, 9000, 162000, 'PENDING', 0, 0, NULL, 0, 0, 0, NULL);
