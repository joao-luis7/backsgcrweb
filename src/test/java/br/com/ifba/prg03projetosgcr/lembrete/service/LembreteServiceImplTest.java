package br.com.ifba.prg03projetosgcr.lembrete.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.ifba.prg03projetosgcr.cliente.entity.Cliente;
import br.com.ifba.prg03projetosgcr.cliente.repository.ClienteRepository;
import br.com.ifba.prg03projetosgcr.funcionario.repository.FuncionarioRepository;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.RecursoNaoEncontradoException;
import br.com.ifba.prg03projetosgcr.lembrete.dto.ClienteElegivelLembreteDTO;
import br.com.ifba.prg03projetosgcr.lembrete.entity.Lembrete;
import br.com.ifba.prg03projetosgcr.lembrete.entity.enums.StatusLembrete;
import br.com.ifba.prg03projetosgcr.lembrete.repository.LembreteRepository;
import br.com.ifba.prg03projetosgcr.pagamento.entity.FormaPagamento;
import br.com.ifba.prg03projetosgcr.venda.entity.Venda;
import br.com.ifba.prg03projetosgcr.venda.entity.enums.StatusVenda;
import br.com.ifba.prg03projetosgcr.venda.repository.VendaRepository;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class LembreteServiceImplTest {

    @Mock
    private LembreteRepository lembreteRepository;
    @Mock
    private ClienteRepository clienteRepository;
    @Mock
    private VendaRepository vendaRepository;
    @Mock
    private FuncionarioRepository funcionarioRepository;

    @InjectMocks
    private LembreteServiceImpl service;

    @Test
    void deveCalcularFifoReversoEConsiderarApenasVendaEmAbertoParaInadimplencia() {
        Cliente clienteQuitouAntiga = criarCliente(1L, "João", 20.0);
        Cliente clienteInadimplente = criarCliente(2L, "Maria", 150.0);
        Pageable pageable = PageRequest.of(0, 10);

        when(clienteRepository.findByAtivoTrueAndSaldoDevedorGreaterThanAndNomeNot(0.0, "Não Identificado", pageable))
                .thenReturn(new PageImpl<>(List.of(clienteQuitouAntiga, clienteInadimplente), pageable, 2));

        Venda vRecenteJoao = criarVendaFiado(clienteQuitouAntiga, 50.0, LocalDateTime.now().minusDays(10));
        Venda vAntigaJoao = criarVendaFiado(clienteQuitouAntiga, 70.0, LocalDateTime.now().minusDays(45));
        Venda vVencidaMaria = criarVendaFiado(clienteInadimplente, 150.0, LocalDateTime.now().minusDays(38));

        when(vendaRepository.findVendasFiadoFinalizadasPorClientes(
                List.of(1L, 2L), FormaPagamento.FIADO, StatusVenda.FINALIZADA))
                .thenReturn(List.of(vRecenteJoao, vAntigaJoao, vVencidaMaria));

        LocalDateTime ultimoEnvioMaria = LocalDateTime.now().minusDays(2);
        when(lembreteRepository.buscarUltimosEnviosPorClientes(List.of(1L, 2L), StatusLembrete.ENVIADO))
                .thenReturn(List.<Object[]>of(new Object[]{2L, ultimoEnvioMaria}));

        Page<ClienteElegivelLembreteDTO> resultado = service.listarElegiveis(pageable);

        assertEquals(2, resultado.getContent().size());
        ClienteElegivelLembreteDTO dtoJoao = resultado.getContent().get(0);
        assertFalse(dtoJoao.inadimplente());
        assertEquals(0, dtoJoao.diasEmAtraso());

        ClienteElegivelLembreteDTO dtoMaria = resultado.getContent().get(1);
        assertTrue(dtoMaria.inadimplente());
        assertEquals(8, dtoMaria.diasEmAtraso());
        assertEquals(ultimoEnvioMaria, dtoMaria.ultimoLembreteEm());
    }

    @Test
    void deveRetornarNaoInadimplenteQuandoClienteNaoPossuiVendasFiado() {
        Cliente cliente = criarCliente(1L, "Carlos", 100.0);
        Pageable pageable = PageRequest.of(0, 10);

        when(clienteRepository.findByAtivoTrueAndSaldoDevedorGreaterThanAndNomeNot(0.0, "Não Identificado", pageable))
                .thenReturn(new PageImpl<>(List.of(cliente), pageable, 1));

        when(vendaRepository.findVendasFiadoFinalizadasPorClientes(
                List.of(1L), FormaPagamento.FIADO, StatusVenda.FINALIZADA))
                .thenReturn(Collections.emptyList());

        when(lembreteRepository.buscarUltimosEnviosPorClientes(List.of(1L), StatusLembrete.ENVIADO))
                .thenReturn(Collections.emptyList());

        Page<ClienteElegivelLembreteDTO> resultado = service.listarElegiveis(pageable);

        assertEquals(1, resultado.getContent().size());
        ClienteElegivelLembreteDTO dto = resultado.getContent().get(0);
        assertFalse(dto.inadimplente());
        assertEquals(0, dto.diasEmAtraso());
    }

    @Test
    void deveCruzarDuasVendasNoFifoReversoQuandoSaldoMaiorQueMaisRecente() {
        Cliente cliente = criarCliente(1L, "Ana", 100.0);
        Pageable pageable = PageRequest.of(0, 10);

        when(clienteRepository.findByAtivoTrueAndSaldoDevedorGreaterThanAndNomeNot(0.0, "Não Identificado", pageable))
                .thenReturn(new PageImpl<>(List.of(cliente), pageable, 1));

        // Venda mais recente de 40 (há 10 dias), venda mais antiga de 70 (há 40 dias)
        // Saldo = 100. Acumulado atinge 100 na venda mais antiga (40 + 60 = 100)
        Venda vRecente = criarVendaFiado(cliente, 40.0, LocalDateTime.now().minusDays(10));
        Venda vAntiga = criarVendaFiado(cliente, 70.0, LocalDateTime.now().minusDays(40));

        when(vendaRepository.findVendasFiadoFinalizadasPorClientes(
                List.of(1L), FormaPagamento.FIADO, StatusVenda.FINALIZADA))
                .thenReturn(List.of(vRecente, vAntiga));

        when(lembreteRepository.buscarUltimosEnviosPorClientes(List.of(1L), StatusLembrete.ENVIADO))
                .thenReturn(Collections.emptyList());

        Page<ClienteElegivelLembreteDTO> resultado = service.listarElegiveis(pageable);

        assertTrue(resultado.getContent().get(0).inadimplente());
        assertEquals(10, resultado.getContent().get(0).diasEmAtraso()); // 40 - 30 = 10 dias
    }

    @Test
    void deveRetornarPaginaVaziaSemDispararQueriesEmLote() {
        Pageable pageable = PageRequest.of(0, 10);
        when(clienteRepository.findByAtivoTrueAndSaldoDevedorGreaterThanAndNomeNot(0.0, "Não Identificado", pageable))
                .thenReturn(Page.empty(pageable));

        Page<ClienteElegivelLembreteDTO> resultado = service.listarElegiveis(pageable);

        assertTrue(resultado.isEmpty());
        verify(vendaRepository, never()).findVendasFiadoFinalizadasPorClientes(any(), any(), any());
        verify(lembreteRepository, never()).buscarUltimosEnviosPorClientes(any(), any());
    }

    @Test
    void deveListarLembretesComE_SemStatus() {
        Pageable pageable = PageRequest.of(0, 10);
        when(lembreteRepository.findAll(pageable)).thenReturn(Page.empty(pageable));
        when(lembreteRepository.findByStatus(eq(StatusLembrete.PENDENTE), any())).thenReturn(Page.empty(pageable));

        service.findAll(null, pageable);
        service.findAll(StatusLembrete.PENDENTE, pageable);

        verify(lembreteRepository).findAll(pageable);
        verify(lembreteRepository).findByStatus(StatusLembrete.PENDENTE, pageable);
    }

    @Test
    void deveRetornarLembretePorIdComSucesso() {
        Lembrete lembrete = new Lembrete();
        ReflectionTestUtils.setField(lembrete, "id", 10L);
        when(lembreteRepository.findByIdComRelacionamentos(10L)).thenReturn(Optional.of(lembrete));

        Lembrete encontrado = service.findById(10L);

        assertNotNull(encontrado);
        assertEquals(10L, encontrado.getId());
    }

    @Test
    void deveLancarRecursoNaoEncontradoQuandoIdInexistente() {
        when(lembreteRepository.findByIdComRelacionamentos(999L)).thenReturn(Optional.empty());
        assertThrows(RecursoNaoEncontradoException.class, () -> service.findById(999L));
    }

    private Cliente criarCliente(Long id, String nome, double saldo) {
        Cliente c = new Cliente();
        ReflectionTestUtils.setField(c, "id", id);
        c.setNome(nome);
        c.setTelefone("77999998888");
        c.setAtivo(true);
        c.setSaldoDevedor(saldo);
        return c;
    }

    private Venda criarVendaFiado(Cliente cliente, double valor, LocalDateTime dataHora) {
        Venda v = new Venda();
        v.setCliente(cliente);
        v.setValorTotal(valor);
        v.setDataHora(dataHora);
        v.setFormaPagamento(FormaPagamento.FIADO);
        v.setStatusVenda(StatusVenda.FINALIZADA);
        return v;
    }
}
