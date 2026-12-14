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
import jakarta.mail.*;
import jakarta.mail.Authenticator;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.internet.*;

public class EmailService {

    private final String host = System.getenv("SMTP_HOST");
    private final String port = System.getenv("SMTP_PORT");
    private final String username = System.getenv("SMTP_USERNAME");
    private final String fromAddress = System.getenv("MAIL_FROM");
    private final String password = System.getenv("SMTP_PASSWORD");

    public void sendPasswordResetEmail(String toEmail, String resetLink) {
    System.out.println("Preparing to send password reset email to: " + toEmail);
    System.out.println("SMTP Host: " + host);
    System.out.println("SMTP Port: " + port);
    System.out.println("SMTP Username: " + username);
    System.out.println("MAIL_FROM: " + fromAddress);
    System.out.println("Reset Link: " + resetLink);

    // --- SMTP Properties (Password-based AUTH) ---
    Properties props = new Properties();
    props.put("mail.smtp.host", host);
    props.put("mail.smtp.port", port);
    props.put("mail.smtp.auth", "true");
    props.put("mail.smtp.starttls.enable", "true");

    // IMPORTANT: Do NOT force XOAUTH2
    // props.put("mail.smtp.auth.mechanisms", "XOAUTH2");  // REMOVE THIS

    System.out.println("SMTP properties set: " + props);

    Session session = Session.getInstance(props);
    System.out.println("Email session created successfully for: " + toEmail);

    MimeMessage message = new MimeMessage(session);
    System.out.println("Email message object created successfully for: " + toEmail);

    try {
        message.setFrom(new InternetAddress(fromAddress));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail));
        message.setSubject("Reset your password");
        message.setText(
            "We received a request to reset your password.\n\n" +
            "Click the link below to choose a new password. This link expires in 15 minutes:\n\n" +
            resetLink + "\n\n" +
            "If you didn't request this, you can safely ignore this email."
        );

        message.writeTo(System.out);
    } catch (MessagingException | IOException e) {
        System.err.println("Failed to create email message for: " + toEmail);
        throw new RuntimeException("Failed to create email message", e);
    }

    System.out.println("Email message created successfully for: " + toEmail);

    // --- Send Email Using Password-Based SMTP AUTH ---
    try (Transport transport = session.getTransport("smtp")) {
        System.out.println("Connecting to SMTP server using password-based authentication...");
        transport.connect(host, username, password);   // <-- USE REAL PASSWORD OR APP PASSWORD
        transport.sendMessage(message, message.getAllRecipients());
        System.out.println("Password reset email sent successfully to: " + toEmail);
    } catch (MessagingException e) {
        System.err.println("Failed to send password reset email to: " + toEmail);
        throw new RuntimeException("Failed to send password reset email", e);
    }
}

    /**
     * Sends a plain-text email using the same SMTP settings as the password reset
     * (SMTP_HOST, SMTP_PORT, SMTP_USERNAME, SMTP_PASSWORD, MAIL_FROM from bin/setenv.sh).
     * Used by notifications. Times out after 20 seconds instead of hanging the caller.
     */
    public void sendEmail(String toEmail, String subject, String body) throws MessagingException {
        if (host == null || host.isBlank() || fromAddress == null || fromAddress.isBlank()) {
            throw new MessagingException("SMTP_HOST / MAIL_FROM are not set in Tomcat's environment (bin/setenv.sh)");
        }
        Properties props = new Properties();
        props.put("mail.smtp.host", host);
        props.put("mail.smtp.port", port == null || port.isBlank() ? "587" : port);
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.connectiontimeout", "20000");
        props.put("mail.smtp.timeout", "20000");
        props.put("mail.smtp.writetimeout", "20000");

        Session session = Session.getInstance(props);
        MimeMessage message = new MimeMessage(session);
        message.setFrom(new InternetAddress(fromAddress));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail));
        message.setSubject(subject, "UTF-8");
        message.setText(body, "UTF-8");

        try (Transport transport = session.getTransport("smtp")) {
            transport.connect(host, username, password);
            transport.sendMessage(message, message.getAllRecipients());
        }
        System.out.println("Email sent to " + toEmail + ": " + subject);
    }
     /**
     * Sends a short text email with one CSV attachment, using the same SMTP
     * settings as the password reset email. Throws RuntimeException on failure.
     */
    public void sendCsvEmail(String toEmail, String subject, String bodyText, String fileName, String csv) {
        Properties props = new Properties();
        props.put("mail.smtp.host", host);
        props.put("mail.smtp.port", port);
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        Session session = Session.getInstance(props);

        MimeMessage message = new MimeMessage(session);
        try {
            message.setFrom(new InternetAddress(fromAddress));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail));
            message.setSubject(subject, "UTF-8");

            MimeBodyPart text = new MimeBodyPart();
            text.setText(bodyText, "UTF-8");

            MimeBodyPart attachment = new MimeBodyPart();
            attachment.setContent(csv, "text/csv; charset=UTF-8");
            attachment.setFileName(fileName);
            attachment.setDisposition(jakarta.mail.Part.ATTACHMENT);

            MimeMultipart multipart = new MimeMultipart();
            multipart.addBodyPart(text);
            multipart.addBodyPart(attachment);
            message.setContent(multipart);
        } catch (MessagingException e) {
            throw new RuntimeException("Failed to create CSV email", e);
        }

        try (Transport transport = session.getTransport("smtp")) {
            transport.connect(host, username, password);
            transport.sendMessage(message, message.getAllRecipients());
            System.out.println("CSV email " + fileName + " sent to: " + toEmail);
        } catch (MessagingException e) {
            throw new RuntimeException("Failed to send CSV email", e);
        }
    }


/*
    NOT WORKING - USE PASSWORD-BASED SMTP AUTH INSTEAD, TOKEN worked
    public void sendPasswordResetEmail(String toEmail, String resetLink) {
        System.out.println("Preparing to send password reset email to: " + toEmail);
        System.out.println("SMTP Host: " + host);
        System.out.println("SMTP Port: " + port);
        System.out.println("SMTP Username: " + username);
        System.out.println("MAIL_FROM: " + fromAddress);
        System.out.println("Reset Link: " + resetLink);

        String accessToken;
        try {
            OAuthTokenProvider tokenProvider = new OAuthTokenProvider();
            accessToken = tokenProvider.getAccessToken();
            System.out.println("Access token obtained successfully for: " + toEmail);
            System.out.println("======= ACCESS TOKEN=======");
            System.out.println(accessToken);
            System.out.println("====================================");
        } catch (Exception e) {
            System.err.println("Failed to obtain access token for: " + toEmail);
            e.printStackTrace();
            throw new RuntimeException("Failed to obtain access token", e);
        }

        Properties props = new Properties();
        props.put("mail.smtp.host", host);
        props.put("mail.smtp.port", port);
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.auth.mechanisms", "XOAUTH2");
        System.out.println("SMTP properties set: " + props);

        Session session = Session.getInstance(props);
        System.out.println("Email session created successfully for: " + toEmail);
        

        MimeMessage message = new MimeMessage(session);
        System.out.println("Email message object created successfully for: " + toEmail);

        try{
        message.setFrom(new InternetAddress(fromAddress));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail));
        message.setSubject("Reset your password");
        message.setText(
            "We received a request to reset your password.\n\n" +
            "Click the link below to choose a new password. This link expires in 15 minutes:\n\n" +
            resetLink + "\n\n" +
            "If you didn't request this, you can safely ignore this email.");
        message.writeTo(System.out);
        }
        catch (MessagingException e) {
            System.err.println("Failed to create email message for: " + toEmail);
            System.out.println("Failed to create email message for: " + toEmail);
            e.printStackTrace();
            throw new RuntimeException("Failed to create email message", e);
        }
        catch (IOException e) {
            System.err.println("Failed to write email message to output for: " + toEmail);
            System.out.println("Failed to write email message to output for: " + toEmail);
            e.printStackTrace();
            throw new RuntimeException("Failed to write email message to output", e);
        }
        
        System.out.println("Email message created successfully for: " + toEmail);

        try (Transport transport = session.getTransport("smtp")) {
            transport.connect(host, username, accessToken);
            transport.sendMessage(message, message.getAllRecipients());
            System.out.println("Password reset email sent successfully to: " + toEmail);
        }
        catch (MessagingException e) {
            System.err.println("Failed to send password reset email to: " + toEmail);
            System.out.println("Failed to send password reset email to: " + toEmail);
            e.printStackTrace();
            throw new RuntimeException("Failed to send password reset email", e);
        }
        catch (Exception e) {
            System.err.println("Unexpected error occurred while sending password reset email to: " + toEmail);
            System.out.println("Unexpected error occurred while sending password reset email to: " + toEmail);
            e.printStackTrace();
            throw new RuntimeException("Unexpected error occurred while sending password reset email", e);
        }

    }
    */
}