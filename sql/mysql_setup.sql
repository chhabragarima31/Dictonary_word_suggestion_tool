-- Optional: run once in MySQL Workbench / mysql client.
-- (The app also creates the table automatically if the database already exists.)
CREATE DATABASE IF NOT EXISTS dictionary_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE dictionary_db;

CREATE TABLE IF NOT EXISTS words (
    word_key   VARCHAR(100)  NOT NULL PRIMARY KEY,   -- lower-case lookup key
    word       VARCHAR(100)  NOT NULL,               -- original spelling
    definition VARCHAR(1000) NOT NULL
);

-- Optional: a dedicated user instead of root
-- CREATE USER 'dict_user'@'localhost' IDENTIFIED BY 'change_me';
-- GRANT ALL PRIVILEGES ON dictionary_db.* TO 'dict_user'@'localhost';
