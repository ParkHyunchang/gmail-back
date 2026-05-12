package com.hyunchang.gmail.controller;

import com.hyunchang.gmail.dto.SendMailRequest;
import com.hyunchang.gmail.dto.SendMailResponse;
import com.hyunchang.gmail.entity.MailLog;
import com.hyunchang.gmail.repository.MailLogRepository;
import com.hyunchang.gmail.service.MailService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/mail")
@RequiredArgsConstructor
public class MailController {

    private final MailService mailService;
    private final MailLogRepository mailLogRepository;

    @PostMapping("/send")
    public SendMailResponse send(@Valid @RequestBody SendMailRequest req) {
        return mailService.send(req);
    }

    @GetMapping("/logs")
    public Page<MailLog> logs(@RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size)));
        return mailLogRepository.findAllByOrderByCreatedAtDesc(pageable);
    }
}
