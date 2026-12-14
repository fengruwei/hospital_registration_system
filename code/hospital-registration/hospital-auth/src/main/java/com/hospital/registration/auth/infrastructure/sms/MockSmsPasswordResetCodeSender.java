package com.hospital.registration.auth.infrastructure.sms;

import com.hospital.registration.auth.domain.repository.PasswordResetCodeSender;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 短信 Mock 适配器：不接入真实短信服务，仅在日志中输出模拟发送结果。
 */
@Slf4j
@Component
public class MockSmsPasswordResetCodeSender implements PasswordResetCodeSender {

    @Override
    public void send(String username, String maskedPhone, String code, Duration ttl) {
        log.info("【短信Mock】密码重置验证码已模拟发送 username={}, phone={}, code={}, ttlMinutes={}",
                username, maskedPhone, code, ttl.toMinutes());
    }
}
