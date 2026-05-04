package br.com.agrosense.api.application.service.impl;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.com.agrosense.api.application.dto.request.HardwareDataRequestDTO;
import br.com.agrosense.api.application.dto.request.ManifestRequestDTO;
import br.com.agrosense.api.application.dto.response.ConfigDTO;
import br.com.agrosense.api.application.dto.response.HardwareDataResponseDTO;
import br.com.agrosense.api.application.dto.response.HardwareRegisterResponseDTO;
import br.com.agrosense.api.application.service.HardwareService;
import br.com.agrosense.api.domain.entity.Device;
import br.com.agrosense.api.domain.entity.Measurement;
import br.com.agrosense.api.domain.entity.User;
import br.com.agrosense.api.infrastructure.repository.DeviceRepository;
import br.com.agrosense.api.infrastructure.repository.MeasurementRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;

@Service
@RequiredArgsConstructor
public class HardwareServiceImpl implements HardwareService {

    private final DeviceRepository deviceRepository;
    private final MeasurementRepository measurementRepository;

    @Override
    @Transactional
    public HardwareRegisterResponseDTO registerDevice(ManifestRequestDTO request,
            User currentUser) {
        if (currentUser == null) {
            throw new AccessDeniedException("Valid JWT required to register a device");
        }
        Device device = deviceRepository.findByMacAddress(request.hardwareId()).orElseGet(() -> {
            Map<String, Object> defaultConfig = new HashMap<>();
            defaultConfig.put("update_interval_sec", 3600);
            defaultConfig.put("actuators", new HashMap<String, Object>());
            return Device.builder().macAddress(request.hardwareId()).owner(currentUser)
                    .config(defaultConfig).build();
        });

        Map<String, Object> manifestMap = new HashMap<>();
        manifestMap.put("hardware_id", request.hardwareId());
        manifestMap.put("model", request.model());
        manifestMap.put("components", request.components());
        device.setManifest(manifestMap);
        device.setOwner(currentUser);

        Device saved = deviceRepository.save(device);
        return new HardwareRegisterResponseDTO("registered", buildConfigDTO(saved.getConfig()));
    }

    @Override
    @Transactional
    public HardwareDataResponseDTO saveData(HardwareDataRequestDTO request, User currentUser) {
        Device device = deviceRepository.findByMacAddress(request.hardwareId()).orElseThrow(
                () -> new EntityNotFoundException("Device not found: " + request.hardwareId()));

        LocalDateTime now = LocalDateTime.now();

        boolean newConfig = device.getConfigUpdatedAt() != null && (device.getLastDataAt() == null
                || device.getConfigUpdatedAt().isAfter(device.getLastDataAt()));

        device.setLastSeen(now);
        device.setLastDataAt(now);
        deviceRepository.save(device);

        Measurement measurement = Measurement.builder().device(device).timestamp(now)
                .data(request.readings()).build();
        measurementRepository.save(measurement);

        return new HardwareDataResponseDTO(newConfig);
    }

    @Override
    public ConfigDTO getConfig(String hwId, User currentUser) {
        Device device = deviceRepository.findByMacAddress(hwId)
                .orElseThrow(() -> new EntityNotFoundException("Device not found: " + hwId));
        return buildConfigDTO(device.getConfig());
    }

    @SuppressWarnings("unchecked")
    private ConfigDTO buildConfigDTO(Map<String, Object> config) {
        if (config == null) {
            return new ConfigDTO(3600, new HashMap<>());
        }
        Integer interval =
                config.get("update_interval_sec") instanceof Number n ? n.intValue() : 3600;
        Object actuatorsRaw = config.get("actuators");
        Map<String, String> actuators = new HashMap<>();
        if (actuatorsRaw instanceof Map<?, ?> rawMap) {
            rawMap.forEach((k, v) -> actuators.put(String.valueOf(k), String.valueOf(v)));
        }
        return new ConfigDTO(interval, actuators);
    }
}
