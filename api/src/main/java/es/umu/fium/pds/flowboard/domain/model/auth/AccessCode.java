package es.umu.fium.pds.flowboard.domain.model.auth;

import java.time.LocalDateTime;

public class AccessCode {
    private final String email;
    private final String code;
    private final LocalDateTime expiryDate;

    public AccessCode(String email, String code, LocalDateTime expiryDate){
        this.email = email;
        this.code = code;
        this.expiryDate = expiryDate;
    }

    public String getEmail() {
        return email;
    }

    public boolean isValid() { return LocalDateTime.now().isBefore(expiryDate);}

    public String getCode() {
        return code;
    }

    public LocalDateTime getExpiryDate() {
        return expiryDate;
    }

}