-- =====================================================================
-- PoolPro: ažuriranje baze na najnoviju verziju
-- Može se pokrenuti više puta: svaki korak prvo provjeri da li je već urađen.
-- Ne briše podatke.
-- =====================================================================
USE poolprodb;

DROP PROCEDURE IF EXISTS pp_dodaj_kolonu;
DROP PROCEDURE IF EXISTS pp_preimenuj_img;
DROP PROCEDURE IF EXISTS pp_unique_cart;
DROP PROCEDURE IF EXISTS pp_cascade_item_photo;

DELIMITER $$

-- dodaje kolonu samo ako je još nema
CREATE PROCEDURE pp_dodaj_kolonu(IN p_tabela VARCHAR(64), IN p_kolona VARCHAR(64), IN p_definicija VARCHAR(255))
BEGIN
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
                 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = p_tabela AND COLUMN_NAME = p_kolona) THEN
    SET @pp_sql = CONCAT('ALTER TABLE `', p_tabela, '` ADD COLUMN `', p_kolona, '` ', p_definicija);
    PREPARE pp_stmt FROM @pp_sql;
    EXECUTE pp_stmt;
    DEALLOCATE PREPARE pp_stmt;
  END IF;
END$$

-- preimenuje kolonu img u img_path samo ako se još zove img
CREATE PROCEDURE pp_preimenuj_img(IN p_tabela VARCHAR(64), IN p_definicija VARCHAR(255))
BEGIN
  IF EXISTS (SELECT 1 FROM information_schema.COLUMNS
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = p_tabela AND COLUMN_NAME = 'img') THEN
    SET @pp_sql = CONCAT('ALTER TABLE `', p_tabela, '` CHANGE COLUMN `img` `img_path` ', p_definicija);
    PREPARE pp_stmt FROM @pp_sql;
    EXECUTE pp_stmt;
    DEALLOCATE PREPARE pp_stmt;
  END IF;
END$$

-- jedna korpa po klijentu
CREATE PROCEDURE pp_unique_cart()
BEGIN
  IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS
                 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cart' AND INDEX_NAME = 'uq_cart_client') THEN
    ALTER TABLE cart ADD UNIQUE KEY uq_cart_client (id_client);
  END IF;
END$$

-- kad se obriše artikal, brišu se i njegove slike
CREATE PROCEDURE pp_cascade_item_photo()
BEGIN
  IF EXISTS (SELECT 1 FROM information_schema.TABLE_CONSTRAINTS
             WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'item_photo'
               AND CONSTRAINT_NAME = 'fk_item_photo_item1' AND CONSTRAINT_TYPE = 'FOREIGN KEY') THEN
    ALTER TABLE item_photo DROP FOREIGN KEY fk_item_photo_item1;
    ALTER TABLE item_photo ADD CONSTRAINT fk_item_photo_item
      FOREIGN KEY (item_id_item) REFERENCES item (id_item)
      ON DELETE CASCADE ON UPDATE CASCADE;
  END IF;
END$$

DELIMITER ;

-- 1) nove kolone
CALL pp_dodaj_kolonu('user', 'password_changed_at', 'DATETIME(6) NULL');
CALL pp_dodaj_kolonu('message', 'is_read', 'TINYINT NOT NULL DEFAULT 0');
CALL pp_dodaj_kolonu('item_review', 'timestamp', 'TIMESTAMP DEFAULT CURRENT_TIMESTAMP');
CALL pp_dodaj_kolonu('project_comment', 'timestamp', 'TIMESTAMP DEFAULT CURRENT_TIMESTAMP');

-- 2) img -> img_path
CALL pp_preimenuj_img('item_photo', 'VARCHAR(255) NOT NULL');
CALL pp_preimenuj_img('photo', 'VARCHAR(255) NULL');

-- 3) automatski ID-evi i zadane vrijednosti vremena
ALTER TABLE `order`         MODIFY COLUMN `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE `message`       MODIFY COLUMN `timestamp`  TIMESTAMP DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE `order_complaint` MODIFY COLUMN `timestamp` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE `item_photo`    MODIFY COLUMN `iditem_photo` INT NOT NULL AUTO_INCREMENT;
ALTER TABLE `photo`         MODIFY COLUMN `id_photo` INT NOT NULL AUTO_INCREMENT;

-- 4) tabela za refresh tokene
CREATE TABLE IF NOT EXISTS `poolprodb`.`refresh_token` (
  `id_refresh_token` INT NOT NULL AUTO_INCREMENT,
  `id_user` INT NOT NULL,
  `token_hash` CHAR(64) NOT NULL,
  `expires_at` DATETIME(6) NOT NULL,
  `created_at` DATETIME(6) NOT NULL,
  `revoked_at` DATETIME(6) NULL,
  PRIMARY KEY (`id_refresh_token`),
  UNIQUE INDEX `uq_refresh_token_hash` (`token_hash`),
  INDEX `idx_refresh_token_user` (`id_user`),
  CONSTRAINT `fk_refresh_token_user`
    FOREIGN KEY (`id_user`) REFERENCES `poolprodb`.`user` (`id_user`)
    ON DELETE CASCADE
) ENGINE = InnoDB;

-- 5) ograničenja
CALL pp_unique_cart();
CALL pp_cascade_item_photo();

-- 6) podrška za č, ć, š, ž, đ i emoji
ALTER DATABASE poolprodb CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE `message`           CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE `item_comment`      CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE `project_comment`   CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE `task_comment`      CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE `project_complaint` CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE `order_complaint`   CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE `item_review`       CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE `item`              CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE `item_photo`        CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE `photo`             CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- čišćenje pomoćnih procedura
DROP PROCEDURE IF EXISTS pp_dodaj_kolonu;
DROP PROCEDURE IF EXISTS pp_preimenuj_img;
DROP PROCEDURE IF EXISTS pp_unique_cart;
DROP PROCEDURE IF EXISTS pp_cascade_item_photo;

-- provjera: mora vratiti jedan red sa nazivom kolone
SELECT COLUMN_NAME FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = 'poolprodb' AND TABLE_NAME = 'user' AND COLUMN_NAME = 'password_changed_at';
