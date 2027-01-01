package com.utecoffe.service.impl;

import com.utecoffe.entity.PasswordResetOtp;
import com.utecoffe.entity.User;
import com.utecoffe.repository.PasswordResetOtpRepository;
import com.utecoffe.repository.UserRepository;
import com.utecoffe.service.EmailService;
import com.utecoffe.service.PasswordResetService;
import com.utecoffe.security.LoginPolicy;

import lombok.RequiredArgsConstructor;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;



@Service
@RequiredArgsConstructor
public class PasswordResetServiceImpl implements PasswordResetService {

    private final PasswordResetOtpRepository otpRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final LoginPolicy loginPolicy;

    private final SecureRandom secureRandom = new SecureRandom();
    private final BCryptPasswordEncoder otpEncoder = new BCryptPasswordEncoder();

    private static final int OTP_EXPIRY_MINUTES = 5;
    private static final int MAX_ATTEMPTS = 5;
    private static final int RESEND_COOLDOWN_SECONDS = 60;

    @Override
    @Transactional
    public void sendOtp(String email) {

        String normalizedEmail = email.trim().toLowerCase();

        Optional<User> userOptional = userRepository.findByEmail(normalizedEmail);

        if (userOptional.isEmpty()) {
            return;
        }

        User user = userOptional.get();

        Optional<PasswordResetOtp> latestOtp =
                otpRepository.findTopByUser_IdAndUsedFalseOrderByCreatedAtDesc(
                        user.getId()
                );

        LocalDateTime now = LocalDateTime.now();

        if (latestOtp.isPresent()) {
            PasswordResetOtp existingOtp = latestOtp.get();

            if (existingOtp.getLastSentAt() != null
                    && existingOtp.getLastSentAt()
                    .plusSeconds(RESEND_COOLDOWN_SECONDS)
                    .isAfter(now)) {

                throw new IllegalStateException(
                        "Vui lòng chờ trước khi yêu cầu gửi lại mã OTP."
                );
            }
        }

        List<PasswordResetOtp> oldOtps =
                otpRepository.findByUser_IdAndUsedFalse(user.getId());

        for (PasswordResetOtp oldOtp : oldOtps) {
            oldOtp.setUsed(true);
        }

        otpRepository.saveAll(oldOtps);

        String otp = String.format(
                "%06d",
                secureRandom.nextInt(1_000_000)
        );

        PasswordResetOtp resetOtp = PasswordResetOtp.builder()
                .user(user)
                .otpHash(otpEncoder.encode(otp))
                .expiresAt(now.plusMinutes(OTP_EXPIRY_MINUTES))
                .lastSentAt(now)
                .attempts(0)
                .verified(false)
                .used(false)
                .build();

        otpRepository.save(resetOtp);

        emailService.sendPasswordResetOtp(user.getEmail(), otp);
    }

    @Override
    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public Long verifyOtp(String email, String otp) {

        String normalizedEmail = email.trim().toLowerCase();

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Mã OTP không hợp lệ hoặc đã hết hạn."
                ));

        PasswordResetOtp resetOtp = otpRepository
                .findTopByUser_IdAndUsedFalseOrderByCreatedAtDesc(user.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Mã OTP không hợp lệ hoặc đã hết hạn."
                ));

        LocalDateTime now = LocalDateTime.now();

        if (Boolean.TRUE.equals(resetOtp.getUsed())
                || resetOtp.getExpiresAt().isBefore(now)
                || Boolean.TRUE.equals(resetOtp.getVerified())) {

            throw new IllegalArgumentException(
                    "Mã OTP không hợp lệ hoặc đã hết hạn."
            );
        }

        if (resetOtp.getAttempts() >= MAX_ATTEMPTS) {
            throw new IllegalArgumentException(
                    "Bạn đã nhập sai OTP quá số lần cho phép."
            );
        }

        resetOtp.setAttempts(resetOtp.getAttempts() + 1);

        if (!otpEncoder.matches(otp, resetOtp.getOtpHash())) {
            otpRepository.save(resetOtp);

            throw new IllegalArgumentException(
                    "Mã OTP không chính xác."
            );
        }

        resetOtp.setVerified(true);
        otpRepository.save(resetOtp);

        return resetOtp.getId();
    }

    @Override
    @Transactional
    public void resetPassword(Long otpId, String newPassword) {

        PasswordResetOtp resetOtp = otpRepository.findById(otpId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Yêu cầu đặt lại mật khẩu không hợp lệ."
                ));

        LocalDateTime now = LocalDateTime.now();

        if (Boolean.TRUE.equals(resetOtp.getUsed())
                || !Boolean.TRUE.equals(resetOtp.getVerified())
                || resetOtp.getExpiresAt().isBefore(now)) {

            throw new IllegalArgumentException(
                    "Yêu cầu đặt lại mật khẩu không hợp lệ hoặc đã hết hạn."
            );
        }

        if (newPassword == null || newPassword.length() < 6) {
            throw new IllegalArgumentException(
                    "Mật khẩu phải có ít nhất 6 ký tự."
            );
        }
        
        if (!loginPolicy.allows(newPassword)) {
            throw new IllegalArgumentException(
                    "Mật khẩu này không được phép sử dụng."
            );
        }

        User user = resetOtp.getUser();

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        resetOtp.setUsed(true);
        resetOtp.setVerified(false);
        otpRepository.save(resetOtp);

        List<PasswordResetOtp> otherOtps =
                otpRepository.findByUser_IdAndUsedFalse(user.getId());

        for (PasswordResetOtp otherOtp : otherOtps) {
            otherOtp.setUsed(true);
        }

        otpRepository.saveAll(otherOtps);
    }
}