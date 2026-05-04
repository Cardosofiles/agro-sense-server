package br.com.agrosense.api.application.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import br.com.agrosense.api.application.dto.response.ProjectResponseDTO;
import br.com.agrosense.api.domain.entity.Project;

@Mapper
public interface ProjectMapper {

    @Mapping(source = "owner.id", target = "ownerId")
    ProjectResponseDTO toDTO(Project project);
}
