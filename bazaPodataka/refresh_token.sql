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