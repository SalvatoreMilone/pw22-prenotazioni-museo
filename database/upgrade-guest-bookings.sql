-- Add guest booking fields to the current schema.
-- Run this script with the database setup account before starting the application.
SET @guest_ddl = IF(EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'visit_slot' AND column_name = 'description'
), 'SELECT 1', 'ALTER TABLE visit_slot ADD COLUMN description VARCHAR(320) NOT NULL DEFAULT '''' AFTER title');
PREPARE guest_upgrade FROM @guest_ddl;
EXECUTE guest_upgrade;
DEALLOCATE PREPARE guest_upgrade;

SET @guest_ddl = IF(EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'booking' AND column_name = 'email'
), 'SELECT 1', 'ALTER TABLE booking ADD COLUMN email VARCHAR(254) NULL AFTER created_at_utc');
PREPARE guest_upgrade FROM @guest_ddl;
EXECUTE guest_upgrade;
DEALLOCATE PREPARE guest_upgrade;

SET @guest_ddl = IF(EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'booking' AND column_name = 'phone'
), 'SELECT 1', 'ALTER TABLE booking ADD COLUMN phone VARCHAR(32) NULL AFTER email');
PREPARE guest_upgrade FROM @guest_ddl;
EXECUTE guest_upgrade;
DEALLOCATE PREPARE guest_upgrade;
