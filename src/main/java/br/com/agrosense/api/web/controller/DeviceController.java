package br.com.agrosense.api.web.controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import br.com.agrosense.api.application.dto.request.CommandRequestDTO;
import br.com.agrosense.api.application.dto.request.DevicePatchDTO;
import br.com.agrosense.api.application.dto.response.DeviceResponseDTO;
import br.com.agrosense.api.application.dto.response.MeasurementResponseDTO;
import br.com.agrosense.api.application.service.DeviceService;
import br.com.agrosense.api.domain.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/devices")
@RequiredArgsConstructor
@Tag(name = "Devices", description = "Device management — requires JWT")
public class DeviceController {

    private final DeviceService deviceService;

    @GetMapping
    @Operation(summary = "List all devices for the authenticated user")
    @ApiResponse(responseCode = "200", description = "Device list returned")
    public ResponseEntity<List<DeviceResponseDTO>> list(@AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(deviceService.listByOwner(currentUser));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Update device nickname or project assignment")
    @ApiResponse(responseCode = "200", description = "Device updated")
    @ApiResponse(responseCode = "403", description = "Not the owner")
    @ApiResponse(responseCode = "404", description = "Device not found")
    public ResponseEntity<DeviceResponseDTO> patch(@PathVariable Long id,
            @RequestBody DevicePatchDTO request, @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(deviceService.patch(id, request, currentUser));
    }

    @GetMapping("/{id}/manifest")
    @Operation(summary = "Get device manifest (components list)")
    @ApiResponse(responseCode = "200", description = "Manifest returned")
    @ApiResponse(responseCode = "403", description = "Not the owner")
    @ApiResponse(responseCode = "404", description = "Device not found")
    public ResponseEntity<Map<String, Object>> manifest(@PathVariable Long id,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(deviceService.getManifest(id, currentUser));
    }

    @GetMapping("/{id}/readings")
    @Operation(summary = "Get sensor readings within a date range")
    @ApiResponse(responseCode = "200", description = "Readings returned")
    @ApiResponse(responseCode = "403", description = "Not the owner")
    @ApiResponse(responseCode = "404", description = "Device not found")
    public ResponseEntity<List<MeasurementResponseDTO>> readings(@PathVariable Long id,
            @RequestParam("start_date") LocalDateTime startDate,
            @RequestParam("end_date") LocalDateTime endDate,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(deviceService.getReadings(id, startDate, endDate, currentUser));
    }

    @PostMapping("/{id}/command")
    @Operation(summary = "Send actuator command to device")
    @ApiResponse(responseCode = "200", description = "Command queued in device config")
    @ApiResponse(responseCode = "403", description = "Not the owner")
    @ApiResponse(responseCode = "404", description = "Device not found")
    public ResponseEntity<Void> command(@PathVariable Long id,
            @Valid @RequestBody CommandRequestDTO request,
            @AuthenticationPrincipal User currentUser) {
        deviceService.sendCommand(id, request, currentUser);
        return ResponseEntity.ok().build();
    }
}
