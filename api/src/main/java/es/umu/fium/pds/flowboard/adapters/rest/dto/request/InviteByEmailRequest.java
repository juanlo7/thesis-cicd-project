package es.umu.fium.pds.flowboard.adapters.rest.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record InviteByEmailRequest(
        @Schema(description = "Correo del usuario a invitar", example = "usuario@um.es")
        String email
) {}