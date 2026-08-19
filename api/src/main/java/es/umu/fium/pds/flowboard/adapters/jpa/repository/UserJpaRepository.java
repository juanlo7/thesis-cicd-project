package es.umu.fium.pds.flowboard.adapters.jpa.repository;

import es.umu.fium.pds.flowboard.adapters.jpa.entity.user.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserJpaRepository extends JpaRepository<UserEntity, String> {

    Optional<UserEntity> findByEmail(String email);
    boolean existsByEmail(String email);
}
