package es.umu.fium.pds.flowboard.adapters.jpa.mappers.user;

import es.umu.fium.pds.flowboard.adapters.jpa.entity.user.AccessCodeEntity;
import es.umu.fium.pds.flowboard.domain.model.auth.AccessCode;
import org.springframework.stereotype.Component;

@Component
public class AccessCodeEntityMapper {

    public AccessCodeEntity toEntity(AccessCode accessCode) {
        if (accessCode == null) return null;
        return new AccessCodeEntity(
                accessCode.getEmail(),
                accessCode.getCode(),
                accessCode.getExpiryDate()
        );
    }

    public AccessCode toDomain(AccessCodeEntity entity) {
        if (entity == null) return null;
        return new AccessCode(
                entity.getEmail(),
                entity.getCode(),
                entity.getExpiryDate()
        );
    }
}
