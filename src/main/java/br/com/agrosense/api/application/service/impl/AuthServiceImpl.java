package br.com.agrosense.api.application.service.impl;

import java.util.UUID;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import br.com.agrosense.api.application.dto.request.LoginRequestDTO;
import br.com.agrosense.api.application.dto.request.RegisterRequestDTO;
import br.com.agrosense.api.application.dto.response.LoginResponseDTO;
import br.com.agrosense.api.application.dto.response.RegisterResponseDTO;
import br.com.agrosense.api.application.service.AuthService;
import br.com.agrosense.api.domain.entity.User;
import br.com.agrosense.api.infrastructure.repository.InstitutionalDomainRepository;
import br.com.agrosense.api.infrastructure.repository.UserRepository;
import br.com.agrosense.api.infrastructure.security.JwtService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

        private final UserRepository userRepository;
        private final InstitutionalDomainRepository institutionalDomainRepository;
        private final PasswordEncoder passwordEncoder;
        private final JwtService jwtService;
        private final AuthenticationManager authenticationManager;

        @Override
        public RegisterResponseDTO register(RegisterRequestDTO request) {
                if (userRepository.existsByEmail(request.email())) {
                        throw new IllegalArgumentException("Usuário já existe com este e-mail");
                }

                String domain = request.email().substring(request.email().indexOf('@') + 1);
                institutionalDomainRepository.findByDomain(domain)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "Domínio de e-mail não permitido: " + domain));

                User user = User.builder().name(request.name()).email(request.email())
                                .passwordHash(passwordEncoder.encode(request.password()))
                                .apiToken(UUID.randomUUID().toString()).build();

                User saved = userRepository.save(user);
                return new RegisterResponseDTO(saved.getId(), saved.getName(), saved.getEmail(),
                                saved.getApiToken());
        }

        @Override
        public LoginResponseDTO login(LoginRequestDTO request) {
                authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(
                                request.email(), request.password()));
                User user = userRepository.findByEmail(request.email()).orElseThrow();
                String accessToken = jwtService.generateAccessToken(user);
                String refreshToken = jwtService.generateRefreshToken(user);
                return new LoginResponseDTO(accessToken, refreshToken, 900L);
        }
}
