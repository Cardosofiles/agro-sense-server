package br.com.agrosense.api.web.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import br.com.agrosense.api.application.dto.request.HardwareDataRequestDTO;
import br.com.agrosense.api.application.dto.request.ManifestRequestDTO;
import br.com.agrosense.api.application.dto.response.ConfigDTO;
import br.com.agrosense.api.application.dto.response.HardwareDataResponseDTO;
import br.com.agrosense.api.application.dto.response.HardwareRegisterResponseDTO;
import br.com.agrosense.api.application.service.HardwareService;
import br.com.agrosense.api.domain.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/hw")
@RequiredArgsConstructor
@Tag(name = "Hardware", description = "ESP32 device endpoints — requires X-Agro-Token header")
public class HardwareController {

    private final HardwareService hardwareService;

    @PostMapping("/register")
    @Operation(summary = "Register or update device manifest")
    @ApiResponse(responseCode = "200", description = "Device registered, returns current config")
    public ResponseEntity<HardwareRegisterResponseDTO> register(
            @Valid @RequestBody ManifestRequestDTO request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(hardwareService.registerDevice(request, currentUser));
    }

    @PostMapping("/data")
    @Operation(summary = "Submit sensor readings")
    @ApiResponse(responseCode = "201", description = "Data saved, returns newConfig flag")
    public ResponseEntity<HardwareDataResponseDTO> data(
            @Valid @RequestBody HardwareDataRequestDTO request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(hardwareService.saveData(request, currentUser));
    }

    @GetMapping("/config")
    @Operation(summary = "Fetch current device config")
    @ApiResponse(responseCode = "200", description = "Returns device config")
    public ResponseEntity<ConfigDTO> config(@RequestParam("hw_id") String hwId,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(hardwareService.getConfig(hwId, currentUser));
    }
}
