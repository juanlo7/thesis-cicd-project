package es.umu.fium.pds.flowboard.domain.ports.output.persistence;

import es.umu.fium.pds.flowboard.domain.model.user.User;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import java.util.Optional;

public interface UserRepository {
    void save(User user);
    User findByEmail(String email);
    boolean existsByEmail(String email);
    Optional<User> findById(UserId userId);
}
