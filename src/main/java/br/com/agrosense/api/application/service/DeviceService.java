package br.com.agrosense.api.application.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import br.com.agrosense.api.application.dto.request.CommandRequestDTO;
import br.com.agrosense.api.application.dto.request.DevicePatchDTO;
import br.com.agrosense.api.application.dto.response.DeviceResponseDTO;
import br.com.agrosense.api.application.dto.response.MeasurementResponseDTO;
import br.com.agrosense.api.domain.entity.User;

public interface DeviceService {
    List<DeviceResponseDTO> listByOwner(User currentUser);

    DeviceResponseDTO patch(Long id, DevicePatchDTO request, User currentUser);

    Map<String, Object> getManifest(Long id, User currentUser);

    List<MeasurementResponseDTO> getReadings(Long id, LocalDateTime start, LocalDateTime end,
            User currentUser);

    void sendCommand(Long id, CommandRequestDTO request, User currentUser);
}
