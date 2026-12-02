package br.com.trilhaia.gateway.seguranca;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.security.Principal;
import java.util.List;

/**
 * RNF03 (Luiz) — propagação de identidade para os serviços internos.
 * 1. Remove cabeçalhos de identidade enviados pelo cliente (anti-spoofing);
 * 2. Injeta a identidade extraída do JWT já validado;
 * 3. Injeta o token interno que prova que a chamada passou pelo gateway.
 */
@Component
public class PropagacaoIdentidadeFilter implements GlobalFilter, Ordered {

    private static final List<String> CABECALHOS_PROTEGIDOS = List.of(
            "X-User-Id", "X-User-Name", "X-User-Roles", "X-Colaborador-Id", "X-Internal-Token");

    private final String tokenInterno;

    public PropagacaoIdentidadeFilter(@Value("${trilhaia.token-interno}") String tokenInterno) {
        this.tokenInterno = tokenInterno;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return exchange.getPrincipal()
                .map(principal -> comIdentidade(exchange, principal))
                .defaultIfEmpty(comIdentidade(exchange, null))
                .flatMap(chain::filter);
    }

    private ServerWebExchange comIdentidade(ServerWebExchange exchange, Principal principal) {
        ServerHttpRequest requisicao = exchange.getRequest().mutate().headers(h -> {
            CABECALHOS_PROTEGIDOS.forEach(h::remove);
            h.set("X-Internal-Token", tokenInterno);
            if (principal instanceof JwtAuthenticationToken autenticacao) {
                Jwt jwt = autenticacao.getToken();
                h.set("X-User-Id", jwt.getSubject());
                h.set("X-User-Name", ascii(jwt.getClaimAsString("nome")));
                List<String> papeis = jwt.getClaimAsStringList("roles");
                h.set("X-User-Roles", papeis == null ? "" : String.join(",", papeis));
                Object colaborador = jwt.getClaims().get("colaboradorId");
                if (colaborador != null) {
                    h.set("X-Colaborador-Id", String.valueOf(colaborador));
                }
            }
        }).build();
        return exchange.mutate().request(requisicao).build();
    }

    /** Cabeçalhos HTTP devem ser ASCII. */
    private static String ascii(String valor) {
        if (valor == null) {
            return "";
        }
        return java.text.Normalizer.normalize(valor, java.text.Normalizer.Form.NFD).replaceAll("[^\\x20-\\x7E]", "");
    }

    @Override
    public int getOrder() {
        return 0;
    }
}
