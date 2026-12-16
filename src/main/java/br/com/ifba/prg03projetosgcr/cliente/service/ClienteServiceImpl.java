package br.com.ifba.prg03projetosgcr.cliente.service;

import br.com.ifba.prg03projetosgcr.cliente.entity.Cliente;
import br.com.ifba.prg03projetosgcr.cliente.repository.ClienteRepository;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.RecursoNaoEncontradoException;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.RegraNegocioException;
import br.com.ifba.prg03projetosgcr.util.ValidatorUtil;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementação dos serviços de negócio para a entidade Cliente.
 *
 * @author João Luis
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class ClienteServiceImpl implements ClienteService {

    private final ClienteRepository clienteRepository;
    private final ValidatorUtil validatorUtil;

    private void validarCliente(Cliente cliente) {
        log.info("Iniciando validação do cliente");

        validatorUtil.validateStringNotNullOrEmpty(cliente.getNome(), "nome do cliente");
        validatorUtil.validateStringNotNullOrEmpty(cliente.getTelefone(), "telefone do cliente");
        validatorUtil.validateNumericString(cliente.getTelefone(), "telefone", 11);

        if (cliente.getEndereco() != null) {
            log.debug("Cliente possui endereço, validando campos");
            validatorUtil.validateEndereco(
                    cliente.getEndereco().getBairro(),
                    cliente.getEndereco().getRua(),
                    cliente.getEndereco().getNumero()
            );
        }
        log.info("Validação do cliente concluída com sucesso");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Cliente save(Cliente cliente) {
        log.info("Salvando novo cliente: {}", cliente.getNome());
        validarCliente(cliente);

        if (cliente.getId() == null) {
            cliente.setAtivo(true);
            cliente.setSaldoDevedor(BigDecimal.ZERO);
        }

        Cliente salvo = clienteRepository.save(cliente);
        log.info("Cliente salvo com sucesso. ID: {}", salvo.getId());
        return salvo;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Cliente> findAll(Pageable pageable) {
        log.debug("Buscando clientes ativos paginados: página {}, tamanho {}",
                pageable.getPageNumber(), pageable.getPageSize());
        Page<Cliente> clientes = clienteRepository.findByAtivoTrue(pageable);
        log.debug("Encontrados {} clientes na página atual (total: {})",
                clientes.getNumberOfElements(), clientes.getTotalElements());
        return clientes;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Cliente update(Cliente cliente) {
        if (cliente.getId() == null) {
            log.warn("Tentativa de atualizar cliente sem ID informado.");
            throw new RegraNegocioException("O ID do cliente é obrigatório para atualização.");
        }
        log.info("Atualizando cliente ID: {}", cliente.getId());
        findById(cliente.getId());
        validarCliente(cliente);

        Cliente atualizado = clienteRepository.save(cliente);
        log.info("Cliente atualizado com sucesso. ID: {}", atualizado.getId());
        return atualizado;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        log.info("Solicitação de desativação para o cliente ID: {}", id);
        Cliente cliente = findById(id);
        cliente.setAtivo(false);
        clienteRepository.save(cliente);
        log.info("Cliente desativado com sucesso. ID: {}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Cliente> findByNome(String nome) {
        log.debug("Buscando clientes por nome: {}", nome);
        if (nome == null || nome.isEmpty()) {
            log.debug("Nome vazio ou padrão, retornando todos os clientes");
            return clienteRepository.findByAtivoTrue();
        }
        return clienteRepository.findByNomeContainingIgnoreCaseAndAtivoTrue(nome);
    }

    @Override
    @Transactional(readOnly = true)
    public Cliente findById(Long id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Cliente não encontrado com o ID informado (" + id + ")."
                ));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void atualizarSaldo(Long id, BigDecimal novoValor) {
        log.info("Solicitação para atualizar saldo do cliente ID: {} para o valor: {}", id, novoValor);

        Cliente cliente = findById(id);

        if (novoValor == null || novoValor.compareTo(BigDecimal.ZERO) < 0) {
            throw new RegraNegocioException("Erro: O saldo devedor não pode ser um valor negativo.");
        }

        cliente.setSaldoDevedor(novoValor);
        clienteRepository.save(cliente);

        log.info("Saldo do cliente ID: {} atualizado com sucesso.", id);
    }

    @Override
    @Transactional(readOnly = true)
    public Long contarClientesAtivosIdentificados() {
        log.debug("Contando o total de clientes ativos (excluindo balcão/não identificado)");
        String clienteNaoIdentificado = "Não Identificado";

        Long total = clienteRepository.countByAtivoTrueAndNomeNot(clienteNaoIdentificado);
        return total != null ? total : 0L;
    }
}
