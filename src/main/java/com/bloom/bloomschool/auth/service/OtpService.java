package com.bloom.bloomschool.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class OtpService {

    public enum Purpose { LOGIN, SET_PASSWORD, CHANGE_PASSWORD }

    private record Entry(String otp, Instant issuedAt, Instant expiresAt, int attempts) {}
    private record Ticket(String username, Instant expiresAt) {}

    private static final Duration OTP_TTL = Duration.ofMinutes(5);
    private static final Duration TICKET_TTL = Duration.ofMinutes(10);
    private static final Duration RESEND_COOLDOWN = Duration.ofSeconds(30);
    private static final int MAX_ATTEMPTS = 5;

    private final ConcurrentHashMap<String, Entry> codes = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Ticket> tickets = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    private static String key(Purpose purpose, String username) {
        return purpose + ":" + username;
    }

    public String generate(Purpose purpose, String username) {
        Instant now = Instant.now();
        codes.values().removeIf(e -> now.isAfter(e.expiresAt()));
        tickets.values().removeIf(t -> now.isAfter(t.expiresAt()));

        if (purpose == Purpose.LOGIN) codes.remove(key(Purpose.SET_PASSWORD, username));
        if (purpose == Purpose.SET_PASSWORD) codes.remove(key(Purpose.LOGIN, username));

        String otp = String.format("%06d", random.nextInt(1_000_000));
        codes.put(key(purpose, username), new Entry(otp, now, now.plus(OTP_TTL), 0));
        return otp;
    }

    public Purpose pendingPreSessionPurpose(String username) {
        Instant now = Instant.now();

        for (Purpose purpose : new Purpose[]{Purpose.LOGIN,Purpose.SET_PASSWORD}) {
            Entry entry = codes.get(key(purpose, username));
            if (entry != null && now.isBefore(entry.expiresAt())) {
                return purpose;
            }
        }
        return null;
    }

    public boolean canResend(Purpose purpose, String username) {
        Instant now = Instant.now();
        Entry entry = codes.get(key(purpose, username));

        return entry == null || now.isAfter(entry.issuedAt.plus(RESEND_COOLDOWN));
    }

    public String issueTicket(String username) {
        Instant now = Instant.now();
        tickets.values().removeIf(t -> now.isAfter(t.expiresAt()));

        String ticketValue = java.util.UUID.randomUUID().toString();
        tickets.put(username, new Ticket(ticketValue, now.plus(TICKET_TTL)));

        return ticketValue;
    }

    public boolean validateOtp(Purpose purpose, String username, String otpCode) {
        Instant now = Instant.now();
        String mapKey = key(purpose, username);
        Entry entry = codes.get(mapKey);

        if (entry == null || now.isAfter(entry.expiresAt())) {
            codes.remove(mapKey);
            return false;
        }

        if (entry.attempts() >= MAX_ATTEMPTS) {
            codes.remove(mapKey);
            return false;
        }

        if (!entry.otp().equals(otpCode)) {
            Entry updatedEntry = new Entry(
                    entry.otp(),
                    entry.issuedAt(),
                    entry.expiresAt(),
                    entry.attempts() + 1
            );
            codes.put(mapKey, updatedEntry);
            return false;
        }

        codes.remove(mapKey);
        return true;
    }

    public boolean validateTicket(String username, String ticketValue) {
        Instant now = Instant.now();
        Ticket ticket = tickets.get(username);

        if (ticket == null || now.isAfter(ticket.expiresAt())) {
            tickets.remove(username);
            return false;
        }

        boolean isValid = ticket.username().equals(ticketValue);
        if (isValid) {
            tickets.remove(username);
        }
        return isValid;
    }

    public void spendTicket(String ticket) {
        if (ticket != null) tickets.remove(ticket);
    }
}