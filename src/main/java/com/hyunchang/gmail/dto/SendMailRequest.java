package com.hyunchang.gmail.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SendMailRequest {

    @NotBlank
    @Email
    private String to;

    @NotBlank
    @Size(max = 200)
    private String subject;

    @NotBlank
    @Size(max = 20000)
    private String body;

    private boolean html;
}
