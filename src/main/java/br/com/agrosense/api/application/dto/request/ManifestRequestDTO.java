package br.com.agrosense.api.application.dto.request;

import java.util.List;
import java.util.Map;
import jakarta.validation.constraints.NotBlank;

public record ManifestRequestDTO(@NotBlank String hardwareId, String model,
                List<Map<String, Object>> components) {
}
