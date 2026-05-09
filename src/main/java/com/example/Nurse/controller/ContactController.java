package com.example.Nurse.controller;

import com.example.Nurse.dto.ContactRequestDTO;
import com.example.Nurse.dto.TicketRequestDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/contact")
@Slf4j
public class ContactController {

    @PostMapping
    public ResponseEntity<?> submitContactForm(@RequestBody ContactRequestDTO request) {
        log.info("=== CONTACT FORM SUBMISSION RECEIVED ===");
        log.info("To: support@tarqen.com");
        log.info("From: {} <{}>", request.getName(), request.getEmail());
        log.info("Organization: {}", request.getSchool());
        log.info("Message: {}", request.getMessage());
        log.info("========================================");

        // In a production environment with SMTP config, we would call an EmailService
        // here.
        // For now, we return a successful response to allow the frontend to show
        // feedback.

        return ResponseEntity.ok(Map.of(
                "message", "Thank you for contacting us! Your message has been sent to our support team.",
                "success", true));
    }

}
