package br.com.ifba.prg03projetosgcr.relatorio.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class RelatorioServiceImplTest {

    @Mock
    private RelatorioRepository relatorioRepository;

    @InjectMocks
    private RelatorioServiceImpl service;

    @Test
    void deveGerarResumoComTotaisTicketMedioLucroEFaturamentoPorFormaPagamento() {
        LocalDate inicio = LocalDate.of(2026, 12, 1);
        LocalDate fim = LocalDate.of(2026, 12, 15);
        LocalDateTime inicioDt = inicio.atStartOfDay();
        LocalDateTime fimDt = fim.plusDays(1).atStartOfDay();

        when(relatorioRepository.buscarFaturamentoPorFormaPagamento(inicioDt, fimDt, StatusVenda.CANCELADA))
                .thenReturn(List.of(
                        new FaturamentoFormaPagamentoDTO(FormaPagamento.PIX, 2L, new BigDecimal("200.00")),
                        new FaturamentoFormaPagamentoDTO(FormaPagamento.DINHEIRO, 1L, new BigDecimal("100.00"))
                ));
        when(relatorioRepository.somarRecebidoFiadoNoPeriodo(inicioDt, fimDt, FormaPagamento.FIADO))
                .thenReturn(new BigDecimal("85.50"));
        when(relatorioRepository.calcularLucroEstimadoNoPeriodo(inicioDt, fimDt, StatusVenda.CANCELADA))
                .thenReturn(new BigDecimal("120.345"));

        RelatorioResumoResponseDTO resumo = service.gerarResumo(inicio, fim);

        assertEquals(inicio, resumo.dataInicio());
        assertEquals(fim, resumo.dataFim());
        assertEquals(new BigDecimal("300.00"), resumo.totalVendido());
        assertEquals(3L, resumo.quantidadeVendas());
        assertEquals(new BigDecimal("100.00"), resumo.ticketMedio());
        assertEquals(new BigDecimal("85.50"), resumo.totalRecebidoFiado());
        assertEquals(new BigDecimal("120.35"), resumo.lucroEstimado());
        assertEquals(2, resumo.faturamentoPorFormaPagamento().size());
    }

    @Test
    void deveGerarResumoZeradoParaPeriodoSemMovimentacoes() {
        LocalDate inicio = LocalDate.of(1999, 1, 1);
        LocalDate fim = LocalDate.of(1999, 1, 31);
        LocalDateTime inicioDt = inicio.atStartOfDay();
        LocalDateTime fimDt = fim.plusDays(1).atStartOfDay();

        when(relatorioRepository.buscarFaturamentoPorFormaPagamento(inicioDt, fimDt, StatusVenda.CANCELADA))
                .thenReturn(Collections.emptyList());
        when(relatorioRepository.somarRecebidoFiadoNoPeriodo(inicioDt, fimDt, FormaPagamento.FIADO))
                .thenReturn(BigDecimal.ZERO);
        when(relatorioRepository.calcularLucroEstimadoNoPeriodo(inicioDt, fimDt, StatusVenda.CANCELADA))
                .thenReturn(BigDecimal.ZERO);

        RelatorioResumoResponseDTO resumo = service.gerarResumo(inicio, fim);

        assertEquals(new BigDecimal("0.00"), resumo.totalVendido());
        assertEquals(0L, resumo.quantidadeVendas());
        assertEquals(new BigDecimal("0.00"), resumo.ticketMedio());
        assertEquals(new BigDecimal("0.00"), resumo.totalRecebidoFiado());
        assertEquals(new BigDecimal("0.00"), resumo.lucroEstimado());
        assertTrue(resumo.faturamentoPorFormaPagamento().isEmpty());
    }

    @Test
    void deveCalcularTicketMedioComDizimaPeriodicaUsandoHalfUp() {
        LocalDate inicio = LocalDate.of(2026, 12, 1);
        LocalDate fim = LocalDate.of(2026, 12, 15);
        LocalDateTime inicioDt = inicio.atStartOfDay();
        LocalDateTime fimDt = fim.plusDays(1).atStartOfDay();

        when(relatorioRepository.buscarFaturamentoPorFormaPagamento(inicioDt, fimDt, StatusVenda.CANCELADA))
                .thenReturn(List.of(new FaturamentoFormaPagamentoDTO(FormaPagamento.PIX, 3L, new BigDecimal("100.00"))));
        when(relatorioRepository.somarRecebidoFiadoNoPeriodo(inicioDt, fimDt, FormaPagamento.FIADO))
                .thenReturn(null);
        when(relatorioRepository.calcularLucroEstimadoNoPeriodo(inicioDt, fimDt, StatusVenda.CANCELADA))
                .thenReturn(null);

        RelatorioResumoResponseDTO resumo = service.gerarResumo(inicio, fim);

        assertEquals(new BigDecimal("33.33"), resumo.ticketMedio());
        assertEquals(new BigDecimal("0.00"), resumo.totalRecebidoFiado());
        assertEquals(new BigDecimal("0.00"), resumo.lucroEstimado());
    }

    @Test
    void deveLancarRegraNegocioQuandoDataInicioMaiorQueDataFim() {
        LocalDate inicio = LocalDate.of(2026, 12, 20);
        LocalDate fim = LocalDate.of(2026, 12, 10);

        RegraNegocioException exResumo = assertThrows(
                RegraNegocioException.class,
                () -> service.gerarResumo(inicio, fim)
        );
        assertEquals("A data inicial não pode ser posterior à data final.", exResumo.getMessage());

        assertThrows(RegraNegocioException.class, () -> service.listarProdutosMaisVendidos(inicio, fim, 10));
        assertThrows(RegraNegocioException.class, () -> service.listarInadimplentes(inicio, fim));
        verify(relatorioRepository, never()).buscarFaturamentoPorFormaPagamento(any(), any(), any());
    }

    @Test
    void deveListarProdutosMaisVendidosRespeitandoLimite() {
        LocalDate inicio = LocalDate.of(2026, 12, 1);
        LocalDate fim = LocalDate.of(2026, 12, 15);
        LocalDateTime inicioDt = inicio.atStartOfDay();
        LocalDateTime fimDt = fim.plusDays(1).atStartOfDay();

        when(relatorioRepository.buscarProdutosMaisVendidos(
                inicioDt, fimDt, StatusVenda.CANCELADA, PageRequest.of(0, 5)))
                .thenReturn(List.of(new ProdutoMaisVendidoDTO(4L, "Arroz 5kg", 35L, new BigDecimal("1050.00"))));

        List<ProdutoMaisVendidoDTO> resultado = service.listarProdutosMaisVendidos(inicio, fim, 5);

        assertEquals(1, resultado.size());
        assertEquals(4L, resultado.get(0).produtoId());
        assertEquals("Arroz 5kg", resultado.get(0).nomeProduto());
        assertEquals(35L, resultado.get(0).quantidadeVendida());
        assertEquals(new BigDecimal("1050.00"), resultado.get(0).totalFaturado());
    }

    @Test
    void deveRejeitarLimiteForaDaFaixaPermitida() {
        LocalDate inicio = LocalDate.of(2026, 12, 1);
        LocalDate fim = LocalDate.of(2026, 12, 15);

        RegraNegocioException exZero = assertThrows(
                RegraNegocioException.class,
                () -> service.listarProdutosMaisVendidos(inicio, fim, 0)
        );
        assertEquals("O limite deve estar entre 1 e 50.", exZero.getMessage());

        RegraNegocioException exAcima = assertThrows(
                RegraNegocioException.class,
                () -> service.listarProdutosMaisVendidos(inicio, fim, 51)
        );
        assertEquals("O limite deve estar entre 1 e 50.", exAcima.getMessage());
        verify(relatorioRepository, never()).buscarProdutosMaisVendidos(any(), any(), any(), any());
    }

    @Test
    void deveCalcularInadimplenciaSnapshotFifoComValorVencidoParcialEOrdenacao() {
        LocalDate inicio = LocalDate.of(2026, 12, 1);
        LocalDate fim = LocalDate.of(2026, 12, 15);

        Cliente clienteEmDia = criarCliente(1L, "Carlos Em Dia", "77999990001", new BigDecimal("50.00"));
        Cliente clienteParcial = criarCliente(2L, "Ana Parcial", "77999990002", new BigDecimal("80.00"));
        Cliente clienteAtrasada = criarCliente(3L, "Maria Souza", "77999998888", new BigDecimal("150.00"));

        when(relatorioRepository.buscarClientesAtivosDevedores("Não Identificado"))
                .thenReturn(List.of(clienteEmDia, clienteParcial, clienteAtrasada));

        // Carlos: venda recente (10 dias antes de dataFim) -> não vencida
        Venda vCarlos = criarVendaFiado(clienteEmDia, new BigDecimal("50.00"), LocalDateTime.of(2026, 12, 5, 10, 0));

        // Ana: saldoDevedor = 80 -> venda recente 50 (não vencida) + 30 restantes da venda antiga 70 (vencida há 10 dias)
        Venda vAnaRecente = criarVendaFiado(clienteParcial, new BigDecimal("50.00"), LocalDateTime.of(2026, 12, 10, 10, 0));
        Venda vAnaAntiga = criarVendaFiado(clienteParcial, new BigDecimal("70.00"), LocalDateTime.of(2026, 11, 5, 10, 0));

        // Maria: saldoDevedor = 150 -> venda de 2026-10-08 (vencimento 2026-11-07 -> 38 dias em atraso em 2026-12-15)
        Venda vMariaVencida = criarVendaFiado(clienteAtrasada, new BigDecimal("150.00"), LocalDateTime.of(2026, 10, 8, 10, 0));

        when(relatorioRepository.buscarVendasFiadoFinalizadasPorClientes(
                eq(List.of(1L, 2L, 3L)), eq(FormaPagamento.FIADO), eq(StatusVenda.FINALIZADA)))
                .thenReturn(List.of(vCarlos, vAnaRecente, vAnaAntiga, vMariaVencida));

        List<InadimplenteRelatorioDTO> resultado = service.listarInadimplentes(inicio, fim);

        assertEquals(2, resultado.size());

        // Ordenado por diasEmAtraso DESC: Maria (38d) primeiro, depois Ana (10d)
        InadimplenteRelatorioDTO primeiro = resultado.get(0);
        assertEquals(3L, primeiro.clienteId());
        assertEquals("Maria Souza", primeiro.nomeCliente());
        assertEquals(new BigDecimal("150.00"), primeiro.saldoDevedor());
        assertEquals(new BigDecimal("150.00"), primeiro.valorVencido());
        assertEquals(38, primeiro.diasEmAtraso());

        InadimplenteRelatorioDTO segundo = resultado.get(1);
        assertEquals(2L, segundo.clienteId());
        assertEquals("Ana Parcial", segundo.nomeCliente());
        assertEquals(new BigDecimal("80.00"), segundo.saldoDevedor());
        assertEquals(new BigDecimal("30.00"), segundo.valorVencido());
        assertEquals(10, segundo.diasEmAtraso());
    }

    @Test
    void deveCalcularInadimplenciaFifoComCentavosExatos() {
        LocalDate inicio = LocalDate.of(2026, 12, 1);
        LocalDate fim = LocalDate.of(2026, 12, 15);

        // 70.33 (antiga vencida) + 49.67 (recente não vencida) = 120.00; após pagar 50.00 -> saldo 70.00 -> 20.33 vencidos
        Cliente cliente = criarCliente(10L, "Joao Centavos", "77999997777", new BigDecimal("70.00"));
        when(relatorioRepository.buscarClientesAtivosDevedores("Não Identificado"))
                .thenReturn(List.of(cliente));

        Venda recente = criarVendaFiado(cliente, new BigDecimal("49.67"), LocalDateTime.of(2026, 12, 10, 10, 0));
        Venda antiga = criarVendaFiado(cliente, new BigDecimal("70.33"), LocalDateTime.of(2026, 11, 5, 10, 0));
        when(relatorioRepository.buscarVendasFiadoFinalizadasPorClientes(
                eq(List.of(10L)), eq(FormaPagamento.FIADO), eq(StatusVenda.FINALIZADA)))
                .thenReturn(List.of(recente, antiga));

        List<InadimplenteRelatorioDTO> resultado = service.listarInadimplentes(inicio, fim);

        assertEquals(1, resultado.size());
        assertEquals(new BigDecimal("20.33"), resultado.get(0).valorVencido());
        assertEquals(10, resultado.get(0).diasEmAtraso());
    }

    private Cliente criarCliente(Long id, String nome, String telefone, BigDecimal saldoDevedor) {
        Cliente cliente = new Cliente();
        ReflectionTestUtils.setField(cliente, "id", id);
        cliente.setNome(nome);
        cliente.setTelefone(telefone);
        cliente.setAtivo(true);
        cliente.setSaldoDevedor(saldoDevedor);
        return cliente;
    }

    private Venda criarVendaFiado(Cliente cliente, BigDecimal valorTotal, LocalDateTime dataHora) {
        Venda venda = new Venda();
        venda.setCliente(cliente);
        venda.setValorTotal(valorTotal);
        venda.setDataHora(dataHora);
        venda.setFormaPagamento(FormaPagamento.FIADO);
        venda.setStatusVenda(StatusVenda.FINALIZADA);
        return venda;
    }
}
