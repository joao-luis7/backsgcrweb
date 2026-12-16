package br.com.ifba.prg03projetosgcr.pagamento.service;

import br.com.ifba.prg03projetosgcr.cliente.entity.Cliente;
import br.com.ifba.prg03projetosgcr.cliente.service.ClienteService;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.RecursoNaoEncontradoException;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.RegraNegocioException;
import br.com.ifba.prg03projetosgcr.pagamento.entity.FormaPagamento;
import br.com.ifba.prg03projetosgcr.pagamento.entity.Pagamento;
import br.com.ifba.prg03projetosgcr.pagamento.repository.PagamentoRepository;
import br.com.ifba.prg03projetosgcr.util.ValidatorUtil;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementação das regras de negócio e controle transacional de recebimentos e amortização de dívidas.
 *
 * @author João Luis
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class PagamentoServiceImpl implements PagamentoService {

    private final PagamentoRepository pagamentoRepository;
    private final ClienteService clienteService;
    private final ValidatorUtil validatorUtil;
    private final EntityManager entityManager;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Pagamento registrarPagamento(Pagamento pagamento) {
        log.info("Iniciando registro de pagamento no valor de R$ {}", pagamento.getValorTotal());

        validatorUtil.validateNotNull(pagamento.getFormaPagamento(), "A forma de pagamento é obrigatória.");
        if (pagamento.getValorTotal() == null || pagamento.getValorTotal().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RegraNegocioException("Operação recusada: O valor do pagamento deve ser maior que zero.");
        }

        if (pagamento.getCliente() == null || pagamento.getCliente().getId() == null) {
            throw new RegraNegocioException("Operação recusada: O pagamento deve estar vinculado a um cliente válido.");
        }

        pagamento.setDataHora(LocalDateTime.now());

        Cliente clienteNoBanco = clienteService.findById(pagamento.getCliente().getId());
        pagamento.setCliente(clienteNoBanco);
        BigDecimal saldoAtual = clienteNoBanco.getSaldoDevedor() != null ? clienteNoBanco.getSaldoDevedor() : BigDecimal.ZERO;

        if (saldoAtual.compareTo(BigDecimal.ZERO) <= 0) {
            log.warn("Tentativa de pagamento para cliente sem dívida. ID Cliente: {}", clienteNoBanco.getId());
            throw new RegraNegocioException("Operação recusada: o cliente não possui dívida");
        }

        if (pagamento.getValorTotal().compareTo(saldoAtual) > 0 && pagamento.getFormaPagamento() != FormaPagamento.FIADO) {
            log.warn("Tentativa de pagamento maior que o saldo devedor. Valor: {}, Saldo: {}", pagamento.getValorTotal(), saldoAtual);
            throw new RegraNegocioException(String.format(
                    "Operação recusada: O valor do pagamento (R$ %.2f) não pode ser maior que o saldo devedor (R$ %.2f).",
                    pagamento.getValorTotal(), saldoAtual));
        }

        BigDecimal novoSaldo = saldoAtual;

        if (pagamento.getFormaPagamento() != FormaPagamento.FIADO) {
            novoSaldo = saldoAtual.subtract(pagamento.getValorTotal())
                    .max(BigDecimal.ZERO)
                    .setScale(2, RoundingMode.HALF_UP);
            clienteNoBanco.setSaldoDevedor(novoSaldo);
            clienteService.update(clienteNoBanco);
            log.debug("Saldo do cliente abatido. Novo saldo devedor: R$ {}", novoSaldo);
        } else {
            log.info("Pagamento registrado como FIADO. Saldo não foi alterado");
        }

        Pagamento pagamentoSalvo = pagamentoRepository.save(pagamento);
        log.info("Pagamento finalizado com sucesso! ID Recibo: {}. Saldo atual do Cliente: R$ {}",
                pagamentoSalvo.getId(), novoSaldo);
        return pagamentoSalvo;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Pagamento> findAll(Pageable pageable) {
        log.debug("Buscando pagamentos paginados: página {}, tamanho {}",
                pageable.getPageNumber(), pageable.getPageSize());
        return pagamentoRepository.findAll(pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Pagamento findById(Long id) {
        return pagamentoRepository.findByIdComCliente(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Recibo de pagamento não encontrado com o ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Pagamento> findByClienteId(Long idCliente) {
        log.debug("Buscando histórico de pagamentos do cliente ID: {}", idCliente);
        return pagamentoRepository.findByClienteId(idCliente);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        log.info("Iniciando exclusão do pagamento ID: {}", id);

        Pagamento pagamento = findById(id);
        Cliente cliente = clienteService.findById(pagamento.getCliente().getId());

        if (pagamento.getFormaPagamento() != FormaPagamento.FIADO) {
            BigDecimal saldoAtualCliente = cliente.getSaldoDevedor() != null ? cliente.getSaldoDevedor() : BigDecimal.ZERO;
            BigDecimal saldoRestaurado = saldoAtualCliente.add(pagamento.getValorTotal());
            cliente.setSaldoDevedor(saldoRestaurado);
            clienteService.update(cliente);
            log.info("Pagamento deletado. Saldo do cliente restaurado para R$ {}", saldoRestaurado);
        } else {
            log.info("Pagamento do tipo FIADO deletado. Saldo do cliente mantido intacto.");
        }

        pagamentoRepository.delete(pagamento);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Pagamento update(Pagamento pagamentoAtualizado) {
        if (pagamentoAtualizado.getId() == null) {
            throw new RegraNegocioException("O ID do pagamento é obrigatório para atualização.");
        }
        validatorUtil.validateNotNull(pagamentoAtualizado.getFormaPagamento(), "A forma de pagamento é obrigatória.");
        validatorUtil.validateValorMaiorQueZero(pagamentoAtualizado.getValorTotal(), "valor do pagamento");

        log.info("Atualizando pagamento ID: {}", pagamentoAtualizado.getId());

        if (entityManager.contains(pagamentoAtualizado)) {
            entityManager.detach(pagamentoAtualizado);
        }

        Pagamento pagamentoAntigo = findById(pagamentoAtualizado.getId());
        pagamentoAtualizado.setDataHora(pagamentoAntigo.getDataHora());

        if (pagamentoAntigo.getFormaPagamento() != FormaPagamento.FIADO) {
            Cliente clienteAntigo = clienteService.findById(pagamentoAntigo.getCliente().getId());
            BigDecimal saldoAntigo = clienteAntigo.getSaldoDevedor() != null ? clienteAntigo.getSaldoDevedor() : BigDecimal.ZERO;
            clienteAntigo.setSaldoDevedor(saldoAntigo.add(pagamentoAntigo.getValorTotal()));
            clienteService.update(clienteAntigo);
            log.debug("Valores originais restaurados no saldo do cliente (ID: {}) antes de aplicar atualização.", clienteAntigo.getId());
        }

        Long clienteId = pagamentoAtualizado.getCliente() != null && pagamentoAtualizado.getCliente().getId() != null
                ? pagamentoAtualizado.getCliente().getId()
                : pagamentoAntigo.getCliente().getId();
        Cliente clienteNovo = clienteService.findById(clienteId);
        pagamentoAtualizado.setCliente(clienteNovo);

        if (pagamentoAtualizado.getFormaPagamento() != FormaPagamento.FIADO) {
            BigDecimal saldoNovo = clienteNovo.getSaldoDevedor() != null ? clienteNovo.getSaldoDevedor() : BigDecimal.ZERO;
            if (pagamentoAtualizado.getValorTotal().compareTo(saldoNovo) > 0) {
                log.warn("Atualização recusada. O valor excede o saldo devedor do cliente.");
                throw new RegraNegocioException("O valor editado excede o saldo devedor");
            }

            clienteNovo.setSaldoDevedor(saldoNovo.subtract(pagamentoAtualizado.getValorTotal())
                    .max(BigDecimal.ZERO)
                    .setScale(2, RoundingMode.HALF_UP));
            clienteService.update(clienteNovo);
            log.debug("Novos valores abatidos do saldo do cliente (ID: {})", clienteNovo.getId());
        }

        Pagamento salvo = pagamentoRepository.save(pagamentoAtualizado);
        log.info("Pagamento atualizado com sucesso");
        return salvo;
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal calcularFaturamentoUltimos30Dias() {
        LocalDateTime trintaDiasAtras = LocalDateTime.now().minusDays(30);
        BigDecimal soma = pagamentoRepository.somarFaturamentoDesde(trintaDiasAtras);
        return (soma != null ? soma : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }
}
