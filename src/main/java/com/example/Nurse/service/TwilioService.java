package com.example.Nurse.service;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;

@Service
public class TwilioService {

    @Value("${twilio.from-number}")
    private String fromNumber;

    @Value("${twilio.account-sid}")
    private String accountSid;

    @Value("${twilio.auth-token}")
    private String authToken;

    @PostConstruct
    public void init() {
        Twilio.init(accountSid, authToken);
    }

    public void sendMfaCode(String to, String code) {
        sendSms(to, "Your CHATHRACARE Admin MFA code is: " + code);
    }

    public void sendSms(String to, String messageBody) {
        String formattedNumber = formatPhoneNumber(to);
        System.out.println("=== TWILIO SMS ATTEMPT ===");
        System.out.println("Original: " + to);
        System.out.println("Formatted: " + formattedNumber);
        System.out.println("From: " + fromNumber);

        try {
            Message message = Message.creator(
                    new PhoneNumber(formattedNumber),
                    new PhoneNumber(fromNumber),
                    messageBody).create();
            System.out.println("Twilio: Success - SID: " + message.getSid());
        } catch (com.twilio.exception.ApiException e) {
            System.err.println("Twilio API Error: " + e.getCode() + " - " + e.getMessage());
            System.err.println("Twilio More Info: " + e.getMoreInfo());
            // Intentionally not throwing an exception for general SMS to prevent blocking
            // the main flow.
        } catch (Exception e) {
            System.err.println("Twilio Unexpected Error: " + e.getMessage());
        }
        System.out.println("==========================");
    }

    private String formatPhoneNumber(String phone) {
        if (phone == null)
            return null;
        String clean = phone.replaceAll("[^0-9]", "");
        // If it's a 10-digit number, assume it's an Indian mobile number and prefix
        // with +91
        if (clean.length() == 10) {
            return "+91" + clean;
        }
        // If it already starts with +, return as is
        if (phone.startsWith("+")) {
            return phone;
        }
        // Fallback: add + if missing
        return "+" + clean;
    }
}