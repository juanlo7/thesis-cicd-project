package es.umu.fium.pds.flowboard.client.model.Entities;

import com.fasterxml.jackson.annotation.JsonProperty;

public record AuthObject (
        @JsonProperty("access_token")
        String accessToken,
        @JsonProperty("refresh_token")
        String refreshToken,
        @JsonProperty("error message")
        String errorMessage
){}
