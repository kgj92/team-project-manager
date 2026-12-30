-- 이미 만든 DB에 한 번만 실행한다. 새로 만드는 DB는 02_create_tables.sql에 포함되어 있다.
USE teamplan_dev;

ALTER TABLE users ADD COLUMN password_changed_at DATETIME(6) NULL AFTER password_hash;
