package br.com.ifba.prg03projetosgcr.venda.service;

import br.com.ifba.prg03projetosgcr.cliente.entity.Cliente;
import br.com.ifba.prg03projetosgcr.cliente.service.ClienteService;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.RecursoNaoEncontradoException;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.RegraNegocioException;
import br.com.ifba.prg03projetosgcr.pagamento.entity.FormaPagamento;
import br.com.ifba.prg03projetosgcr.produto.entity.Produto;
import br.com.ifba.prg03projetosgcr.produto.service.ProdutoService;
import br.com.ifba.prg03projetosgcr.util.ValidatorUtil;
import br.com.ifba.prg03projetosgcr.venda.entity.ItemVenda;
import br.com.ifba.prg03projetosgcr.venda.entity.Venda;
import br.com.ifba.prg03projetosgcr.venda.entity.enums.StatusVenda;
import br.com.ifba.prg03projetosgcr.venda.repository.VendaRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementação do processamento transacional de vendas, baixa/estorno de estoque e controle de fiado.
 *
 * @author João Luis
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VendaServiceImpl implements VendaService {

    private final VendaRepository vendaRepository;
    private final ProdutoService produtoService;
    private final ClienteService clienteService;
    private final ValidatorUtil validatorUtil;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Venda realizarVenda(Venda venda) {
        log.info("Iniciando o processamento de uma nova venda.");

        validatorUtil.validateNotNull(venda.getFormaPagamento(), "A forma de pagamento é obrigatória.");
        validatorUtil.validateListaNotEmpty(venda.getItens(), "O carrinho está vazio, adicione produtos antes de finalizar");

        if (venda.getCliente() != null && venda.getCliente().getId() != null) {
            Cliente clienteNoBanco = clienteService.findById(venda.getCliente().getId());
            venda.setCliente(clienteNoBanco);
        }

        if (venda.getFormaPagamento() == FormaPagamento.FIADO) {
            if (venda.getCliente() == null
                    || venda.getCliente().getId() == null
                    || "Não Identificado".equalsIgnoreCase(venda.getCliente().getNome())) {
                log.warn("Venda FIADO recusada: cliente não identificado.");
                throw new RegraNegocioException("Vendas na modalidade FIADO exigem um cliente cadastrado e identificado.");
            }
        } else if (venda.getCliente() == null) {
            log.debug("Venda sem cliente. Vinculando 'Não Identificado'...");

            List<Cliente> clientesPadrao = clienteService.findByNome("Não Identificado");
            Cliente clientePadrao;

            if (clientesPadrao.isEmpty()) {
                clientePadrao = new Cliente();
                clientePadrao.setNome("Não Identificado");
                clientePadrao.setTelefone("00000000000");
                clientePadrao.setAtivo(true);

                clientePadrao = clienteService.save(clientePadrao);
                log.info("Cliente 'Não Identificado' criado no banco de dados automaticamente.");
            } else {
                clientePadrao = clientesPadrao.get(0);
            }

            venda.setCliente(clientePadrao);
        }

        BigDecimal totalVenda = BigDecimal.ZERO;

        for (ItemVenda item : venda.getItens()) {
            validatorUtil.validateValorMaiorQueZero(item.getQuantidade(), "quantidade do item");

            log.debug("Processando item. Verificando estoque do produto ID: {}", item.getProduto().getId());
            Produto p = produtoService.findById(item.getProduto().getId());
            if (p.getQuantidadeEstoque() < item.getQuantidade()) {
                log.warn("Operação abortada por regra de negócio: Estoque insuficiente para o produto '{}'. Disponível: {}, Solicitado: {}",
                        p.getNome(), p.getQuantidadeEstoque(), item.getQuantidade());
                throw new RegraNegocioException("Estoque insuficiente para o produto: " + p.getNome());
            }

            BigDecimal precoUnitario = p.getPrecoUnidade();
            BigDecimal subtotal = precoUnitario
                    .multiply(BigDecimal.valueOf(item.getQuantidade()))
                    .setScale(2, RoundingMode.HALF_UP);

            item.setProduto(p);
            item.setVenda(venda);
            item.setPrecoUnitario(precoUnitario);
            item.setSubtotal(subtotal);
            totalVenda = totalVenda.add(subtotal);

            int estoqueAnterior = p.getQuantidadeEstoque();
            p.setQuantidadeEstoque(estoqueAnterior - item.getQuantidade());
            log.debug("Abatendo estoque de '{}'. Estoque anterior: {}, Novo estoque: {}", p.getNome(), estoqueAnterior, p.getQuantidadeEstoque());
            produtoService.update(p);
        }

        venda.setValorTotal(totalVenda);
        venda.setDataHora(LocalDateTime.now());
        venda.setStatusVenda(StatusVenda.FINALIZADA);

        if (venda.getFormaPagamento() == FormaPagamento.FIADO) {
            log.debug("Venda configurada como FIADO. Ajustando limite e dívida do cliente ID: {}", venda.getCliente().getId());
            Cliente cliente = clienteService.findById(venda.getCliente().getId());
            BigDecimal saldoAnterior = cliente.getSaldoDevedor() != null ? cliente.getSaldoDevedor() : BigDecimal.ZERO;
            cliente.setSaldoDevedor(saldoAnterior.add(totalVenda));
            log.debug("Saldo devedor do cliente ID {} modificado. Antigo: R$ {}, Novo: R$ {}", cliente.getId(), saldoAnterior, cliente.getSaldoDevedor());
            clienteService.update(cliente);
        }

        log.info("Venda processada com sucesso. Salvando no banco de dados. Total: R$ {}", totalVenda);
        return vendaRepository.save(venda);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Venda> findAll(Pageable pageable) {
        log.debug("Executando consulta paginada de vendas: página {}, tamanho {}",
                pageable.getPageNumber(), pageable.getPageSize());
        return vendaRepository.findAll(pageable);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelarVenda(Long id) {
        log.info("Iniciando requisição de cancelamento para a venda ID: {}", id);
        Venda venda = vendaRepository.findByIdComItens(id)
                .orElseThrow(() -> {
                    log.warn("Cancelamento abortado: Venda ID {} inexistente no sistema.", id);
                    return new RecursoNaoEncontradoException("Venda não encontrada no sistema.");
                });

        if (venda.getStatusVenda() == StatusVenda.CANCELADA) {
            log.warn("Cancelamento rejeitado: Venda ID {} já está no status CANCELADA.", id);
            throw new RegraNegocioException("Esta venda já consta como CANCELADA!");
        }

        if (venda.getFormaPagamento() == FormaPagamento.FIADO && venda.getCliente() != null) {
            Cliente cliente = venda.getCliente();
            BigDecimal saldoAnterior = cliente.getSaldoDevedor() != null ? cliente.getSaldoDevedor() : BigDecimal.ZERO;
            BigDecimal novoSaldo = saldoAnterior.subtract(venda.getValorTotal())
                    .max(BigDecimal.ZERO)
                    .setScale(2, RoundingMode.HALF_UP);

            clienteService.atualizarSaldo(cliente.getId(), novoSaldo);
            log.debug("Estorno de FIADO efetuado no cliente ID {}. Saldo devedor reduzido de R$ {} para R$ {}",
                    cliente.getId(), saldoAnterior, novoSaldo);
        }

        for (ItemVenda item : venda.getItens()) {
            Produto produto = item.getProduto();
            int estoqueAtual = produto.getQuantidadeEstoque();
            int quantidadeDevolvida = item.getQuantidade();

            produto.setQuantidadeEstoque(estoqueAtual + quantidadeDevolvida);
            log.debug("Estorno de estoque realizado. Produto: '{}', Quantidade devolvida: {}, Novo estoque: {}",
                    produto.getNome(), quantidadeDevolvida, produto.getQuantidadeEstoque());
            produtoService.update(produto);
        }

        venda.setStatusVenda(StatusVenda.CANCELADA);
        vendaRepository.save(venda);
        log.info("Cancelamento concluído com sucesso para a venda ID: {}.", id);
    }

    @Override
    @Transactional(readOnly = true)
    public Venda findByIdComItens(Long id) {
        log.debug("Executando busca explícita da venda ID: {} com carregamento de itens.", id);
        return vendaRepository.findByIdComItens(id)
                .orElseThrow(() -> {
                    log.warn("Busca com itens mal-sucedida: Venda ID {} não existe.", id);
                    return new RecursoNaoEncontradoException("Venda não encontrada!");
                });
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal calcularFaturamentoDoDia() {
        log.debug("Calculando faturamento diário");
        LocalDateTime inicio = LocalDate.now().atStartOfDay();
        LocalDateTime fim = LocalDate.now().plusDays(1).atStartOfDay();

        List<StatusVenda> statusValidos = Arrays.asList(
                StatusVenda.ABERTA,
                StatusVenda.FINALIZADA
        );

        BigDecimal faturamento = vendaRepository.calcularFaturamentoDoDia(inicio, fim, statusValidos);
        return (faturamento != null ? faturamento : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    @Transactional(readOnly = true)
    public Long contarVendasDoDia() {
        log.debug("Contando a quantidade de vendas do dia");
        LocalDateTime inicio = LocalDate.now().atStartOfDay();
        LocalDateTime fim = LocalDate.now().plusDays(1).atStartOfDay();

        List<StatusVenda> statusValidos = Arrays.asList(
                StatusVenda.ABERTA,
                StatusVenda.FINALIZADA
        );

        Long quantidade = vendaRepository.contarVendasDoDia(inicio, fim, statusValidos);
        return quantidade != null ? quantidade : 0L;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Venda> findByClienteId(Long idCliente) {
        log.debug("Buscando histórico de vendas do cliente ID: {}", idCliente);
        return vendaRepository.findByClienteIdOrderByDataHoraDesc(idCliente);
    }
}
