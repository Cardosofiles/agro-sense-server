package br.com.agrosense.api.application.service.impl;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.com.agrosense.api.application.dto.request.CommandRequestDTO;
import br.com.agrosense.api.application.dto.request.DevicePatchDTO;
import br.com.agrosense.api.application.dto.response.DeviceResponseDTO;
import br.com.agrosense.api.application.dto.response.MeasurementResponseDTO;
import br.com.agrosense.api.application.mapper.DeviceMapper;
import br.com.agrosense.api.application.mapper.MeasurementMapper;
import br.com.agrosense.api.application.service.DeviceService;
import br.com.agrosense.api.domain.entity.Device;
import br.com.agrosense.api.domain.entity.User;
import br.com.agrosense.api.infrastructure.repository.DeviceRepository;
import br.com.agrosense.api.infrastructure.repository.MeasurementRepository;
import br.com.agrosense.api.infrastructure.repository.ProjectRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DeviceServiceImpl implements DeviceService {

    private final DeviceRepository deviceRepository;
    private final ProjectRepository projectRepository;
    private final MeasurementRepository measurementRepository;
    private final DeviceMapper deviceMapper;
    private final MeasurementMapper measurementMapper;

    @Override
    public List<DeviceResponseDTO> listByOwner(User currentUser) {
        return deviceRepository.findByOwner(currentUser).stream().map(deviceMapper::toDTO).toList();
    }

    @Override
    @Transactional
    public DeviceResponseDTO patch(Long id, DevicePatchDTO request, User currentUser) {
        Device device = findAndCheckOwnership(id, currentUser);
        if (request.nickname() != null) {
            device.setNickname(request.nickname());
        }
        if (request.projectId() != null) {
            device.setProject(projectRepository.findById(request.projectId())
                    .orElseThrow(() -> new EntityNotFoundException(
                            "Project not found: " + request.projectId())));
        } else {
            device.setProject(null);
        }
        return deviceMapper.toDTO(deviceRepository.save(device));
    }

    @Override
    public Map<String, Object> getManifest(Long id, User currentUser) {
        Device device = findAndCheckOwnership(id, currentUser);
        return device.getManifest();
    }

    @Override
    public List<MeasurementResponseDTO> getReadings(Long id, LocalDateTime start, LocalDateTime end,
            User currentUser) {
        Device device = findAndCheckOwnership(id, currentUser);
        return measurementRepository.findByDeviceAndTimestampBetween(device, start, end).stream()
                .map(measurementMapper::toDTO).toList();
    }

    @Override
    @Transactional
    @SuppressWarnings("unchecked")
    public void sendCommand(Long id, CommandRequestDTO request, User currentUser) {
        Device device = findAndCheckOwnership(id, currentUser);
        Map<String, Object> config = device.getConfig();
        if (config == null) {
            config = new HashMap<>();
        }
        Object actuatorsRaw = config.get("actuators");
        Map<String, Object> actuators;
        if (actuatorsRaw instanceof Map<?, ?> rawMap) {
            actuators = new HashMap<>();
            rawMap.forEach((k, v) -> actuators.put(String.valueOf(k), v));
        } else {
            actuators = new HashMap<>();
        }
        actuators.put(request.actuatorId(), request.value());
        config.put("actuators", actuators);
        device.setConfig(config);
        device.setConfigUpdatedAt(LocalDateTime.now());
        deviceRepository.save(device);
    }

    private Device findAndCheckOwnership(Long id, User currentUser) {
        Device device = deviceRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Device not found: " + id));
        if (!device.getOwner().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("You do not own this resource");
        }
        return device;
    }
}
