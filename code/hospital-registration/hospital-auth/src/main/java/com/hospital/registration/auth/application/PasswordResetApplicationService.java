package com.hospital.registration.auth.application;

import com.hospital.registration.auth.application.dto.PasswordResetConfirmCommand;
import com.hospital.registration.auth.domain.entity.User;
import com.hospital.registration.auth.domain.repository.PasswordResetCodeRepository;
import com.hospital.registration.auth.domain.repository.PasswordResetCodeSender;
import com.hospital.registration.auth.domain.repository.UserRepository;
import com.hospital.registration.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;

/**
 * 密码重置应用服务。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PasswordResetApplicationService {

    private static final Duration CODE_TTL = Duration.ofMinutes(5);
    private static final int CODE_BOUND = 1_000_000;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordResetCodeRepository passwordResetCodeRepository;
    private final PasswordResetCodeSender passwordResetCodeSender;
    private final BCryptPasswordEncoder passwordEncoder;

    /**
     * 申请密码重置验证码。
     * <p>无论账号是否存在都返回成功，避免泄露账号信息。</p>
     *
     * @param username 账号
     */
    public void request(String username) {
        String normalizedUsername = normalizeUsername(username);
        userRepository.findByUsername(normalizedUsername).ifPresent(user -> {
            String code = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(CODE_BOUND));
            try {
                passwordResetCodeRepository.save(normalizedUsername, code, CODE_TTL);
                passwordResetCodeSender.send(
                        normalizedUsername, user.getPhone(), code, CODE_TTL);
            } catch (RuntimeException ex) {
                log.error("密码重置验证码存储失败", ex);
                throw BizException.of(503, "验证码服务暂不可用，请稍后重试");
            }
        });
    }

    /**
     * 使用一次性验证码重置密码。
     *
     * @param command 重置命令
     */
    @Transactional
    public void confirm(PasswordResetConfirmCommand command) {
        if (!command.getNewPassword().equals(command.getConfirmPassword())) {
            throw BizException.of(400, "两次输入的新密码不一致");
        }

        String normalizedUsername = normalizeUsername(command.getUsername());
        User user = userRepository.findByUsername(normalizedUsername)
                .orElseThrow(() -> BizException.of(400, "验证码无效或已过期"));
        String savedCode;
        try {
            savedCode = passwordResetCodeRepository.consume(normalizedUsername)
                    .orElseThrow(() -> BizException.of(400, "验证码无效或已过期"));
        } catch (BizException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            log.error("密码重置验证码读取失败", ex);
            throw BizException.of(503, "验证码服务暂不可用，请稍后重试");
        }
        if (!constantTimeEquals(savedCode, command.getCode().trim())) {
            throw BizException.of(400, "验证码无效或已过期");
        }

        user.setPassword(passwordEncoder.encode(command.getNewPassword()));
        userRepository.save(user);
    }

    private String normalizeUsername(String username) {
        return username == null ? "" : username.trim();
    }

    private boolean constantTimeEquals(String expected, String actual) {
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8));
    }
}
