package br.com.ifba.prg03projetosgcr.infrastructure.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.ifba.prg03projetosgcr.funcionario.entity.Funcionario;
import br.com.ifba.prg03projetosgcr.funcionario.entity.enums.PerfilAcesso;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class JwtServiceTest {

    private static final String SEGREDO_VALIDO_BASE64 = Base64.getEncoder()
            .encodeToString("chave-secreta-de-teste-com-mais-de-32-bytes!".getBytes(StandardCharsets.UTF_8));

    @Test
    void deveGerarEValidarTokenComClaimsDoFuncionario() {
        JwtService jwtService = new JwtService(SEGREDO_VALIDO_BASE64, 3600000L);
        Funcionario funcionario = criarFuncionario(1L, "admin", PerfilAcesso.ADMIN, true);

        String token = jwtService.gerarToken(funcionario);

        assertNotNull(token);
        assertTrue(jwtService.tokenValido(token));
        assertEquals("admin", jwtService.extrairUsername(token));
        assertEquals("admin", jwtService.extrairUsernameSeValido(token).orElseThrow());
        assertEquals(3600000L, jwtService.getExpirationMs());
    }

    @Test
    void deveRejeitarTokenAdulterado() {
        JwtService jwtService = new JwtService(SEGREDO_VALIDO_BASE64, 3600000L);
        Funcionario funcionario = criarFuncionario(1L, "admin", PerfilAcesso.ADMIN, true);
        String token = jwtService.gerarToken(funcionario);

        String tokenAdulterado = token.substring(0, token.length() - 2) + "xx";

        assertFalse(jwtService.tokenValido(tokenAdulterado));
        assertTrue(jwtService.extrairUsernameSeValido(tokenAdulterado).isEmpty());
    }

    @Test
    void deveRejeitarTokenExpirado() throws InterruptedException {
        JwtService jwtService = new JwtService(SEGREDO_VALIDO_BASE64, 1L);
        Funcionario funcionario = criarFuncionario(2L, "caixa", PerfilAcesso.CAIXA, true);
        String token = jwtService.gerarToken(funcionario);

        Thread.sleep(20L);

        assertFalse(jwtService.tokenValido(token));
    }

    @Test
    void deveFalharNoStartupQuandoSegredoForCurtoDemaisOuBase64MenorQue256Bits() {
        String segredoCurto = Base64.getEncoder()
                .encodeToString("curta".getBytes(StandardCharsets.UTF_8));
        String segredoBase64De192Bits = Base64.getEncoder()
                .encodeToString(new byte[24]);

        assertThrows(IllegalStateException.class, () -> new JwtService(segredoCurto, 3600000L));
        assertThrows(IllegalStateException.class, () -> new JwtService(segredoBase64De192Bits, 3600000L));
    }

    private Funcionario criarFuncionario(Long id, String username, PerfilAcesso perfil, boolean ativo) {
        Funcionario f = new Funcionario();
        ReflectionTestUtils.setField(f, "id", id);
        f.setNome("Usuário Teste");
        f.setUsername(username);
        f.setSenha("$2a$10$hashficticio");
        f.setPerfil(perfil);
        f.setAtivo(ativo);
        return f;
    }
}
