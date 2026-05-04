package br.com.agrosense.api.application.dto.request;

import java.util.Map;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record HardwareDataRequestDTO(@NotBlank String hardwareId,
                @NotNull Map<String, Object> readings) {
}
