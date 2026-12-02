/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package br.com.ifba.prg03projetosgcr.funcionario.service;

import br.com.ifba.prg03projetosgcr.funcionario.entity.Funcionario;
import br.com.ifba.prg03projetosgcr.funcionario.entity.enums.PerfilAcesso;
import br.com.ifba.prg03projetosgcr.funcionario.repository.FuncionarioRepository;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.AutenticacaoException;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.RecursoNaoEncontradoException;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.RegraNegocioException;
import br.com.ifba.prg03projetosgcr.util.ValidatorUtil;
import jakarta.annotation.PostConstruct;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
/**
 *
 * @author joaol
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class FuncionarioServiceImpl implements FuncionarioService{
    
    private final FuncionarioRepository funcionarioRepository;
    private final ValidatorUtil validatorUtil;
    private final EntityManager entityManager;
    
    /**
     * SEEDER - Inicialização do MVP
     * Executa automaticamente ao subir a aplicação. Cria um administrador padrão
     * se o banco estiver vazio, economizando a criação de uma tela de cadastro agora.
     */
    @PostConstruct
    @Transactional
    public void initDefaultAdmin() {
        if (funcionarioRepository.count() == 0) {
            log.info("Banco de dados vazio. Inicializando funcionário Admin padrão.");
            
            Funcionario admin = new Funcionario();
            admin.setNome("Administrador Sistema");
            admin.setUsername("admin");
            admin.setSenha("1234"); // MVP: Em produção futura, vou usar BCrypt ou outra coisa
            admin.setPerfil(PerfilAcesso.ADMIN);
            admin.setAtivo(true);
            
            funcionarioRepository.save(admin);
            log.info("Funcionário Admin padrão criado com sucesso (username: admin, senha: 1234).");
        }
    }
    
    @Override
    @Transactional(readOnly = true) // Consulta simples
    public Funcionario autenticar(String username, String senha) {
        log.debug("Iniciando processo de autenticação para o username: {}", username);

        // Fail-fast para dados vazios na tentativa de login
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

        if (!funcionario.getSenha().equals(senha)) {
            log.warn("Tentativa de login falhou: Senha incorreta. Username: {}", username);
            // Mensagem genérica por segurança (não indicar exatamente o que errou)
            throw new AutenticacaoException("Credenciais inválidas. Verifique o usuário e a senha.");
        }

        log.info("Autenticação realizada com sucesso para o username: {}", username);
        return funcionario;
    }

    @Override
    @Transactional
    public void save(Funcionario funcionario) {
        log.info("Salvando novo funcionário: {}", funcionario.getUsername());
        
        validarFuncionario(funcionario);

        if (funcionario.getId() == null
                && funcionarioRepository.findByUsername(funcionario.getUsername()).isPresent()) {
            log.warn("Tentativa de cadastro com username já existente: {}", funcionario.getUsername());
            throw new RegraNegocioException("Já existe um funcionário cadastrado com este username.");
        }
        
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
    @Transactional
    public Funcionario update(Funcionario funcionario) {
        if (funcionario.getId() == null) {
            log.warn("Tentativa de atualizar funcionário sem ID informado.");
            throw new RegraNegocioException("O ID do funcionário é obrigatório para atualização.");
        }

        log.info("Atualizando funcionário ID: {}", funcionario.getId());
        // Desanexa a instância caso tenha sido alterada no controller via Open-In-View,
        // evitando auto-flush prematuro antes da validação de unicidade de username.
        if (entityManager.contains(funcionario)) {
            entityManager.detach(funcionario);
        }
        findById(funcionario.getId());
        validarFuncionario(funcionario);

        funcionarioRepository.findByUsername(funcionario.getUsername())
                .filter(outro -> !outro.getId().equals(funcionario.getId()))
                .ifPresent(outro -> {
                    log.warn("Tentativa de atualização para username já utilizado por outro funcionário: {}", funcionario.getUsername());
                    throw new RegraNegocioException("Já existe um funcionário cadastrado com este username.");
                });

        Funcionario atualizado = funcionarioRepository.save(funcionario);
        log.info("Funcionário ID {} atualizado com sucesso.", atualizado.getId());
        return atualizado;
    }

    @Override
    @Transactional
    public void delete(Long id) {
        log.info("Solicitação de inativação lógica para o funcionário ID: {}", id);
        Funcionario funcionario = findById(id);
        funcionario.setAtivo(false);
        funcionarioRepository.save(funcionario);
        log.info("Funcionário ID {} inativado com sucesso.", id);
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
    
}
