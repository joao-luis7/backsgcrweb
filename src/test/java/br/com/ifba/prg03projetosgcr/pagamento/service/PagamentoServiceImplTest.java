package br.com.ifba.prg03projetosgcr.pagamento.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import br.com.ifba.prg03projetosgcr.cliente.entity.Cliente;
import br.com.ifba.prg03projetosgcr.cliente.service.ClienteService;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.RegraNegocioException;
import br.com.ifba.prg03projetosgcr.pagamento.entity.FormaPagamento;
import br.com.ifba.prg03projetosgcr.pagamento.entity.Pagamento;
import br.com.ifba.prg03projetosgcr.pagamento.repository.PagamentoRepository;
import br.com.ifba.prg03projetosgcr.util.ValidatorUtil;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class PagamentoServiceImplTest {

    @Mock
    private PagamentoRepository pagamentoRepository;
    @Mock
    private ClienteService clienteService;
    @Mock
    private EntityManager entityManager;
    @Spy
    private ValidatorUtil validatorUtil = new ValidatorUtil();

    @InjectMocks
    private PagamentoServiceImpl service;

    @Test
    void deveAbaterPagamentoParcialEmCentavosComPrecisaoExata() {
        // Cliente deve 70.33 + 49.67 = 120.00 e paga 100.00 -> saldo final exato de 20.00
        Cliente cliente = criarCliente(1L, new BigDecimal("120.00"));
        Pagamento pagamento = new Pagamento();
        pagamento.setCliente(cliente);
        pagamento.setFormaPagamento(FormaPagamento.PIX);
        pagamento.setValorTotal(new BigDecimal("100.00"));

        when(clienteService.findById(1L)).thenReturn(cliente);
        when(pagamentoRepository.save(any(Pagamento.class))).thenAnswer(inv -> inv.getArgument(0));

        service.registrarPagamento(pagamento);

        assertEquals(0, new BigDecimal("20.00").compareTo(cliente.getSaldoDevedor()));
    }

    @Test
    void deveRecusarPagamentoMaiorQueSaldoDevedor() {
        Cliente cliente = criarCliente(1L, new BigDecimal("20.00"));
        Pagamento pagamento = new Pagamento();
        pagamento.setCliente(cliente);
        pagamento.setFormaPagamento(FormaPagamento.DINHEIRO);
        pagamento.setValorTotal(new BigDecimal("20.01"));

        when(clienteService.findById(1L)).thenReturn(cliente);

        assertThrows(RegraNegocioException.class, () -> service.registrarPagamento(pagamento));
    }

    @Test
    void deveRestaurarSaldoExatoAoExcluirERecalcularAoAtualizarPagamento() {
        Cliente cliente = criarCliente(1L, new BigDecimal("20.00"));
        Pagamento antigo = new Pagamento();
        ReflectionTestUtils.setField(antigo, "id", 5L);
        antigo.setCliente(cliente);
        antigo.setFormaPagamento(FormaPagamento.PIX);
        antigo.setValorTotal(new BigDecimal("100.00"));

        Pagamento atualizado = new Pagamento();
        ReflectionTestUtils.setField(atualizado, "id", 5L);
        atualizado.setCliente(cliente);
        atualizado.setFormaPagamento(FormaPagamento.CARTAO);
        atualizado.setValorTotal(new BigDecimal("70.33"));

        when(pagamentoRepository.findByIdComCliente(5L)).thenReturn(Optional.of(antigo));
        when(clienteService.findById(1L)).thenReturn(cliente);
        when(pagamentoRepository.save(any(Pagamento.class))).thenAnswer(inv -> inv.getArgument(0));

        service.update(atualizado);

        assertEquals(0, new BigDecimal("49.67").compareTo(cliente.getSaldoDevedor()));

        antigo.setValorTotal(new BigDecimal("49.67"));
        service.delete(5L);
        assertEquals(0, new BigDecimal("99.34").compareTo(cliente.getSaldoDevedor()));
    }

    private Cliente criarCliente(Long id, BigDecimal saldo) {
        Cliente c = new Cliente();
        ReflectionTestUtils.setField(c, "id", id);
        c.setNome("Cliente Teste");
        c.setAtivo(true);
        c.setSaldoDevedor(saldo);
        return c;
    }
}
