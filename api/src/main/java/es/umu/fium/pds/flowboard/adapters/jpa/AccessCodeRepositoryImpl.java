package es.umu.fium.pds.flowboard.adapters.jpa;

import es.umu.fium.pds.flowboard.adapters.jpa.entity.user.AccessCodeEntity;
import es.umu.fium.pds.flowboard.adapters.jpa.mappers.user.AccessCodeEntityMapper;
import es.umu.fium.pds.flowboard.adapters.jpa.repository.AccessCodeJpaRepository;
import es.umu.fium.pds.flowboard.domain.model.auth.AccessCode;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.AccessCodeRepository;
import org.springframework.stereotype.Repository;

@Repository
public class AccessCodeRepositoryImpl implements AccessCodeRepository {

    private final AccessCodeJpaRepository accessCodeJpaRepository;
    private final AccessCodeEntityMapper accessCodeEntityMapper;

    public AccessCodeRepositoryImpl(AccessCodeJpaRepository accessCodeJpaRepository, AccessCodeEntityMapper accessCodeEntityMapper) {
        this.accessCodeJpaRepository = accessCodeJpaRepository;
        this.accessCodeEntityMapper = accessCodeEntityMapper;
    }

    @Override
    public AccessCode findLatestByEmail(String email) {
        return accessCodeJpaRepository.findFirstByEmailOrderByExpiryDateDesc(email)
                .map(accessCodeEntityMapper::toDomain)
                .orElse(null);
    }

    @Override
    public AccessCode save(AccessCode accessCode) {
        AccessCodeEntity entity = accessCodeEntityMapper.toEntity(accessCode);
        AccessCodeEntity savedEntity = accessCodeJpaRepository.save(entity);
        return accessCodeEntityMapper.toDomain(savedEntity);
    }

    @Override
    public void delete(AccessCode accessCode){
        AccessCodeEntity entity = accessCodeEntityMapper.toEntity(accessCode);
        accessCodeJpaRepository.delete(entity);
    }

}
