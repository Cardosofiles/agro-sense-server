package br.com.agrosense.api.application.dto.response;

public record LoginResponseDTO(String accessToken, String refreshToken, Long expiresIn) {
}
