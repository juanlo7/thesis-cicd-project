package es.umu.fium.pds.flowboard.adapters.external.mail;

import es.umu.fium.pds.flowboard.domain.model.auth.AccessCode;
import es.umu.fium.pds.flowboard.domain.ports.output.external.MailSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class MailSenderImpl implements MailSender {

    private final JavaMailSender mailSender;

    private final int codeExpiration;

    public MailSenderImpl(JavaMailSender mailSender,
                          @Value("${app.security.email.code-expiration}") int codeExpiration){
        this.mailSender = mailSender;
        this.codeExpiration = codeExpiration;
    }

    @Override
    public void sendAccessCode(AccessCode code){
        SimpleMailMessage email = new SimpleMailMessage();

        email.setTo(code.getEmail());
        email.setSubject("Código de acceso para MisTareas-PDS");
        email.setText("Tu código de acceso temporal es: " + code.getCode() + "\nEste código caducará en " + codeExpiration + " minutos.");
        mailSender.send(email);
    }

    @Override
    public void sendBoardInvitation(String toEmail, String inviterName, String boardName, String boardCode) {
        SimpleMailMessage email = new SimpleMailMessage();
        email.setTo(toEmail);
        email.setSubject("Invitación al tablero: " + boardName);
        email.setText("El usuario " + inviterName + " te ha invitado al tablero '" + boardName + "'.\n" +
                "Introduce el código '" + boardCode + "' en 'Unirse a tablero' dentro de la aplicación para unirte.");
        mailSender.send(email);
    }
}
