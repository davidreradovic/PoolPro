ALTER TABLE `user` ADD COLUMN password_changed_at DATETIME(6) NULL;

-- jedna korpa po klijentu (prvo provjeri duplikate:
-- SELECT id_client, COUNT(*) FROM cart GROUP BY id_client HAVING COUNT(*) > 1;)
ALTER TABLE cart ADD UNIQUE KEY uq_cart_client (id_client);

-- podrška za emoji u porukama i komentarima
ALTER DATABASE poolprodb CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE message           CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE item_comment      CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE project_comment   CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE task_comment      CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE project_complaint CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE order_complaint   CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE item_review       CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;