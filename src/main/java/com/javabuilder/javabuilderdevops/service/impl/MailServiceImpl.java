package com.javabuilder.javabuilderdevops.service.impl;

import com.javabuilder.javabuilderdevops.service.MailService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.io.UnsupportedEncodingException;
import java.util.Date;

@Service
@RequiredArgsConstructor
@Slf4j
public class MailServiceImpl implements MailService {

    @Value("${spring.mail.username}")
    private String from;

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    @Async
    @Override
    public void sendEmailWelcome(String to, String displayName) {
        SimpleMailMessage mailMessage = new SimpleMailMessage();
        mailMessage.setSubject("Chào mừng đến với LazaMart");
        mailMessage.setTo(to);
        mailMessage.setText("Chào mừng " + displayName + " đến với LazaMart!");
        mailMessage.setSentDate(new Date());

        try {
            mailSender.send(mailMessage);
            log.info("Email sent successfully");
        } catch (MailException exception) {
            log.error("Error sending email", exception);
        }
    }

    @Async
    @Override
    public void sendEmailTemplate(String to, String subject, String displayName, String templateName) {
        MimeMessage mimeMessage = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true);
            helper.setFrom(from, "LazaMart");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setSentDate(new Date());

            Context context = new Context();
            context.setVariable("displayName", displayName);

            String htmlContent = this.templateEngine.process(templateName, context);

            helper.setText(htmlContent, true);
            mailSender.send(mimeMessage);
        } catch (MessagingException | UnsupportedEncodingException e) {
            log.error("Error sending email", e);
        }
    }
}
