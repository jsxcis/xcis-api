package xcispkg;

import java.io.*;
import java.net.*;
import java.sql.*;
import javax.sql.*;
import java.text.*;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.util.*;
import xcispkg.*;
import java.time.Duration;
import java.security.SecureRandom;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;

public class PasswordResetService
{  

    private final EmailService emailService = new EmailService();
    private final String frontendUrl = System.getenv("FRONTEND_URL");

    private static final Duration TOKEN_TTL = Duration.ofMinutes(15);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    public void requestReset(String userID) {
       System.out.println("Requesting password reset for user: " + userID);
        API api = new API();
       	
        String rawToken = generateRawToken();
        System.out.println("Generated raw token: " + rawToken);
        String tokenHash = sha256Hex(rawToken);
        System.out.println("Generated token hash: " + tokenHash);

        PasswordResetToken token = new PasswordResetToken();
        token.setUserId(userID);
        token.setTokenHash(tokenHash);
        token.setExpiresAt(Instant.now().plus(TOKEN_TTL));
        token.setUsed(false);
        api.savePasswordResetToken(token);
        
        String email = api.findEmailByUserID(userID);

        if (email != null && !email.isEmpty())
        {
            System.out.println("Generating reset link for user: " + userID);
            String resetLink = frontendUrl + "/reset-password?token=" + rawToken;
            emailService.sendPasswordResetEmail(email, resetLink);
            System.out.println("Password reset email sent to: " + email);
        }
        else
        {
            System.out.println("No email found for user: " + userID);
        }
    }
    public boolean resetPassword(String rawToken, String newPassword) {
        System.out.println("Resetting password for token: " + rawToken);
        API api = new API();
        PasswordResetToken token = api.getPasswordResetTokenByHash(sha256Hex(rawToken));
        if (token == null || token.isUsed() || Instant.now().isAfter(token.getExpiresAt())) {
            System.out.println("Invalid or expired reset token.");
            return false;
        }
        String userID = token.getUserId();
        System.out.println("Found user ID: " + userID);
        if (api.updatePassword(userID, newPassword)) {
            api.markPasswordResetTokenAsUsed(token.getId());
            return true;
        }
        return false;
    }
    private String generateRawToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
    private String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
    

}