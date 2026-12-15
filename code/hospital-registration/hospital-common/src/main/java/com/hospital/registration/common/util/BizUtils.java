package com.hospital.registration.common.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.UUID;

/**
 * 通用工具类：业务订单号生成、敏感字段脱敏。
 */
public final class BizUtils {

    private static final DateTimeFormatter ORDER_NO_FMT =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private BizUtils() {
    }

    /**
     * 生成业务订单号：毫秒时间戳(17位) + 15 位随机十六进制，共 32 位。
     * <p>唯一性由数据库 uk_order_no 唯一约束兜底。</p>
     */
    public static String genOrderNo() {
        String ts = LocalDateTime.now().format(ORDER_NO_FMT);
        String rand = UUID.randomUUID().toString()
                .replace("-", "")
                .substring(0, 15);
        return ts + rand;
    }

    /**
     * 生成支付幂等键：UUID 去横线，32 位。
     */
    public static String genOutTradeNo() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 手机号脱敏：138****0001。
     */
    public static String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

    /**
     * 身份证号脱敏：保留前 3 后 4。
     */
    public static String maskIdCard(String idCard) {
        if (idCard == null || idCard.length() < 10) {
            return idCard;
        }
        return idCard.substring(0, 3) + "***********" + idCard.substring(idCard.length() - 4);
    }

    /**
     * 判断敏感值是否已是脱敏格式。
     */
    public static boolean isMasked(String value) {
        return value != null && value.contains("*");
    }

    /**
     * 计算不可逆 SHA-256 索引。
     */
    public static String sha256Hex(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(
                    digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 不可用", ex);
        }
    }
}
