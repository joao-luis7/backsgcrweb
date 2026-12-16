package br.com.ifba.prg03projetosgcr.relatorio.service;

import br.com.ifba.prg03projetosgcr.cliente.entity.Cliente;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.RegraNegocioException;
import br.com.ifba.prg03projetosgcr.pagamento.entity.FormaPagamento;
import br.com.ifba.prg03projetosgcr.relatorio.dto.FaturamentoFormaPagamentoDTO;
import br.com.ifba.prg03projetosgcr.relatorio.dto.InadimplenteRelatorioDTO;
import br.com.ifba.prg03projetosgcr.relatorio.dto.ProdutoMaisVendidoDTO;
import br.com.ifba.prg03projetosgcr.relatorio.dto.RelatorioResumoResponseDTO;
import br.com.ifba.prg03projetosgcr.relatorio.repository.RelatorioRepository;
import br.com.ifba.prg03projetosgcr.venda.entity.Venda;
import br.com.ifba.prg03projetosgcr.venda.entity.enums.StatusVenda;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementação somente leitura do serviço de relatórios analíticos por período.
 *
 * @author João Luis
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RelatorioServiceImpl implements RelatorioService {

    private static final String CLIENTE_NAO_IDENTIFICADO = "Não Identificado";
    private static final int PRAZO_VENCIMENTO_DIAS = 30;
    private static final int LIMITE_MINIMO_PRODUTOS = 1;
    private static final int LIMITE_MAXIMO_PRODUTOS = 50;

    private final RelatorioRepository relatorioRepository;

    @Override
    @Transactional(readOnly = true)
    public RelatorioResumoResponseDTO gerarResumo(LocalDate dataInicio, LocalDate dataFim) {
        validarPeriodo(dataInicio, dataFim);
        LocalDateTime inicio = dataInicio.atStartOfDay();
        LocalDateTime fimExclusivo = dataFim.plusDays(1).atStartOfDay();
        log.debug("Gerando relatório resumo para o período {} a {}", dataInicio, dataFim);

        List<FaturamentoFormaPagamentoDTO> porFormaBruto = relatorioRepository
                .buscarFaturamentoPorFormaPagamento(inicio, fimExclusivo, StatusVenda.CANCELADA);

        List<FaturamentoFormaPagamentoDTO> porForma = porFormaBruto.stream()
                .map(item -> new FaturamentoFormaPagamentoDTO(
                        item.formaPagamento(),
                        item.quantidadeVendas() != null ? item.quantidadeVendas() : 0L,
                        escalaMonetaria(item.valorTotal())
                ))
                .toList();

        long quantidadeVendas = porForma.stream()
                .mapToLong(FaturamentoFormaPagamentoDTO::quantidadeVendas)
                .sum();
        BigDecimal totalVendido = escalaMonetaria(porForma.stream()
                .map(FaturamentoFormaPagamentoDTO::valorTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        BigDecimal ticketMedio = quantidadeVendas > 0
                ? totalVendido.divide(BigDecimal.valueOf(quantidadeVendas), 2, RoundingMode.HALF_UP)
                : escalaMonetaria(BigDecimal.ZERO);

        BigDecimal recebidoFiado = relatorioRepository.somarRecebidoFiadoNoPeriodo(
                inicio, fimExclusivo, FormaPagamento.FIADO);
        BigDecimal lucroEstimado = relatorioRepository.calcularLucroEstimadoNoPeriodo(
                inicio, fimExclusivo, StatusVenda.CANCELADA);

        return new RelatorioResumoResponseDTO(
                dataInicio,
                dataFim,
                totalVendido,
                quantidadeVendas,
                ticketMedio,
                escalaMonetaria(recebidoFiado),
                escalaMonetaria(lucroEstimado),
                porForma
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProdutoMaisVendidoDTO> listarProdutosMaisVendidos(
            LocalDate dataInicio, LocalDate dataFim, int limite) {
        validarPeriodo(dataInicio, dataFim);
        validarLimite(limite);
        LocalDateTime inicio = dataInicio.atStartOfDay();
        LocalDateTime fimExclusivo = dataFim.plusDays(1).atStartOfDay();
        log.debug("Listando top {} produtos mais vendidos de {} a {}", limite, dataInicio, dataFim);

        return relatorioRepository.buscarProdutosMaisVendidos(
                        inicio, fimExclusivo, StatusVenda.CANCELADA, PageRequest.of(0, limite))
                .stream()
                .map(p -> new ProdutoMaisVendidoDTO(
                        p.produtoId(),
                        p.nomeProduto(),
                        p.quantidadeVendida() != null ? p.quantidadeVendida() : 0L,
                        escalaMonetaria(p.totalFaturado())
                ))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<InadimplenteRelatorioDTO> listarInadimplentes(LocalDate dataInicio, LocalDate dataFim) {
        validarPeriodo(dataInicio, dataFim);
        LocalDateTime referencia = dataFim.plusDays(1).atStartOfDay();
        log.debug("Gerando relatório de inadimplência vencida até {}", dataFim);

        List<Cliente> clientesDevedores = relatorioRepository
                .buscarClientesAtivosDevedores(CLIENTE_NAO_IDENTIFICADO);
        if (clientesDevedores.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> clienteIds = clientesDevedores.stream()
                .map(Cliente::getId)
                .toList();

        Map<Long, List<Venda>> vendasPorCliente = relatorioRepository
                .buscarVendasFiadoFinalizadasPorClientes(
                        clienteIds, FormaPagamento.FIADO, StatusVenda.FINALIZADA)
                .stream()
                .collect(Collectors.groupingBy(v -> v.getCliente().getId()));

        List<InadimplenteRelatorioDTO> inadimplentes = new ArrayList<>();
        for (Cliente cliente : clientesDevedores) {
            List<Venda> vendasFiadoDesc = vendasPorCliente.getOrDefault(
                    cliente.getId(), Collections.emptyList());
            InadimplenciaCalculada calculo = calcularInadimplenciaFifo(
                    cliente.getSaldoDevedor(), vendasFiadoDesc, referencia);
            BigDecimal valorVencidoArredondado = escalaMonetaria(calculo.valorVencido());
            if (valorVencidoArredondado.compareTo(BigDecimal.ZERO) > 0) {
                inadimplentes.add(new InadimplenteRelatorioDTO(
                        cliente.getId(),
                        cliente.getNome(),
                        cliente.getTelefone(),
                        escalaMonetaria(cliente.getSaldoDevedor()),
                        valorVencidoArredondado,
                        calculo.diasEmAtraso()
                ));
            }
        }

        inadimplentes.sort(Comparator
                .comparingInt(InadimplenteRelatorioDTO::diasEmAtraso).reversed()
                .thenComparing(InadimplenteRelatorioDTO::valorVencido, Comparator.reverseOrder())
                .thenComparing(InadimplenteRelatorioDTO::nomeCliente, String.CASE_INSENSITIVE_ORDER));

        return inadimplentes;
    }

    private void validarPeriodo(LocalDate dataInicio, LocalDate dataFim) {
        if (dataInicio == null || dataFim == null) {
            throw new RegraNegocioException("As datas inicial e final são obrigatórias.");
        }
        if (dataInicio.isAfter(dataFim)) {
            throw new RegraNegocioException("A data inicial não pode ser posterior à data final.");
        }
    }

    private void validarLimite(int limite) {
        if (limite < LIMITE_MINIMO_PRODUTOS || limite > LIMITE_MAXIMO_PRODUTOS) {
            throw new RegraNegocioException("O limite deve estar entre 1 e 50.");
        }
    }

    protected InadimplenciaCalculada calcularInadimplenciaFifo(
            BigDecimal saldoDevedor, List<Venda> vendasFiadoDesc, LocalDateTime referencia) {
        if (saldoDevedor == null || saldoDevedor.compareTo(BigDecimal.ZERO) <= 0
                || vendasFiadoDesc == null || vendasFiadoDesc.isEmpty()) {
            return new InadimplenciaCalculada(escalaMonetaria(BigDecimal.ZERO), 0);
        }

        BigDecimal restanteParaCobrir = saldoDevedor;
        BigDecimal valorVencido = BigDecimal.ZERO;
        int maiorDiasEmAtraso = 0;

        for (Venda venda : vendasFiadoDesc) {
            if (restanteParaCobrir.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }
            BigDecimal valorVenda = venda.getValorTotal() != null ? venda.getValorTotal() : BigDecimal.ZERO;
            BigDecimal parcelaEmAberto = valorVenda.min(restanteParaCobrir);
            restanteParaCobrir = restanteParaCobrir.subtract(parcelaEmAberto);

            if (venda.getDataHora() != null) {
                LocalDateTime vencimento = venda.getDataHora().plusDays(PRAZO_VENCIMENTO_DIAS);
                if (vencimento.isBefore(referencia)) {
                    valorVencido = valorVencido.add(parcelaEmAberto);
                    int dias = (int) Math.max(0, ChronoUnit.DAYS.between(vencimento, referencia));
                    if (dias > maiorDiasEmAtraso) {
                        maiorDiasEmAtraso = dias;
                    }
                }
            }
        }

        return new InadimplenciaCalculada(escalaMonetaria(valorVencido), maiorDiasEmAtraso);
    }

    private BigDecimal escalaMonetaria(BigDecimal valor) {
        return (valor != null ? valor : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    protected record InadimplenciaCalculada(BigDecimal valorVencido, int diasEmAtraso) {
    }
}
