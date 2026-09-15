package com.dollop.app.service.impl;

import com.dollop.app.entity.OtpToken;
import com.dollop.app.repository.OtpTokenRepository;
import com.dollop.app.service.OtpService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
public class OtpServiceImpl implements OtpService {

    @Autowired private OtpTokenRepository otpRepository;
    @Autowired private JavaMailSender mailSender;
    private static final SecureRandom random = new SecureRandom();

    @Override
    @Transactional
    public String generateAndSendOtp(String email) {
        // Remove old OTP
        otpRepository.deleteByEmail(email);
        String otp = String.format("%06d", random.nextInt(1000000));
        OtpToken token = new OtpToken();
        token.setEmail(email);
        token.setOtp(otp);
        token.setExpiryTime(LocalDateTime.now().plusMinutes(5));
        otpRepository.save(token);
        
        // Print to console – always works
        System.out.println("=========================================");
        System.out.println("OTP for " + email + " is: " + otp);
        System.out.println("=========================================");
        
        // Try to send email, but never let it break the transaction
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setTo(email);
            msg.setSubject("Your OTP for SalesTracker");
            msg.setText("Your OTP is: " + otp + "\nValid for 5 minutes.");
            mailSender.send(msg);
        } catch (Exception e) {
            System.err.println("Email sending failed: " + e.getMessage());
            // Do NOT throw – the OTP is still saved and printed to console
        }
        return otp;
    }

    @Override
    public boolean verifyOtp(String email, String otp) {
        return otpRepository.findByEmailAndOtp(email, otp)
                .filter(t -> t.getExpiryTime().isAfter(LocalDateTime.now()) && !t.isVerified())
                .map(t -> {
                    t.setVerified(true);
                    otpRepository.save(t);
                    return true;
                }).orElse(false);
    }
}