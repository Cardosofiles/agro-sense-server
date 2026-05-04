package br.com.agrosense.api.application.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import br.com.agrosense.api.application.dto.response.DeviceResponseDTO;
import br.com.agrosense.api.domain.entity.Device;

@Mapper
public interface DeviceMapper {

    @Mapping(source = "owner.id", target = "ownerId")
    @Mapping(source = "project.id", target = "projectId")
    @Mapping(target = "lastSeen",
            expression = "java(device.getLastSeen() != null ? device.getLastSeen().toString() : null)")
    DeviceResponseDTO toDTO(Device device);
}
