package br.com.ifba.prg03projetosgcr.lembrete.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.ifba.prg03projetosgcr.cliente.entity.Cliente;
import br.com.ifba.prg03projetosgcr.cliente.repository.ClienteRepository;
import br.com.ifba.prg03projetosgcr.funcionario.entity.Funcionario;
import br.com.ifba.prg03projetosgcr.funcionario.repository.FuncionarioRepository;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.RecursoNaoEncontradoException;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.RegraNegocioException;
import br.com.ifba.prg03projetosgcr.lembrete.dto.ClienteElegivelLembreteDTO;
import br.com.ifba.prg03projetosgcr.lembrete.dto.LembreteRequestDTO;
import br.com.ifba.prg03projetosgcr.lembrete.entity.Lembrete;
import br.com.ifba.prg03projetosgcr.lembrete.entity.enums.CanalLembrete;
import br.com.ifba.prg03projetosgcr.lembrete.entity.enums.StatusLembrete;
import br.com.ifba.prg03projetosgcr.lembrete.repository.LembreteRepository;
import br.com.ifba.prg03projetosgcr.pagamento.entity.FormaPagamento;
import br.com.ifba.prg03projetosgcr.venda.entity.Venda;
import br.com.ifba.prg03projetosgcr.venda.entity.enums.StatusVenda;
import br.com.ifba.prg03projetosgcr.venda.repository.VendaRepository;
import java.math.BigDecimal;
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
        Cliente clienteQuitouAntiga = criarCliente(1L, "João", new BigDecimal("20.00"), true);
        Cliente clienteInadimplente = criarCliente(2L, "Maria", new BigDecimal("150.00"), true);
        Pageable pageable = PageRequest.of(0, 10);

        when(clienteRepository.findByAtivoTrueAndSaldoDevedorGreaterThanAndNomeNot(BigDecimal.ZERO, "Não Identificado", pageable))
                .thenReturn(new PageImpl<>(List.of(clienteQuitouAntiga, clienteInadimplente), pageable, 2));

        Venda vRecenteJoao = criarVendaFiado(clienteQuitouAntiga, new BigDecimal("50.00"), LocalDateTime.now().minusDays(10));
        Venda vAntigaJoao = criarVendaFiado(clienteQuitouAntiga, new BigDecimal("70.00"), LocalDateTime.now().minusDays(45));
        Venda vVencidaMaria = criarVendaFiado(clienteInadimplente, new BigDecimal("150.00"), LocalDateTime.now().minusDays(38));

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
        Cliente cliente = criarCliente(1L, "Carlos", new BigDecimal("100.00"), true);
        Pageable pageable = PageRequest.of(0, 10);

        when(clienteRepository.findByAtivoTrueAndSaldoDevedorGreaterThanAndNomeNot(BigDecimal.ZERO, "Não Identificado", pageable))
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
        Cliente cliente = criarCliente(1L, "Ana", new BigDecimal("100.00"), true);
        Pageable pageable = PageRequest.of(0, 10);

        when(clienteRepository.findByAtivoTrueAndSaldoDevedorGreaterThanAndNomeNot(BigDecimal.ZERO, "Não Identificado", pageable))
                .thenReturn(new PageImpl<>(List.of(cliente), pageable, 1));

        Venda vRecente = criarVendaFiado(cliente, new BigDecimal("40.00"), LocalDateTime.now().minusDays(10));
        Venda vAntiga = criarVendaFiado(cliente, new BigDecimal("70.00"), LocalDateTime.now().minusDays(40));

        when(vendaRepository.findVendasFiadoFinalizadasPorClientes(
                List.of(1L), FormaPagamento.FIADO, StatusVenda.FINALIZADA))
                .thenReturn(List.of(vRecente, vAntiga));

        when(lembreteRepository.buscarUltimosEnviosPorClientes(List.of(1L), StatusLembrete.ENVIADO))
                .thenReturn(Collections.emptyList());

        Page<ClienteElegivelLembreteDTO> resultado = service.listarElegiveis(pageable);

        assertTrue(resultado.getContent().get(0).inadimplente());
        assertEquals(10, resultado.getContent().get(0).diasEmAtraso());
    }

    @Test
    void deveRetornarPaginaVaziaSemDispararQueriesEmLote() {
        Pageable pageable = PageRequest.of(0, 10);
        when(clienteRepository.findByAtivoTrueAndSaldoDevedorGreaterThanAndNomeNot(BigDecimal.ZERO, "Não Identificado", pageable))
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

    @Test
    void deveDispararImediatoComSucessoESnapshotCongelado() {
        Cliente cliente = criarCliente(1L, "Cliente Teste", new BigDecimal("150.00"), true);
        Funcionario func = new Funcionario();
        func.setNome("Operador");
        func.setAtivo(true);

        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(funcionarioRepository.findByUsername("admin")).thenReturn(Optional.of(func));
        when(vendaRepository.findVendasFiadoFinalizadasPorClientes(List.of(1L), FormaPagamento.FIADO, StatusVenda.FINALIZADA))
                .thenReturn(List.of(criarVendaFiado(cliente, new BigDecimal("150.00"), LocalDateTime.now().minusDays(35))));
        when(lembreteRepository.save(any(Lembrete.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LembreteRequestDTO dto = new LembreteRequestDTO(1L, CanalLembrete.WHATSAPP, "   Mensagem de teste   ");
        Lembrete salvo = service.dispararImediato(dto, "admin");

        assertEquals(StatusLembrete.ENVIADO, salvo.getStatus());
        assertNotNull(salvo.getDataEnvio());
        assertEquals(0, new BigDecimal("150.00").compareTo(salvo.getValorCobrado()));
        assertEquals(5, salvo.getDiasEmAtrasoSnapshot()); // 35 - 30 = 5
        assertEquals("Mensagem de teste", salvo.getMensagem());
        assertEquals(func, salvo.getFuncionario());
    }

    @Test
    void deveSalvarPendenteComSucessoESnapshotCongelado() {
        Cliente cliente = criarCliente(1L, "Cliente Teste", new BigDecimal("100.00"), true);
        Funcionario func = new Funcionario();
        func.setAtivo(true);

        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(funcionarioRepository.findByUsername("caixa")).thenReturn(Optional.of(func));
        when(vendaRepository.findVendasFiadoFinalizadasPorClientes(List.of(1L), FormaPagamento.FIADO, StatusVenda.FINALIZADA))
                .thenReturn(Collections.emptyList());
        when(lembreteRepository.save(any(Lembrete.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LembreteRequestDTO dto = new LembreteRequestDTO(1L, CanalLembrete.TELEFONE, "Pendente");
        Lembrete salvo = service.salvarPendente(dto, "caixa");

        assertEquals(StatusLembrete.PENDENTE, salvo.getStatus());
        assertNull(salvo.getDataEnvio());
        assertEquals(0, new BigDecimal("100.00").compareTo(salvo.getValorCobrado()));
        assertEquals(0, salvo.getDiasEmAtrasoSnapshot());
    }

    @Test
    void deveBloquearCriacaoQuandoClienteInativoOuNaoIdentificadoOuSemSaldoOuFuncionarioInvalido() {
        Cliente inativo = criarCliente(1L, "Inativo", new BigDecimal("100.00"), false);
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(inativo));
        LembreteRequestDTO dto = new LembreteRequestDTO(1L, CanalLembrete.WHATSAPP, "Msg");

        assertThrows(RegraNegocioException.class, () -> service.salvarPendente(dto, "admin"));

        Cliente naoId = criarCliente(2L, "Não Identificado", new BigDecimal("100.00"), true);
        when(clienteRepository.findById(2L)).thenReturn(Optional.of(naoId));
        LembreteRequestDTO dto2 = new LembreteRequestDTO(2L, CanalLembrete.WHATSAPP, "Msg");
        assertThrows(RegraNegocioException.class, () -> service.salvarPendente(dto2, "admin"));

        Cliente semSaldo = criarCliente(3L, "Sem Saldo", BigDecimal.ZERO, true);
        when(clienteRepository.findById(3L)).thenReturn(Optional.of(semSaldo));
        LembreteRequestDTO dto3 = new LembreteRequestDTO(3L, CanalLembrete.WHATSAPP, "Msg");
        assertThrows(RegraNegocioException.class, () -> service.salvarPendente(dto3, "admin"));

        Cliente valido = criarCliente(4L, "Valido", new BigDecimal("50.00"), true);
        when(clienteRepository.findById(4L)).thenReturn(Optional.of(valido));
        when(funcionarioRepository.findByUsername("inexistente")).thenReturn(Optional.empty());
        LembreteRequestDTO dto4 = new LembreteRequestDTO(4L, CanalLembrete.WHATSAPP, "Msg");
        assertThrows(RegraNegocioException.class, () -> service.salvarPendente(dto4, "inexistente"));

        Funcionario funcInativo = new Funcionario();
        funcInativo.setAtivo(false);
        when(funcionarioRepository.findByUsername("funcInativo")).thenReturn(Optional.of(funcInativo));
        assertThrows(RegraNegocioException.class, () -> service.salvarPendente(dto4, "funcInativo"));

        when(clienteRepository.findById(999L)).thenReturn(Optional.empty());
        LembreteRequestDTO dto5 = new LembreteRequestDTO(999L, CanalLembrete.WHATSAPP, "Msg");
        assertThrows(RecursoNaoEncontradoException.class, () -> service.dispararImediato(dto5, "admin"));
    }

    @Test
    void deveDispararPendenteComSucessoPreservandoSnapshotEBloquearSeQuitado() {
        Cliente cliente = criarCliente(1L, "Cliente", new BigDecimal("50.00"), true);
        Lembrete lembrete = new Lembrete();
        ReflectionTestUtils.setField(lembrete, "id", 10L);
        lembrete.setCliente(cliente);
        lembrete.setStatus(StatusLembrete.PENDENTE);
        lembrete.setValorCobrado(new BigDecimal("80.00"));
        lembrete.setDiasEmAtrasoSnapshot(10);

        when(lembreteRepository.findByIdComRelacionamentos(10L)).thenReturn(Optional.of(lembrete));
        when(lembreteRepository.save(any(Lembrete.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Lembrete disparado = service.dispararPendente(10L);

        assertEquals(StatusLembrete.ENVIADO, disparado.getStatus());
        assertNotNull(disparado.getDataEnvio());
        assertEquals(0, new BigDecimal("80.00").compareTo(disparado.getValorCobrado()));
        assertEquals(10, disparado.getDiasEmAtrasoSnapshot());

        Cliente clienteQuitado = criarCliente(2L, "Quitado", BigDecimal.ZERO, true);
        Lembrete pendenteQuitado = new Lembrete();
        ReflectionTestUtils.setField(pendenteQuitado, "id", 11L);
        pendenteQuitado.setCliente(clienteQuitado);
        pendenteQuitado.setStatus(StatusLembrete.PENDENTE);
        when(lembreteRepository.findByIdComRelacionamentos(11L)).thenReturn(Optional.of(pendenteQuitado));
        assertThrows(RegraNegocioException.class, () -> service.dispararPendente(11L));
    }

    @Test
    void deveCancelarPendenteComSucessoEBloquearSeNaoPendente() {
        Lembrete lembrete = new Lembrete();
        ReflectionTestUtils.setField(lembrete, "id", 20L);
        lembrete.setStatus(StatusLembrete.PENDENTE);

        when(lembreteRepository.findByIdComRelacionamentos(20L)).thenReturn(Optional.of(lembrete));
        when(lembreteRepository.save(any(Lembrete.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Lembrete cancelado = service.cancelar(20L);
        assertEquals(StatusLembrete.CANCELADO, cancelado.getStatus());

        Lembrete enviado = new Lembrete();
        ReflectionTestUtils.setField(enviado, "id", 21L);
        enviado.setStatus(StatusLembrete.ENVIADO);
        when(lembreteRepository.findByIdComRelacionamentos(21L)).thenReturn(Optional.of(enviado));
        assertThrows(RegraNegocioException.class, () -> service.cancelar(21L));
    }

    private Cliente criarCliente(Long id, String nome, BigDecimal saldo, boolean ativo) {
        Cliente c = new Cliente();
        ReflectionTestUtils.setField(c, "id", id);
        c.setNome(nome);
        c.setTelefone("77999998888");
        c.setAtivo(ativo);
        c.setSaldoDevedor(saldo);
        return c;
    }

    private Venda criarVendaFiado(Cliente cliente, BigDecimal valor, LocalDateTime dataHora) {
        Venda v = new Venda();
        v.setCliente(cliente);
        v.setValorTotal(valor);
        v.setDataHora(dataHora);
        v.setFormaPagamento(FormaPagamento.FIADO);
        v.setStatusVenda(StatusVenda.FINALIZADA);
        return v;
    }
}
