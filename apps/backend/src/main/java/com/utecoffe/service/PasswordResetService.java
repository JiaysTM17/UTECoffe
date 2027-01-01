package com.utecoffe.service;

public interface PasswordResetService {

    void sendOtp(String email);

    Long verifyOtp(String email, String otp);

    void resetPassword(Long otpId, String newPassword);
}