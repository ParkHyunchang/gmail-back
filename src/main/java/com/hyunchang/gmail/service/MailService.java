package com.hyunchang.gmail.service;

import com.hyunchang.gmail.dto.SendMailRequest;
import com.hyunchang.gmail.dto.SendMailResponse;
import com.hyunchang.gmail.entity.MailLog;
import com.hyunchang.gmail.repository.MailLogRepository;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;

import static org.springframework.http.HttpStatus.BAD_GATEWAY;

@Slf4j
@Service
@RequiredArgsConstructor
public class MailService {

    private final JavaMailSender mailSender;
    private final MailLogRepository mailLogRepository;

    @Value("${app.mail.from}")
    private String from;

    @Value("${app.mail.from-name:Gmail Test}")
    private String fromName;

    public SendMailResponse send(SendMailRequest req) {
        MailLog logEntry = MailLog.builder()
                .toAddress(req.getTo())
                .subject(req.getSubject())
                .body(req.getBody())
                .html(req.isHtml())
                .status("PENDING")
                .createdAt(OffsetDateTime.now())
                .build();
        logEntry = mailLogRepository.save(logEntry);

        try {
            MimeMessage mime = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mime, false, "UTF-8");
            helper.setFrom(from, fromName);
            helper.setTo(req.getTo());
            helper.setSubject(req.getSubject());
            helper.setText(req.getBody(), req.isHtml());

            mailSender.send(mime);

            logEntry.setStatus("SENT");
            mailLogRepository.save(logEntry);
            log.info("[MAIL] sent to={} subject={} id={}", req.getTo(), req.getSubject(), logEntry.getId());
        } catch (MailException | jakarta.mail.MessagingException | java.io.UnsupportedEncodingException ex) {
            logEntry.setStatus("FAILED");
            logEntry.setErrorMessage(truncate(ex.getMessage(), 1000));
            mailLogRepository.save(logEntry);
            log.error("[MAIL] failed to={} subject={} id={}", req.getTo(), req.getSubject(), logEntry.getId(), ex);
            throw new ResponseStatusException(BAD_GATEWAY, "메일 발송에 실패했습니다: " + ex.getMessage());
        }

        return new SendMailResponse(
                logEntry.getId(),
                logEntry.getToAddress(),
                logEntry.getSubject(),
                logEntry.getStatus(),
                logEntry.getCreatedAt()
        );
    }

    private String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
