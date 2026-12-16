package br.com.ifba.prg03projetosgcr.funcionario.service;

import br.com.ifba.prg03projetosgcr.funcionario.entity.Funcionario;
import br.com.ifba.prg03projetosgcr.funcionario.entity.enums.PerfilAcesso;
import br.com.ifba.prg03projetosgcr.funcionario.repository.FuncionarioRepository;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.AutenticacaoException;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.RecursoNaoEncontradoException;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.RegraNegocioException;
import br.com.ifba.prg03projetosgcr.util.ValidatorUtil;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementação dos serviços de autenticação e gestão administrativa de funcionários.
 *
 * @author João Luis
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class FuncionarioServiceImpl implements FuncionarioService {

    private static final int LIMITE_BYTES_BCRYPT = 72;
    private static final Pattern BCRYPT_HASH_PATTERN = Pattern.compile("^\\$2[aby]\\$\\d{2}\\$.{53}$");

    private final FuncionarioRepository funcionarioRepository;
    private final ValidatorUtil validatorUtil;
    private final EntityManager entityManager;
    private final PasswordEncoder passwordEncoder;

    /**
     * Seeder inicial do MVP e migração automática idempotente de senhas legadas em texto plano para BCrypt.
     * Executa após o contexto e os proxies transacionais AOP estarem prontos.
     */
    @EventListener(ApplicationReadyEvent.class)
    @Transactional(rollbackFor = Exception.class)
    public void initDefaultAdmin() {
        if (funcionarioRepository.count() == 0) {
            log.info("Banco de dados vazio. Inicializando funcionário Admin padrão.");

            Funcionario admin = new Funcionario();
            admin.setNome("Administrador Sistema");
            admin.setUsername("admin");
            admin.setSenha(passwordEncoder.encode("1234"));
            admin.setPerfil(PerfilAcesso.ADMIN);
            admin.setAtivo(true);

            funcionarioRepository.save(admin);
            log.info("Funcionário Admin padrão criado com sucesso (username: admin).");
            return;
        }

        List<Funcionario> funcionarios = funcionarioRepository.findAll();
        int migrados = 0;
        for (Funcionario funcionario : funcionarios) {
            if (funcionario.getSenha() != null && !ehHashBcrypt(funcionario.getSenha())) {
                funcionario.setSenha(passwordEncoder.encode(funcionario.getSenha()));
                funcionarioRepository.save(funcionario);
                migrados++;
            }
        }
        if (migrados > 0) {
            log.info("Migração BCrypt concluída: {} funcionário(s) atualizado(s).", migrados);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Funcionario autenticar(String username, String senha) {
        log.debug("Iniciando processo de autenticação para o username: {}", username);

        validatorUtil.validateStringNotNullOrEmpty(username, "username do funcionário");
        validatorUtil.validateStringNotNullOrEmpty(senha, "senha do funcionário");

        Funcionario funcionario = funcionarioRepository.findByUsername(username)
                .orElseThrow(() -> {
                    log.warn("Tentativa de login falhou: Funcionário não encontrado. Username: {}", username);
                    return new AutenticacaoException("Credenciais inválidas. Verifique o usuário e a senha.");
                });

        if (!funcionario.isAtivo()) {
            log.warn("Tentativa de login de funcionário inativo. Username: {}", username);
            throw new AutenticacaoException("Usuário inativo. Entre em contato com a administração.");
        }

        if (excedeLimiteBcrypt(senha) || !passwordEncoder.matches(senha, funcionario.getSenha())) {
            log.warn("Tentativa de login falhou: Senha incorreta. Username: {}", username);
            throw new AutenticacaoException("Credenciais inválidas. Verifique o usuário e a senha.");
        }

        log.info("Autenticação realizada com sucesso para o username: {}", username);
        return funcionario;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void save(Funcionario funcionario) {
        log.info("Salvando novo funcionário: {}", funcionario.getUsername());

        validarFuncionario(funcionario);

        if (funcionario.getId() == null
                && funcionarioRepository.findByUsername(funcionario.getUsername()).isPresent()) {
            log.warn("Tentativa de cadastro com username já existente: {}", funcionario.getUsername());
            throw new RegraNegocioException("Já existe um funcionário cadastrado com este username.");
        }

        validarLimiteBytesBcrypt(funcionario.getSenha());
        funcionario.setSenha(passwordEncoder.encode(funcionario.getSenha()));

        funcionarioRepository.save(funcionario);
        log.info("Funcionário {} salvo com sucesso!", funcionario.getUsername());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Funcionario> findAll() {
        log.debug("Listando todos os funcionários cadastrados.");
        return funcionarioRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Funcionario> findAllAtivos() {
        log.debug("Listando todos os funcionários ativos.");
        return funcionarioRepository.findByAtivoTrue();
    }

    @Override
    @Transactional(readOnly = true)
    public Funcionario findById(Long id) {
        log.debug("Buscando funcionário pelo ID: {}", id);
        return funcionarioRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Funcionário não encontrado para o ID: {}", id);
                    return new RecursoNaoEncontradoException("Funcionário não encontrado para o ID: " + id);
                });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Funcionario update(Funcionario funcionario, String usernameAutenticado) {
        if (funcionario.getId() == null) {
            log.warn("Tentativa de atualizar funcionário sem ID informado.");
            throw new RegraNegocioException("O ID do funcionário é obrigatório para atualização.");
        }

        log.info("Atualizando funcionário ID: {}", funcionario.getId());
        if (entityManager.contains(funcionario)) {
            entityManager.detach(funcionario);
        }
        Funcionario existente = findById(funcionario.getId());
        validarFuncionario(funcionario);

        boolean ehProprioUsuario = existente.getUsername().equals(usernameAutenticado);
        if (ehProprioUsuario) {
            if (!funcionario.isAtivo()) {
                log.warn("Bloqueada tentativa de auto-inativação via update pelo usuário: {}", usernameAutenticado);
                throw new RegraNegocioException("Não é permitido inativar o próprio usuário autenticado.");
            }
            if (funcionario.getPerfil() != existente.getPerfil()) {
                log.warn("Bloqueada tentativa de auto-rebaixamento de perfil pelo usuário: {}", usernameAutenticado);
                throw new RegraNegocioException("Não é permitido alterar o próprio perfil de acesso.");
            }
        }

        boolean eraAdminAtivo = existente.getPerfil() == PerfilAcesso.ADMIN && existente.isAtivo();
        boolean deixaDeSerAdminAtivo = funcionario.getPerfil() != PerfilAcesso.ADMIN || !funcionario.isAtivo();
        if (eraAdminAtivo && deixaDeSerAdminAtivo) {
            validarExistenciaOutroAdminAtivo();
        }

        funcionarioRepository.findByUsername(funcionario.getUsername())
                .filter(outro -> !outro.getId().equals(funcionario.getId()))
                .ifPresent(outro -> {
                    log.warn("Tentativa de atualização para username já utilizado por outro funcionário: {}", funcionario.getUsername());
                    throw new RegraNegocioException("Já existe um funcionário cadastrado com este username.");
                });

        if (!funcionario.getSenha().equals(existente.getSenha())) {
            validarLimiteBytesBcrypt(funcionario.getSenha());
            funcionario.setSenha(passwordEncoder.encode(funcionario.getSenha()));
        }

        Funcionario atualizado = funcionarioRepository.save(funcionario);
        log.info("Funcionário ID {} atualizado com sucesso.", atualizado.getId());
        return atualizado;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id, String usernameAutenticado) {
        log.info("Solicitação de inativação lógica para o funcionário ID: {}", id);
        Funcionario funcionario = findById(id);

        if (funcionario.getUsername().equals(usernameAutenticado)) {
            log.warn("Bloqueada tentativa de auto-inativação via delete pelo usuário: {}", usernameAutenticado);
            throw new RegraNegocioException("Não é permitido inativar o próprio usuário autenticado.");
        }

        if (funcionario.getPerfil() == PerfilAcesso.ADMIN && funcionario.isAtivo()) {
            validarExistenciaOutroAdminAtivo();
        }

        funcionario.setAtivo(false);
        funcionarioRepository.save(funcionario);
        log.info("Funcionário ID {} inativado com sucesso.", id);
    }

    private void validarExistenciaOutroAdminAtivo() {
        if (funcionarioRepository.countByPerfilAndAtivoTrue(PerfilAcesso.ADMIN) <= 1) {
            log.warn("Operação bloqueada: tentativa de remover ou rebaixar o último administrador ativo.");
            throw new RegraNegocioException("Deve existir ao menos um administrador ativo no sistema.");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void alterarSenha(String usernameAutenticado, String senhaAtual, String novaSenha) {
        log.info("Alterando senha para o funcionário autenticado: {}", usernameAutenticado);

        validatorUtil.validateStringNotNullOrEmpty(usernameAutenticado, "username do funcionário");
        validatorUtil.validateStringNotNullOrEmpty(senhaAtual, "senha atual");
        validatorUtil.validateStringNotNullOrEmpty(novaSenha, "nova senha");

        Funcionario funcionario = funcionarioRepository.findByUsername(usernameAutenticado)
                .orElseThrow(() -> new AutenticacaoException("Credenciais inválidas. Verifique o usuário e a senha."));

        if (!funcionario.isAtivo()) {
            log.warn("Tentativa de alteração de senha por usuário inativo: {}", usernameAutenticado);
            throw new AutenticacaoException("Usuário inativo. Entre em contato com a administração.");
        }

        if (excedeLimiteBcrypt(senhaAtual) || !passwordEncoder.matches(senhaAtual, funcionario.getSenha())) {
            log.warn("Alteração de senha rejeitada: senha atual incorreta para {}", usernameAutenticado);
            throw new RegraNegocioException("Senha atual incorreta.");
        }

        validarLimiteBytesBcrypt(novaSenha);

        if (passwordEncoder.matches(novaSenha, funcionario.getSenha())) {
            throw new RegraNegocioException("A nova senha deve ser diferente da senha atual.");
        }

        funcionario.setSenha(passwordEncoder.encode(novaSenha));
        funcionarioRepository.save(funcionario);
        log.info("Senha alterada com sucesso para o usuário: {}", usernameAutenticado);
    }

    private void validarFuncionario(Funcionario funcionario) {
        log.debug("Validando dados do funcionário: {}", funcionario.getUsername());

        validatorUtil.validateStringNotNullOrEmpty(funcionario.getNome(), "nome do funcionário");
        validatorUtil.validateStringNotNullOrEmpty(funcionario.getUsername(), "username do funcionário");
        validatorUtil.validateStringNotNullOrEmpty(funcionario.getSenha(), "senha do funcionário");

        if (funcionario.getPerfil() == null) {
            log.warn("Tentativa de salvar funcionário sem perfil de acesso definido.");
            throw new RegraNegocioException("O perfil de acesso do funcionário é obrigatório.");
        }
    }

    private boolean ehHashBcrypt(String senha) {
        return senha != null && BCRYPT_HASH_PATTERN.matcher(senha).matches();
    }

    private boolean excedeLimiteBcrypt(String senha) {
        return senha != null && senha.getBytes(StandardCharsets.UTF_8).length > LIMITE_BYTES_BCRYPT;
    }

    private void validarLimiteBytesBcrypt(String senha) {
        if (excedeLimiteBcrypt(senha)) {
            throw new RegraNegocioException("A senha excede o limite máximo de 72 bytes.");
        }
    }
}
