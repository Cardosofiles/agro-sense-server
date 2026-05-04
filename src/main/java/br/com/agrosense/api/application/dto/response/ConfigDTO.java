package br.com.agrosense.api.application.dto.response;

import java.util.Map;

public record ConfigDTO(Integer updateIntervalSec, Map<String, String> actuators) {
}
