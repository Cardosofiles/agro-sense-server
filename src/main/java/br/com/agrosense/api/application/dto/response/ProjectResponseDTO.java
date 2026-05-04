package br.com.agrosense.api.application.dto.response;

import java.util.UUID;

public record ProjectResponseDTO(Long id, String title, String description, UUID ownerId) {
}
