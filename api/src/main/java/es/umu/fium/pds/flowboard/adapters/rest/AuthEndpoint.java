package es.umu.fium.pds.flowboard.adapters.rest;

import es.umu.fium.pds.flowboard.adapters.rest.dto.request.auth.ValidateRequest;
import es.umu.fium.pds.flowboard.adapters.rest.mappers.auth.TokenRestMapper;
import es.umu.fium.pds.flowboard.adapters.rest.dto.response.auth.TokenResponseDTO;
import es.umu.fium.pds.flowboard.adapters.rest.dto.request.auth.LoginRequest;
import es.umu.fium.pds.flowboard.adapters.rest.dto.request.auth.RegisterRequest;
import es.umu.fium.pds.flowboard.domain.ports.input.auth.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Validated
@Tag(name = "Authentication", description = "Endpoints for user authentication")
public class AuthEndpoint {
    private final AuthService service;
    private final TokenRestMapper tokenRestMapper;

    public AuthEndpoint(AuthService authService, TokenRestMapper tokenRestMapper){
        this.service = authService;
        this.tokenRestMapper = tokenRestMapper;
    }

    @Operation(summary = "Registrar usuario", description = "Registra un nuevo usuario")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Usuario registrado",
                    content = @Content(schema = @Schema(implementation = String.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "No se ha podido registrar el usuario",
                    content = @Content(schema = @Schema(implementation = String.class))
            )
    })
    @PostMapping("/register")
    public ResponseEntity<String> register(
            @RequestBody final RegisterRequest request
    ){
        try {
            boolean success = service.register(request.userName(), request.email(), request.password());
            if(success){
                return ResponseEntity.status(HttpStatus.CREATED).body("\"Usuario registrado correctamente\"");
            }
            else{
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body("\"No se ha podido registrar el usuario\"");
            }
        }
        catch (Exception e){
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(e.getMessage());
        }
    }

    @Operation(summary = "Validar usuario", description = "Valida el código de registro de un usuario")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Usuario validado y tokens generados",
                    content = @Content(schema = @Schema(implementation = TokenResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Código de validación inválido o expirado",
                    content = @Content(schema = @Schema(implementation = TokenResponseDTO.class))
            )
    })
    @PostMapping("/validate")
    public ResponseEntity<TokenResponseDTO> validate(
            @RequestBody final ValidateRequest request
            ){
        try{
            final TokenResponseDTO tokenResponse = tokenRestMapper.toDto(service.validate(request.code(), request.email()));
            return ResponseEntity.ok(tokenResponse);
        } catch (Exception e){
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new TokenResponseDTO(null, null, e.getMessage()));
        }
    }

    @Operation(summary = "Login de usuario", description = "Autentica un usuario y devuelve los tokens")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Login correcto",
                    content = @Content(schema = @Schema(implementation = TokenResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Credenciales inválidas",
                    content = @Content(schema = @Schema(implementation = TokenResponseDTO.class))
            )
    })
    @PostMapping("/login")
    public ResponseEntity<TokenResponseDTO> login(
            @RequestBody final LoginRequest request
    ){
        try {
            TokenResponseDTO tokenResponse = tokenRestMapper.toDto(service.login(request.email(), request.password()));
            return ResponseEntity.ok(tokenResponse);
        } catch (Exception e){
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new TokenResponseDTO(null, null, e.getMessage()));
        }
    }

    @Operation(summary = "Refrescar token", description = "Genera nuevos tokens a partir de un refresh token")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Token refrescado correctamente",
                    content = @Content(schema = @Schema(implementation = TokenResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Refresh token inválido o expirado",
                    content = @Content(schema = @Schema(implementation = TokenResponseDTO.class))
            )
    })
    @PostMapping("/refresh")
    public ResponseEntity<TokenResponseDTO> refreshToken(
            @RequestHeader(HttpHeaders.AUTHORIZATION) final String authHeader
    ){
        try {
            TokenResponseDTO tokenResponse = tokenRestMapper.toDto(service.refreshToken(authHeader));
            return ResponseEntity.ok(tokenResponse);
        } catch (Exception e){
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new TokenResponseDTO(null, null, e.getMessage()));
        }
    }

}