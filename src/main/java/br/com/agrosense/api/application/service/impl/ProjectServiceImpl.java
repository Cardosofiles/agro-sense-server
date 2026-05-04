package br.com.agrosense.api.application.service.impl;

import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.com.agrosense.api.application.dto.request.ProjectRequestDTO;
import br.com.agrosense.api.application.dto.response.ProjectResponseDTO;
import br.com.agrosense.api.application.mapper.ProjectMapper;
import br.com.agrosense.api.application.service.ProjectService;
import br.com.agrosense.api.domain.entity.Project;
import br.com.agrosense.api.domain.entity.User;
import br.com.agrosense.api.infrastructure.repository.ProjectRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectMapper projectMapper;

    @Override
    public List<ProjectResponseDTO> listByOwner(User currentUser) {
        return projectRepository.findByOwner(currentUser).stream().map(projectMapper::toDTO)
                .toList();
    }

    @Override
    @Transactional
    public ProjectResponseDTO create(ProjectRequestDTO request, User currentUser) {
        Project project = Project.builder().title(request.title())
                .description(request.description()).owner(currentUser).build();
        return projectMapper.toDTO(projectRepository.save(project));
    }

    @Override
    @Transactional
    public ProjectResponseDTO update(Long id, ProjectRequestDTO request, User currentUser) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Project not found: " + id));
        checkOwnership(project.getOwner().getId(), currentUser.getId());
        project.setTitle(request.title());
        project.setDescription(request.description());
        return projectMapper.toDTO(projectRepository.save(project));
    }

    @Override
    @Transactional
    public void delete(Long id, User currentUser) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Project not found: " + id));
        checkOwnership(project.getOwner().getId(), currentUser.getId());
        projectRepository.delete(project);
    }

    private void checkOwnership(java.util.UUID ownerId, java.util.UUID currentUserId) {
        if (!ownerId.equals(currentUserId)) {
            throw new AccessDeniedException("You do not own this resource");
        }
    }
}
