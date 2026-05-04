package br.com.agrosense.api.infrastructure.exception;

import java.util.List;

public record ErrorResponseDTO(int status, String message, List<String> errors) {
}
