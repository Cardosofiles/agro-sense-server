package br.com.agrosense.api.application.service;

import java.util.List;
import br.com.agrosense.api.application.dto.request.ProjectRequestDTO;
import br.com.agrosense.api.application.dto.response.ProjectResponseDTO;
import br.com.agrosense.api.domain.entity.User;

public interface ProjectService {
    List<ProjectResponseDTO> listByOwner(User currentUser);

    ProjectResponseDTO create(ProjectRequestDTO request, User currentUser);

    ProjectResponseDTO update(Long id, ProjectRequestDTO request, User currentUser);

    void delete(Long id, User currentUser);
}
