package br.com.ifba.prg03projetosgcr.venda.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.ifba.prg03projetosgcr.cliente.entity.Cliente;
import br.com.ifba.prg03projetosgcr.cliente.service.ClienteService;
import br.com.ifba.prg03projetosgcr.pagamento.entity.FormaPagamento;
import br.com.ifba.prg03projetosgcr.produto.entity.Produto;
import br.com.ifba.prg03projetosgcr.produto.service.ProdutoService;
import br.com.ifba.prg03projetosgcr.util.ValidatorUtil;
import br.com.ifba.prg03projetosgcr.venda.entity.ItemVenda;
import br.com.ifba.prg03projetosgcr.venda.entity.Venda;
import br.com.ifba.prg03projetosgcr.venda.entity.enums.StatusVenda;
import br.com.ifba.prg03projetosgcr.venda.repository.VendaRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class VendaServiceImplTest {

    @Mock
    private VendaRepository vendaRepository;
    @Mock
    private ProdutoService produtoService;
    @Mock
    private ClienteService clienteService;
    @Spy
    private ValidatorUtil validatorUtil = new ValidatorUtil();

    @InjectMocks
    private VendaServiceImpl service;

    @Test
    void deveCalcularTotalComPrecisaoDeCentavosSemErroBinario() {
        Cliente cliente = criarCliente(1L, "Maria", new BigDecimal("10.00"));
        Produto p1 = criarProduto(10L, "Bala", new BigDecimal("0.10"), 10);
        Produto p2 = criarProduto(11L, "Chiclete", new BigDecimal("0.20"), 10);

        ItemVenda item1 = new ItemVenda();
        item1.setProduto(p1);
        item1.setQuantidade(1);

        ItemVenda item2 = new ItemVenda();
        item2.setProduto(p2);
        item2.setQuantidade(1);

        Venda venda = new Venda();
        venda.setCliente(cliente);
        venda.setFormaPagamento(FormaPagamento.FIADO);
        venda.setItens(List.of(item1, item2));

        when(clienteService.findById(1L)).thenReturn(cliente);
        when(produtoService.findById(10L)).thenReturn(p1);
        when(produtoService.findById(11L)).thenReturn(p2);
        when(vendaRepository.save(any(Venda.class))).thenAnswer(inv -> inv.getArgument(0));

        Venda salva = service.realizarVenda(venda);

        assertEquals(new BigDecimal("0.30"), salva.getValorTotal());
        assertEquals(new BigDecimal("10.30"), cliente.getSaldoDevedor());
        assertEquals(StatusVenda.FINALIZADA, salva.getStatusVenda());
    }

    @Test
    void deveEstornarSaldoFiadoNoCancelamentoSemGerarSaldoNegativo() {
        Cliente cliente = criarCliente(1L, "Maria", new BigDecimal("30.00"));
        Produto produto = criarProduto(10L, "Arroz", new BigDecimal("25.00"), 5);

        ItemVenda item = new ItemVenda();
        item.setProduto(produto);
        item.setQuantidade(2);
        item.setPrecoUnitario(new BigDecimal("25.00"));
        item.setSubtotal(new BigDecimal("50.00"));

        Venda venda = new Venda();
        ReflectionTestUtils.setField(venda, "id", 100L);
        venda.setCliente(cliente);
        venda.setFormaPagamento(FormaPagamento.FIADO);
        venda.setStatusVenda(StatusVenda.FINALIZADA);
        venda.setValorTotal(new BigDecimal("50.00"));
        venda.setItens(List.of(item));

        when(vendaRepository.findByIdComItens(100L)).thenReturn(Optional.of(venda));
        when(vendaRepository.save(any(Venda.class))).thenAnswer(inv -> inv.getArgument(0));

        service.cancelarVenda(100L);

        verify(clienteService).atualizarSaldo(
                eq(1L),
                argThat(v -> v != null && v.compareTo(BigDecimal.ZERO) == 0)
        );
        assertEquals(7, produto.getQuantidadeEstoque());
        assertEquals(StatusVenda.CANCELADA, venda.getStatusVenda());
    }

    @Test
    void deveEstornarSaldoFiadoExatoNoCancelamentoSemErroDeEscala() {
        Cliente cliente = criarCliente(1L, "Maria", new BigDecimal("50.00"));
        Produto produto = criarProduto(10L, "Arroz", new BigDecimal("25.00"), 5);

        ItemVenda item = new ItemVenda();
        item.setProduto(produto);
        item.setQuantidade(2);
        item.setPrecoUnitario(new BigDecimal("25.00"));
        item.setSubtotal(new BigDecimal("50.00"));

        Venda venda = new Venda();
        ReflectionTestUtils.setField(venda, "id", 101L);
        venda.setCliente(cliente);
        venda.setFormaPagamento(FormaPagamento.FIADO);
        venda.setStatusVenda(StatusVenda.FINALIZADA);
        venda.setValorTotal(new BigDecimal("50.00"));
        venda.setItens(List.of(item));

        when(vendaRepository.findByIdComItens(101L)).thenReturn(Optional.of(venda));
        when(vendaRepository.save(any(Venda.class))).thenAnswer(inv -> inv.getArgument(0));

        service.cancelarVenda(101L);

        verify(clienteService).atualizarSaldo(
                eq(1L),
                argThat(v -> v != null && v.compareTo(BigDecimal.ZERO) == 0)
        );
        assertEquals(7, produto.getQuantidadeEstoque());
        assertEquals(StatusVenda.CANCELADA, venda.getStatusVenda());
    }

    @Test
    void findByClienteIdDeveRetornarVendasDoClienteOrdenadas() {
        Cliente cliente = criarCliente(1L, "Maria", BigDecimal.ZERO);
        Venda venda = new Venda();
        ReflectionTestUtils.setField(venda, "id", 200L);
        venda.setCliente(cliente);
        venda.setValorTotal(new BigDecimal("25.00"));

        when(vendaRepository.findByClienteIdOrderByDataHoraDesc(1L)).thenReturn(List.of(venda));

        List<Venda> resultado = service.findByClienteId(1L);

        assertEquals(1, resultado.size());
        assertEquals(200L, resultado.get(0).getId());
        verify(vendaRepository).findByClienteIdOrderByDataHoraDesc(1L);
    }

    private Cliente criarCliente(Long id, String nome, BigDecimal saldo) {
        Cliente c = new Cliente();
        ReflectionTestUtils.setField(c, "id", id);
        c.setNome(nome);
        c.setAtivo(true);
        c.setSaldoDevedor(saldo);
        return c;
    }

    private Produto criarProduto(Long id, String nome, BigDecimal preco, int estoque) {
        Produto p = new Produto();
        ReflectionTestUtils.setField(p, "id", id);
        p.setNome(nome);
        p.setPrecoUnidade(preco);
        p.setQuantidadeEstoque(estoque);
        p.setAtivo(true);
        return p;
    }
}
