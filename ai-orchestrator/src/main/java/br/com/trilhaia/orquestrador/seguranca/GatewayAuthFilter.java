package br.com.trilhaia.orquestrador.seguranca;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Zero trust entre serviços (RNF03 — Luiz): toda chamada a /api/** precisa
 *  1) do token interno que só o api-gateway conhece (impede contornar o gateway);
 *  2) dos cabeçalhos de identidade que o gateway extrai do JWT validado.
 */
@Component
public class GatewayAuthFilter extends OncePerRequestFilter {

    public static final String ATRIBUTO_USUARIO = "trilhaia.usuario";

    private final byte[] tokenInterno;

    public GatewayAuthFilter(@Value("${trilhaia.seguranca.token-interno}") String tokenInterno) {
        this.tokenInterno = tokenInterno.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String token = request.getHeader("X-Internal-Token");
        if (token == null || !MessageDigest.isEqual(tokenInterno, token.getBytes(StandardCharsets.UTF_8))) {
            negar(response, "Chamada recusada: o acesso ao ai-orchestrator deve passar pelo api-gateway.");
            return;
        }
        String usuarioId = request.getHeader("X-User-Id");
        if (usuarioId == null || usuarioId.isBlank()) {
            negar(response, "Identidade do usuário ausente.");
            return;
        }
        Set<String> papeis = Arrays.stream(valor(request, "X-User-Roles").split(","))
                .map(String::trim)
                .filter(p -> !p.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
        String colaborador = valor(request, "X-Colaborador-Id");
        Long colaboradorId = colaborador.isBlank() ? null : Long.valueOf(colaborador);

        request.setAttribute(ATRIBUTO_USUARIO,
                new UsuarioAutenticado(usuarioId, valor(request, "X-User-Name"), papeis, colaboradorId));
        chain.doFilter(request, response);
    }

    private static String valor(HttpServletRequest request, String cabecalho) {
        String v = request.getHeader(cabecalho);
        return v == null ? "" : v;
    }

    private static void negar(HttpServletResponse response, String mensagem) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"status\":401,\"mensagem\":\"" + mensagem + "\"}");
    }
}
