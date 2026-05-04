package br.com.agrosense.api.application.dto.response;

import java.time.LocalDateTime;
import java.util.Map;

public record MeasurementResponseDTO(LocalDateTime timestamp, Map<String, Object> data) {
}
