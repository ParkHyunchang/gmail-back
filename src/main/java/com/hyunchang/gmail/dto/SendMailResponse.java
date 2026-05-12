package com.hyunchang.gmail.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@AllArgsConstructor
public class SendMailResponse {
    private Long id;
    private String to;
    private String subject;
    private String status;
    private OffsetDateTime sentAt;
}
