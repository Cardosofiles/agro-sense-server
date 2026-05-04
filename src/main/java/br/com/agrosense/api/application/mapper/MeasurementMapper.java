package br.com.agrosense.api.application.mapper;

import org.mapstruct.Mapper;
import br.com.agrosense.api.application.dto.response.MeasurementResponseDTO;
import br.com.agrosense.api.domain.entity.Measurement;

@Mapper
public interface MeasurementMapper {
    MeasurementResponseDTO toDTO(Measurement measurement);
}
