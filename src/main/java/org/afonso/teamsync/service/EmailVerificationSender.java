package org.afonso.teamsync.service;

public interface EmailVerificationSender {
    void sendVerificationEmail(String recipient, String managerName, String token);
}
