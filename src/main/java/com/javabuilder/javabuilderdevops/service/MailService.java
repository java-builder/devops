package com.javabuilder.javabuilderdevops.service;

public interface MailService {

    void sendEmailWelcome(String to, String displayName);

    void sendEmailTemplate(String to, String subject, String displayName, String templateName);
}
