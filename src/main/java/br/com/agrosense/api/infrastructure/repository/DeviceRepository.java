package br.com.agrosense.api.infrastructure.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import br.com.agrosense.api.domain.entity.Device;
import br.com.agrosense.api.domain.entity.User;

public interface DeviceRepository extends JpaRepository<Device, Long> {
    Optional<Device> findByMacAddress(String macAddress);

    List<Device> findByOwner(User owner);
}
