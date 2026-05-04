package br.com.agrosense.api.application.dto.request;

import jakarta.validation.constraints.NotBlank;

public record CommandRequestDTO(@NotBlank String actuatorId, @NotBlank String value) {
}
