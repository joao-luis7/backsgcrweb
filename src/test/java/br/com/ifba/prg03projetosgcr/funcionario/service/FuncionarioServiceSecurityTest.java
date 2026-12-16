package br.com.ifba.prg03projetosgcr.funcionario.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.ifba.prg03projetosgcr.funcionario.entity.Funcionario;
import br.com.ifba.prg03projetosgcr.funcionario.entity.enums.PerfilAcesso;
import br.com.ifba.prg03projetosgcr.funcionario.repository.FuncionarioRepository;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.AutenticacaoException;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.RegraNegocioException;
import br.com.ifba.prg03projetosgcr.util.ValidatorUtil;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class FuncionarioServiceSecurityTest {

    @Mock
    private FuncionarioRepository funcionarioRepository;

    @Mock
    private EntityManager entityManager;

    private PasswordEncoder passwordEncoder;
    private FuncionarioServiceImpl funcionarioService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        funcionarioService = new FuncionarioServiceImpl(
                funcionarioRepository,
                new ValidatorUtil(),
                entityManager,
                passwordEncoder
        );
    }

    @Test
    void deveCodificarSenhaComBcryptAoSalvarNovoFuncionario() {
        Funcionario novo = criarFuncionario(null, "caixa1", "senha123", PerfilAcesso.CAIXA, true);
        when(funcionarioRepository.findByUsername("caixa1")).thenReturn(Optional.empty());

        funcionarioService.save(novo);

        ArgumentCaptor<Funcionario> captor = ArgumentCaptor.forClass(Funcionario.class);
        verify(funcionarioRepository).save(captor.capture());
        String senhaSalva = captor.getValue().getSenha();
        assertNotEquals("senha123", senhaSalva);
        assertTrue(senhaSalva.startsWith("$2"));
        assertTrue(passwordEncoder.matches("senha123", senhaSalva));
    }

    @Test
    void deveAutenticarComHashBcryptERejeitarCredenciaisInvalidasOuInativo() {
        Funcionario ativo = criarFuncionario(1L, "admin", passwordEncoder.encode("1234"), PerfilAcesso.ADMIN, true);
        when(funcionarioRepository.findByUsername("admin")).thenReturn(Optional.of(ativo));

        Funcionario autenticado = funcionarioService.autenticar("admin", "1234");
        assertEquals("admin", autenticado.getUsername());

        assertThrows(AutenticacaoException.class, () -> funcionarioService.autenticar("admin", "errada"));

        Funcionario inativo = criarFuncionario(2L, "inativo", passwordEncoder.encode("1234"), PerfilAcesso.CAIXA, false);
        when(funcionarioRepository.findByUsername("inativo")).thenReturn(Optional.of(inativo));
        assertThrows(AutenticacaoException.class, () -> funcionarioService.autenticar("inativo", "1234"));
    }

    @Test
    void deveMigrarSenhasLegadasEmTextoPlanoSemRehashearBcryptExistente() {
        String hashExistente = passwordEncoder.encode("jaHasheada");
        Funcionario legado = criarFuncionario(1L, "admin", "1234", PerfilAcesso.ADMIN, true);
        Funcionario jaMigrado = criarFuncionario(2L, "caixa", hashExistente, PerfilAcesso.CAIXA, true);

        when(funcionarioRepository.count()).thenReturn(2L);
        when(funcionarioRepository.findAll()).thenReturn(List.of(legado, jaMigrado));

        funcionarioService.initDefaultAdmin();

        assertTrue(legado.getSenha().startsWith("$2"));
        assertTrue(passwordEncoder.matches("1234", legado.getSenha()));
        assertEquals(hashExistente, jaMigrado.getSenha());
        verify(funcionarioRepository).save(legado);
    }

    @Test
    void devePreservarHashSemDoubleHashNoUpdateEHashearNovaSenha() {
        String hashAtual = passwordEncoder.encode("senhaAtual");
        Funcionario existenteComHashPreservado = criarFuncionario(1L, "admin", hashAtual, PerfilAcesso.ADMIN, true);
        when(funcionarioRepository.findById(1L)).thenReturn(Optional.of(existenteComHashPreservado));
        when(funcionarioRepository.findByUsername("admin")).thenReturn(Optional.of(existenteComHashPreservado));
        when(funcionarioRepository.save(any(Funcionario.class))).thenAnswer(inv -> inv.getArgument(0));

        Funcionario atualizadoSemTrocarSenha = funcionarioService.update(existenteComHashPreservado, "admin");
        assertEquals(hashAtual, atualizadoSemTrocarSenha.getSenha());

        Funcionario comNovaSenhaTextoPlano = criarFuncionario(1L, "admin", "novaSenha99", PerfilAcesso.ADMIN, true);
        Funcionario atualizadoComNovaSenha = funcionarioService.update(comNovaSenhaTextoPlano, "admin");
        assertNotEquals("novaSenha99", atualizadoComNovaSenha.getSenha());
        assertTrue(passwordEncoder.matches("novaSenha99", atualizadoComNovaSenha.getSenha()));
    }

    @Test
    void deveAlterarSenhaQuandoSenhaAtualConfereENovaSenhaEhValida() {
        Funcionario ativo = criarFuncionario(1L, "caixa", passwordEncoder.encode("senhaAtual1"), PerfilAcesso.CAIXA, true);
        when(funcionarioRepository.findByUsername("caixa")).thenReturn(Optional.of(ativo));

        funcionarioService.alterarSenha("caixa", "senhaAtual1", "novaSenha123");

        assertTrue(passwordEncoder.matches("novaSenha123", ativo.getSenha()));
        verify(funcionarioRepository).save(ativo);
    }

    @Test
    void deveRejeitarAlteracaoDeSenhaQuandoAtualIncorretaOuIgualOuUsuarioInativo() {
        Funcionario ativo = criarFuncionario(1L, "caixa", passwordEncoder.encode("senhaAtual1"), PerfilAcesso.CAIXA, true);
        when(funcionarioRepository.findByUsername("caixa")).thenReturn(Optional.of(ativo));

        assertThrows(RegraNegocioException.class,
                () -> funcionarioService.alterarSenha("caixa", "errada", "novaSenha123"));

        assertThrows(RegraNegocioException.class,
                () -> funcionarioService.alterarSenha("caixa", "senhaAtual1", "senhaAtual1"));

        Funcionario inativo = criarFuncionario(2L, "inativo", passwordEncoder.encode("senhaAtual1"), PerfilAcesso.CAIXA, false);
        when(funcionarioRepository.findByUsername("inativo")).thenReturn(Optional.of(inativo));
        assertThrows(AutenticacaoException.class,
                () -> funcionarioService.alterarSenha("inativo", "senhaAtual1", "novaSenha123"));
    }

    @Test
    void deveTratarLimite72BytesBcryptSemExporIllegalArgumentException() {
        String senha73Bytes = "a".repeat(73);
        Funcionario ativo = criarFuncionario(1L, "admin", passwordEncoder.encode("1234"), PerfilAcesso.ADMIN, true);
        when(funcionarioRepository.findByUsername("admin")).thenReturn(Optional.of(ativo));

        assertThrows(AutenticacaoException.class,
                () -> funcionarioService.autenticar("admin", senha73Bytes));

        assertThrows(RegraNegocioException.class,
                () -> funcionarioService.alterarSenha("admin", "1234", senha73Bytes));

        Funcionario novo = criarFuncionario(null, "novo73", senha73Bytes, PerfilAcesso.CAIXA, true);
        when(funcionarioRepository.findByUsername("novo73")).thenReturn(Optional.empty());
        assertThrows(RegraNegocioException.class, () -> funcionarioService.save(novo));
    }

    @Test
    void deveBloquearAutoInativacaoNoDeleteENoUpdate() {
        Funcionario admin = criarFuncionario(1L, "admin", passwordEncoder.encode("1234"), PerfilAcesso.ADMIN, true);
        when(funcionarioRepository.findById(1L)).thenReturn(Optional.of(admin));

        RegraNegocioException exDelete = assertThrows(RegraNegocioException.class,
                () -> funcionarioService.delete(1L, "admin"));
        assertEquals("Não é permitido inativar o próprio usuário autenticado.", exDelete.getMessage());

        Funcionario tentativaUpdateInativo = criarFuncionario(1L, "outro_user", admin.getSenha(), PerfilAcesso.ADMIN, false);
        RegraNegocioException exUpdate = assertThrows(RegraNegocioException.class,
                () -> funcionarioService.update(tentativaUpdateInativo, "admin"));
        assertEquals("Não é permitido inativar o próprio usuário autenticado.", exUpdate.getMessage());
    }

    @Test
    void deveBloquearAutoRebaixamentoDePerfilEPermitirEditarProprioNomeEUsername() {
        String hash = passwordEncoder.encode("1234");
        Funcionario existente = criarFuncionario(1L, "admin", hash, PerfilAcesso.ADMIN, true);
        when(funcionarioRepository.findById(1L)).thenReturn(Optional.of(existente));

        Funcionario tentativaRebaixar = criarFuncionario(1L, "admin_novo", hash, PerfilAcesso.CAIXA, true);
        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> funcionarioService.update(tentativaRebaixar, "admin"));
        assertEquals("Não é permitido alterar o próprio perfil de acesso.", ex.getMessage());

        Funcionario edicaoPermitida = criarFuncionario(1L, "admin_novo", hash, PerfilAcesso.ADMIN, true);
        edicaoPermitida.setNome("Admin Atualizado");
        when(funcionarioRepository.findByUsername("admin_novo")).thenReturn(Optional.empty());
        when(funcionarioRepository.save(any(Funcionario.class))).thenAnswer(inv -> inv.getArgument(0));

        Funcionario salvo = funcionarioService.update(edicaoPermitida, "admin");
        assertEquals("Admin Atualizado", salvo.getNome());
        assertEquals("admin_novo", salvo.getUsername());
    }

    @Test
    void deveBloquearInativacaoOuRebaixamentoDoUltimoAdminAtivoEPermitirQuandoHaOutro() {
        String hash = passwordEncoder.encode("1234");
        Funcionario adminAlvo = criarFuncionario(2L, "admin2", hash, PerfilAcesso.ADMIN, true);
        when(funcionarioRepository.findById(2L)).thenReturn(Optional.of(adminAlvo));
        when(funcionarioRepository.countByPerfilAndAtivoTrue(PerfilAcesso.ADMIN)).thenReturn(1L);

        RegraNegocioException exDelete = assertThrows(RegraNegocioException.class,
                () -> funcionarioService.delete(2L, "outro_solicitante"));
        assertEquals("Deve existir ao menos um administrador ativo no sistema.", exDelete.getMessage());

        Funcionario tentativaRebaixar = criarFuncionario(2L, "admin2", hash, PerfilAcesso.CAIXA, true);
        RegraNegocioException exUpdate = assertThrows(RegraNegocioException.class,
                () -> funcionarioService.update(tentativaRebaixar, "outro_solicitante"));
        assertEquals("Deve existir ao menos um administrador ativo no sistema.", exUpdate.getMessage());

        when(funcionarioRepository.countByPerfilAndAtivoTrue(PerfilAcesso.ADMIN)).thenReturn(2L);
        funcionarioService.delete(2L, "admin1");
        assertFalse(adminAlvo.isAtivo());
        verify(funcionarioRepository).save(adminAlvo);
    }

    private Funcionario criarFuncionario(Long id, String username, String senha, PerfilAcesso perfil, boolean ativo) {
        Funcionario f = new Funcionario();
        if (id != null) {
            ReflectionTestUtils.setField(f, "id", id);
        }
        f.setNome("Usuário Teste");
        f.setUsername(username);
        f.setSenha(senha);
        f.setPerfil(perfil);
        f.setAtivo(ativo);
        return f;
    }
}
