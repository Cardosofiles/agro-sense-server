package br.com.agrosense.api.application.dto.response;

import java.util.UUID;

public record DeviceResponseDTO(Long id, String macAddress, String nickname, String lastSeen,
                Long projectId, UUID ownerId) {
}
