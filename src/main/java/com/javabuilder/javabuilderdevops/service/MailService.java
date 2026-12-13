package com.javabuilder.javabuilderdevops.service;

public interface MailService {

    void sendEmailTemplate(String to, String subject, String displayName, String templateName);
}
