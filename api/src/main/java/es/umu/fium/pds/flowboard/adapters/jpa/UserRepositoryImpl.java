package es.umu.fium.pds.flowboard.adapters.jpa;

import es.umu.fium.pds.flowboard.adapters.jpa.entity.user.UserEntity;
import es.umu.fium.pds.flowboard.adapters.jpa.mappers.user.UserEntityMapper;
import es.umu.fium.pds.flowboard.adapters.jpa.repository.UserJpaRepository;
import es.umu.fium.pds.flowboard.domain.exceptions.UserNotFoundException;
import es.umu.fium.pds.flowboard.domain.model.user.User;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.UserRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Repository
public class UserRepositoryImpl implements UserRepository {
    private final UserJpaRepository userJpaRepository;
    private final UserEntityMapper userEntityMapper;

    public UserRepositoryImpl(UserJpaRepository userJpaRepository, UserEntityMapper userEntityMapper) {
        this.userJpaRepository = userJpaRepository;
        this.userEntityMapper = userEntityMapper;
    }

    @Override
    @Transactional
    public void save(User user) {
        userJpaRepository.save(userEntityMapper.toEntity(user));
    }

    @Override
    @Transactional(readOnly = true)
    public User findByEmail(String email) {
        UserEntity entity = userJpaRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("No existe ningun usuario con el correo " + email));
        return User.reconstitute(
                entity.getUserId(),
                entity.getName(),
                entity.getEmail(),
                entity.getPasswordHash(),
                entity.isValidated()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByEmail(String email) {
        return this.userJpaRepository.existsByEmail(email);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findById(UserId userId) {
        return userJpaRepository.findById(userId.value())
                .map(entity -> User.reconstitute(
                        entity.getUserId(),
                        entity.getName(),
                        entity.getEmail(),
                        entity.getPasswordHash(),
                        entity.isValidated()
                ));
    }
}
