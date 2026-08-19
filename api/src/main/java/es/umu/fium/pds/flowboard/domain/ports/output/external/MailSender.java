package es.umu.fium.pds.flowboard.domain.ports.output.external;

import es.umu.fium.pds.flowboard.domain.model.auth.AccessCode;

public interface MailSender {
    void sendAccessCode(AccessCode code);
    void sendBoardInvitation(String toEmail, String inviterName, String boardName, String boardCode);
}
