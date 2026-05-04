package br.com.agrosense.api.application.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequestDTO(@NotBlank String name, @Email @NotBlank String email,
                @Size(min = 8) @NotBlank String password) {
}
