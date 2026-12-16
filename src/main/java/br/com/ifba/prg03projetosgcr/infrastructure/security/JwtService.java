package br.com.ifba.prg03projetosgcr.infrastructure.security;

import br.com.ifba.prg03projetosgcr.funcionario.entity.Funcionario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Optional;
import javax.crypto.SecretKey;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Serviço responsável pela emissão, validação e leitura de tokens JWT assinados via HMAC-SHA256.
 * Segredo e expiração são injetados exclusivamente por variáveis de ambiente (SEC-01).
 *
 * @author João Luis
 */
@Slf4j
@Service
public class JwtService {

    private static final int TAMANHO_MINIMO_CHAVE_BYTES = 32;

    private final SecretKey chaveAssinatura;
    private final long expirationMs;

    public JwtService(
            @Value("${security.jwt.secret}") String segredo,
            @Value("${security.jwt.expiration-ms:28800000}") long expirationMs) {
        if (segredo == null || segredo.isBlank()) {
            throw new IllegalStateException("JWT_SECRET não configurado no ambiente.");
        }
        byte[] keyBytes = decodificarChave(segredo.trim());
        if (keyBytes.length < TAMANHO_MINIMO_CHAVE_BYTES) {
            throw new IllegalStateException("JWT_SECRET deve possuir ao menos 256 bits (32 bytes).");
        }
        if (expirationMs <= 0) {
            throw new IllegalStateException("JWT_EXPIRATION_MS deve ser maior que zero.");
        }
        this.chaveAssinatura = Keys.hmacShaKeyFor(keyBytes);
        this.expirationMs = expirationMs;
    }

    public String gerarToken(Funcionario funcionario) {
        Date agora = new Date();
        Date expiracao = new Date(agora.getTime() + expirationMs);
        return Jwts.builder()
                .subject(funcionario.getUsername())
                .claim("id", funcionario.getId())
                .claim("perfil", funcionario.getPerfil().name())
                .issuedAt(agora)
                .expiration(expiracao)
                .signWith(chaveAssinatura, Jwts.SIG.HS256)
                .compact();
    }

    public String extrairUsername(String token) {
        return extrairClaims(token).getSubject();
    }

    public Optional<String> extrairUsernameSeValido(String token) {
        try {
            Claims claims = extrairClaims(token);
            String subject = claims.getSubject();
            if (subject == null || subject.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(subject);
        } catch (JwtException | IllegalArgumentException ex) {
            log.debug("Token JWT inválido ou expirado.");
            return Optional.empty();
        }
    }

    public boolean tokenValido(String token) {
        return extrairUsernameSeValido(token).isPresent();
    }

    public long getExpirationMs() {
        return expirationMs;
    }

    private Claims extrairClaims(String token) {
        return Jwts.parser()
                .verifyWith(chaveAssinatura)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private byte[] decodificarChave(String segredo) {
        try {
            return Decoders.BASE64.decode(segredo);
        } catch (IllegalArgumentException ignored) {
            // Fallback para segredo textual UTF-8 quando não estiver em Base64
            return segredo.getBytes(StandardCharsets.UTF_8);
        }
    }
}
