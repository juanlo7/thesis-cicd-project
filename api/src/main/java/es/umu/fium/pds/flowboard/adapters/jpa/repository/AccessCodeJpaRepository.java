package es.umu.fium.pds.flowboard.adapters.jpa.repository;

import es.umu.fium.pds.flowboard.adapters.jpa.entity.user.AccessCodeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AccessCodeJpaRepository extends JpaRepository<AccessCodeEntity, Long> {
    Optional<AccessCodeEntity> findFirstByEmailOrderByExpiryDateDesc(String email);
}
