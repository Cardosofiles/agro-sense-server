package br.com.agrosense.api.infrastructure.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import br.com.agrosense.api.domain.entity.Project;
import br.com.agrosense.api.domain.entity.User;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    List<Project> findByOwner(User owner);
}
