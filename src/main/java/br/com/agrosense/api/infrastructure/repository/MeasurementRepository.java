package br.com.agrosense.api.infrastructure.repository;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import br.com.agrosense.api.domain.entity.Device;
import br.com.agrosense.api.domain.entity.Measurement;

public interface MeasurementRepository extends JpaRepository<Measurement, Long> {
    List<Measurement> findByDeviceAndTimestampBetween(Device device, LocalDateTime start,
            LocalDateTime end);
}
