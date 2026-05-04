package br.com.agrosense.api.application.service;

import br.com.agrosense.api.application.dto.request.LoginRequestDTO;
import br.com.agrosense.api.application.dto.request.RegisterRequestDTO;
import br.com.agrosense.api.application.dto.response.LoginResponseDTO;
import br.com.agrosense.api.application.dto.response.RegisterResponseDTO;

public interface AuthService {
    RegisterResponseDTO register(RegisterRequestDTO request);

    LoginResponseDTO login(LoginRequestDTO request);
}
