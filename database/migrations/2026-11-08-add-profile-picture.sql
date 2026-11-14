USE `int_app`;

-- User records are stored in `accounts` in this application.
SET @profile_picture_column_exists = (
  SELECT COUNT(*)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'accounts'
    AND COLUMN_NAME = 'profile_picture'
);

SET @profile_picture_migration = IF(
  @profile_picture_column_exists = 0,
  'ALTER TABLE `accounts` ADD COLUMN `profile_picture` VARCHAR(255) NULL AFTER `phone`',
  'SELECT 1'
);

PREPARE profile_picture_statement FROM @profile_picture_migration;
EXECUTE profile_picture_statement;
DEALLOCATE PREPARE profile_picture_statement;
