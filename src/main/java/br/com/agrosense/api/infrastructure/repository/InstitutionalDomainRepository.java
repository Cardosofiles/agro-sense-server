package br.com.agrosense.api.infrastructure.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import br.com.agrosense.api.domain.entity.InstitutionalDomain;

public interface InstitutionalDomainRepository extends JpaRepository<InstitutionalDomain, Long> {
    Optional<InstitutionalDomain> findByDomain(String domain);
}
