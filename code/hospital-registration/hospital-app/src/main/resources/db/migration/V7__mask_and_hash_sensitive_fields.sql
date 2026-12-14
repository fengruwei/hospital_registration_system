-- 手机号、身份证号改为脱敏值 + SHA-256 不可逆索引

ALTER TABLE t_user
    ADD COLUMN phone_hash VARCHAR(64) NULL COMMENT '手机号 SHA-256 不可逆索引' AFTER phone,
    ADD COLUMN id_card_hash VARCHAR(64) NULL COMMENT '身份证号 SHA-256 不可逆索引' AFTER id_card,
    ADD KEY idx_phone_hash (phone_hash),
    ADD KEY idx_id_card_hash (id_card_hash);

UPDATE t_user
SET phone_hash = CASE
        WHEN phone IS NULL OR phone = '' OR phone LIKE '%*%' THEN phone_hash
        ELSE SHA2(phone, 256)
    END,
    id_card_hash = CASE
        WHEN id_card IS NULL OR id_card = '' OR id_card LIKE '%*%' THEN id_card_hash
        ELSE SHA2(UPPER(id_card), 256)
    END;

UPDATE t_user
SET phone = CASE
        WHEN phone IS NULL OR phone = '' OR phone LIKE '%*%' THEN phone
        ELSE CONCAT(LEFT(phone, 3), '****', RIGHT(phone, 4))
    END,
    id_card = CASE
        WHEN id_card IS NULL OR id_card = '' OR id_card LIKE '%*%' THEN id_card
        ELSE CONCAT(LEFT(id_card, 3), '***********', RIGHT(id_card, 4))
    END;
