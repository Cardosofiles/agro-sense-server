package br.com.agrosense.api.application.dto.response;

import java.util.UUID;

public record RegisterResponseDTO(UUID id, String name, String email, String apiToken) {
}
