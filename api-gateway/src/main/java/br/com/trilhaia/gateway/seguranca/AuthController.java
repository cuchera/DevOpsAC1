package br.com.trilhaia.gateway.seguranca;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;

/** Emissão de JWT para os usuários de demonstração (RNF03 — Luiz). */
@RestController
@RequestMapping("/auth")
public class AuthController {

    public record LoginRequest(String usuario, String senha) {
    }

    private final AutenticacaoProperties propriedades;
    private final JwtEncoder jwtEncoder;

    public AuthController(AutenticacaoProperties propriedades, JwtEncoder jwtEncoder) {
        this.propriedades = propriedades;
        this.jwtEncoder = jwtEncoder;
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody LoginRequest request) {
        if (request == null || request.usuario() == null || request.senha() == null) {
            return erro("Informe usuário e senha.");
        }
        AutenticacaoProperties.UsuarioDemo usuario = propriedades.usuarios().stream()
                .filter(u -> u.usuario().equals(request.usuario()))
                .filter(u -> MessageDigest.isEqual(u.senha().getBytes(StandardCharsets.UTF_8),
                        request.senha().getBytes(StandardCharsets.UTF_8)))
                .findFirst()
                .orElse(null);
        if (usuario == null) {
            return erro("Usuário ou senha inválidos.");
        }

        Instant agora = Instant.now();
        Instant expiraEm = agora.plus(propriedades.expiracaoMinutos(), ChronoUnit.MINUTES);
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer("trilhaia-api-gateway")
                .subject(usuario.usuario())
                .issuedAt(agora)
                .expiresAt(expiraEm)
                .claim("nome", usuario.nome())
                .claim("roles", usuario.papeis());
        if (usuario.colaboradorId() != null) {
            claims.claim("colaboradorId", usuario.colaboradorId());
        }
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims.build())).getTokenValue();

        Map<String, Object> perfil = new LinkedHashMap<>();
        perfil.put("usuario", usuario.usuario());
        perfil.put("nome", usuario.nome());
        perfil.put("papeis", usuario.papeis());
        perfil.put("colaboradorId", usuario.colaboradorId());

        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("accessToken", token);
        corpo.put("tokenType", "Bearer");
        corpo.put("expiresAt", expiraEm.toString());
        corpo.put("usuario", perfil);
        return ResponseEntity.ok(corpo);
    }

    @GetMapping("/me")
    public Map<String, Object> eu(@AuthenticationPrincipal Jwt jwt) {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("usuario", jwt.getSubject());
        corpo.put("nome", jwt.getClaimAsString("nome"));
        corpo.put("papeis", jwt.getClaimAsStringList("roles"));
        corpo.put("colaboradorId", jwt.getClaims().get("colaboradorId"));
        corpo.put("expiraEm", String.valueOf(jwt.getExpiresAt()));
        return corpo;
    }

    private static ResponseEntity<Map<String, Object>> erro(String mensagem) {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("status", 401);
        corpo.put("mensagem", mensagem);
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(corpo);
    }
}
