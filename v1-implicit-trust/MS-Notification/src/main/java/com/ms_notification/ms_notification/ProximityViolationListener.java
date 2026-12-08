package com.ms_notification.ms_notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class ProximityViolationListener {
    private static final Logger logger = LoggerFactory.getLogger(ProximityViolationListener.class);

    private final JavaMailSender mailSender;
    private final ObjectMapper objectMapper;
    private final String adminEmail;
    private final String fromEmail;

    public ProximityViolationListener(JavaMailSender mailSender,
                                      ObjectMapper objectMapper,
                                      @Value("${notification.admin-email}") String adminEmail,
                                      @Value("${notification.from-email:}") String fromEmail) {
        this.mailSender = mailSender;
        this.objectMapper = objectMapper;
        this.adminEmail = adminEmail;
        this.fromEmail = fromEmail;
    }

    @KafkaListener(topics = "proximity.violation.detected", groupId = "ms-notification")
    public void handleViolation(String payload) {
        try {
            ProximityViolationEvent event = objectMapper.readValue(payload, ProximityViolationEvent.class);
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(adminEmail);
            if (!fromEmail.isBlank()) {
                message.setFrom(fromEmail);
            }
            message.setSubject("Proximity violation detected");
            message.setText(buildMessageBody(event));
            mailSender.send(message);
        } catch (Exception e) {
            logger.warn("Failed to send notification email", e);
        }
    }

    private String buildMessageBody(ProximityViolationEvent event) {
        return "Proximity violation detected.\n\n"
                + "User: " + event.userId() + "\n"
                + "Other user: " + event.otherUserId() + "\n"
                + "Distance: " + String.format("%.2f", event.distance()) + " m\n"
                + "Threshold: " + String.format("%.2f", event.threshold()) + " m\n"
                + "Timestamp: " + event.timestamp() + "\n";
    }
}
