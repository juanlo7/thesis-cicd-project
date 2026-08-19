package es.umu.fium.pds.flowboard.domain.model.user;

import es.umu.fium.pds.flowboard.domain.exceptions.EmailNotValidException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Value;

import java.util.regex.Pattern;

public class Email {

    private static String EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$";
    private static final Pattern PATTERN = Pattern.compile(EMAIL_REGEX);

    private final String value;

    public Email(String value) {
        if (value == null || !PATTERN.matcher(value).matches()) {
            throw new EmailNotValidException("El formato del correo electrónico no es válido: " + value);
        }
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
