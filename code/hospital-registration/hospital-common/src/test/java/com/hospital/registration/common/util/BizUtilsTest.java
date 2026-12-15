package com.hospital.registration.common.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 通用工具类测试。
 */
class BizUtilsTest {

    @Test
    @DisplayName("订单号生成：非空且唯一")
    void genOrderNo_unique() {
        String a = BizUtils.genOrderNo();
        String b = BizUtils.genOrderNo();
        assertNotNull(a);
        assertEquals(32, a.length());
        assertNotEquals(a, b);
    }

    @Test
    @DisplayName("支付幂等键：32 位")
    void genOutTradeNo_length() {
        String outTradeNo = BizUtils.genOutTradeNo();
        assertNotNull(outTradeNo);
        assertEquals(32, outTradeNo.length());
    }

    @Test
    @DisplayName("手机号脱敏")
    void maskPhone() {
        assertEquals("138****0001", BizUtils.maskPhone("13800000001"));
    }

    @Test
    @DisplayName("身份证号脱敏")
    void maskIdCard() {
        assertEquals("110***********1234", BizUtils.maskIdCard("110101199001011234"));
    }

    @Test
    @DisplayName("SHA-256 不可逆索引")
    void sha256Hex() {
        assertEquals(
                "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                BizUtils.sha256Hex("abc"));
    }

    @Test
    @DisplayName("识别脱敏值")
    void isMasked() {
        assertEquals(true, BizUtils.isMasked("138****0001"));
        assertEquals(false, BizUtils.isMasked("13800000001"));
    }
}
