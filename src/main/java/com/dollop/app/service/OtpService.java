package com.dollop.app.service;


public interface OtpService {
    String generateAndSendOtp(String email);
    boolean verifyOtp(String email, String otp);
}