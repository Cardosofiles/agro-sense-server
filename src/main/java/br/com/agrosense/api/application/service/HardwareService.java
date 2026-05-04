package br.com.agrosense.api.application.service;

import br.com.agrosense.api.application.dto.request.HardwareDataRequestDTO;
import br.com.agrosense.api.application.dto.request.ManifestRequestDTO;
import br.com.agrosense.api.application.dto.response.ConfigDTO;
import br.com.agrosense.api.application.dto.response.HardwareDataResponseDTO;
import br.com.agrosense.api.application.dto.response.HardwareRegisterResponseDTO;
import br.com.agrosense.api.domain.entity.User;

public interface HardwareService {
    HardwareRegisterResponseDTO registerDevice(ManifestRequestDTO request, User currentUser);

    HardwareDataResponseDTO saveData(HardwareDataRequestDTO request, User currentUser);

    ConfigDTO getConfig(String hwId, User currentUser);
}
