package br.com.agrosense.api.application.dto.request;

import jakarta.validation.constraints.NotBlank;

public record ProjectRequestDTO(@NotBlank String title, String description) {
}
