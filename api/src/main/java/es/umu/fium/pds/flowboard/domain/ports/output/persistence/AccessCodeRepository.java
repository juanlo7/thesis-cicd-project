package es.umu.fium.pds.flowboard.domain.ports.output.persistence;

import es.umu.fium.pds.flowboard.domain.model.auth.AccessCode;

public interface AccessCodeRepository {
    AccessCode findLatestByEmail(String email);
    AccessCode save(AccessCode accessCode);
    void delete(AccessCode accessCode);
}
