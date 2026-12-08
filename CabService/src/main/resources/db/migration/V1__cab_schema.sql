CREATE TABLE car (
    car_id INT AUTO_INCREMENT PRIMARY KEY,
    model VARCHAR(255),
    license_plate VARCHAR(255),
    is_available BIT NOT NULL
);

CREATE TABLE driver (
    driver_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255),
    license_number VARCHAR(255),
    phone VARCHAR(255),
    is_available BIT NOT NULL,
    car_id INT UNIQUE,
    FOREIGN KEY (car_id) REFERENCES car(car_id)
);

CREATE TABLE customer (
    customer_id INT AUTO_INCREMENT PRIMARY KEY,
    role VARCHAR(255) NOT NULL,
    username VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    address VARCHAR(255),
    phone VARCHAR(255),
    nic VARCHAR(255),
    driver_id INT UNIQUE,
    FOREIGN KEY (driver_id) REFERENCES driver(driver_id)
);

CREATE TABLE booking (
    booking_id INT AUTO_INCREMENT PRIMARY KEY,
    start_location VARCHAR(255),
    end_location VARCHAR(255),
    distance DOUBLE NOT NULL,
    fare DECIMAL(19,2),
    status VARCHAR(32) NOT NULL,
    waiting_time DOUBLE NOT NULL,
    customer_id INT NOT NULL,
    driver_id INT NOT NULL,
    FOREIGN KEY (customer_id) REFERENCES customer(customer_id),
    FOREIGN KEY (driver_id) REFERENCES driver(driver_id),
    INDEX booking_driver_status (driver_id, status)
);

CREATE TABLE bill (
    bill_id INT AUTO_INCREMENT PRIMARY KEY,
    booking_id INT NOT NULL UNIQUE,
    base_fare DECIMAL(19,2),
    waiting_time_charge DECIMAL(19,2),
    taxes DECIMAL(19,2),
    discount DECIMAL(19,2),
    total_amount DECIMAL(19,2),
    FOREIGN KEY (booking_id) REFERENCES booking(booking_id)
);

CREATE TABLE price_config (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    base_fare DECIMAL(19,4),
    waiting_time_charge DECIMAL(19,4),
    tax_rate DECIMAL(19,4),
    discount_rate DECIMAL(19,4)
);

INSERT INTO price_config (id, base_fare, waiting_time_charge, tax_rate, discount_rate)
VALUES (1, 100.00, 2.00, 5.00, 0.00);
