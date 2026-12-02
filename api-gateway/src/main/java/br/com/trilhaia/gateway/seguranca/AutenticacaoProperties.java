package br.com.trilhaia.gateway.seguranca;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "trilhaia.autenticacao")
public record AutenticacaoProperties(String segredoJwt, long expiracaoMinutos, List<UsuarioDemo> usuarios) {

    public record UsuarioDemo(String usuario, String senha, String nome, List<String> papeis, Long colaboradorId) {
    }
}
