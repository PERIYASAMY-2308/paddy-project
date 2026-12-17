package com.paddy.service;

import org.springframework.stereotype.Service;

/**
 * Integration point for SMS / app push notifications.
 * Plug in a provider (MSG91, Twilio, Gupshup, Firebase, etc.) here. Never log message bodies that contain OTPs.
 */
@Service
public class SmsService {
    public void send(String mobile, String message) {
        // TODO: call SMS gateway API
    }
}
