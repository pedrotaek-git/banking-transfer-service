package com.renner.banking.app.api.dto;

import jakarta.validation.constraints.NotBlank;

public record AuthRequest(
    @NotBlank(message = "error.validation.username.required") String username,
    @NotBlank(message = "error.validation.password.required") String password
) {
}
