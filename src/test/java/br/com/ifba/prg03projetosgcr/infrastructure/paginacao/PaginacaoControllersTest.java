package br.com.ifba.prg03projetosgcr.infrastructure.paginacao;

import br.com.ifba.prg03projetosgcr.categoria.entity.Categoria;
import br.com.ifba.prg03projetosgcr.categoria.service.CategoriaService;
import br.com.ifba.prg03projetosgcr.cliente.controller.ClienteController;
import br.com.ifba.prg03projetosgcr.cliente.dto.ClienteResponseDTO;
import br.com.ifba.prg03projetosgcr.cliente.entity.Cliente;
import br.com.ifba.prg03projetosgcr.cliente.entity.Endereco;
import br.com.ifba.prg03projetosgcr.cliente.repository.ClienteRepository;
import br.com.ifba.prg03projetosgcr.cliente.service.ClienteService;
import br.com.ifba.prg03projetosgcr.cliente.service.ClienteServiceImpl;
import br.com.ifba.prg03projetosgcr.infrastructure.mapper.ObjectMapperUtil;
import br.com.ifba.prg03projetosgcr.pagamento.controller.PagamentoController;
import br.com.ifba.prg03projetosgcr.pagamento.dto.PagamentoResponseDTO;
import br.com.ifba.prg03projetosgcr.pagamento.entity.FormaPagamento;
import br.com.ifba.prg03projetosgcr.pagamento.entity.Pagamento;
import br.com.ifba.prg03projetosgcr.pagamento.service.PagamentoService;
import br.com.ifba.prg03projetosgcr.produto.controller.ProdutoController;
import br.com.ifba.prg03projetosgcr.produto.dto.ProdutoResponseDTO;
import br.com.ifba.prg03projetosgcr.produto.entity.Produto;
import br.com.ifba.prg03projetosgcr.produto.repository.ProdutoRepository;
import br.com.ifba.prg03projetosgcr.produto.service.ProdutoService;
import br.com.ifba.prg03projetosgcr.produto.service.ProdutoServiceImpl;
import br.com.ifba.prg03projetosgcr.util.ValidatorUtil;
import br.com.ifba.prg03projetosgcr.venda.controller.VendaController;
import br.com.ifba.prg03projetosgcr.venda.dto.VendaResponseDTO;
import br.com.ifba.prg03projetosgcr.venda.entity.Venda;
import br.com.ifba.prg03projetosgcr.venda.entity.enums.StatusVenda;
import br.com.ifba.prg03projetosgcr.venda.mapper.VendaMapper;
import br.com.ifba.prg03projetosgcr.venda.service.VendaService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PaginacaoControllersTest {

    @Test
    void clienteControllerDeveRetornarPaginaDeClienteResponseDto() {
        ClienteService clienteService = mock(ClienteService.class);
        ObjectMapperUtil mapper = new ObjectMapperUtil();
        ClienteController controller = new ClienteController(clienteService, mapper);

        Endereco endereco = new Endereco("Centro", "Rua A", "10", "Praça");
        Cliente cliente = new Cliente("Maria Silva", "77999887766", true, new BigDecimal("50.00"), endereco);
        ReflectionTestUtils.setField(cliente, "id", 1L);

        Pageable pageable = PageRequest.of(0, 3);
        Page<Cliente> page = new PageImpl<>(List.of(cliente), pageable, 7);
        when(clienteService.findAll(pageable)).thenReturn(page);

        ResponseEntity<Page<ClienteResponseDTO>> response = controller.findAll(pageable);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Page<ClienteResponseDTO> body = response.getBody();
        assertNotNull(body);
        assertEquals(1, body.getContent().size());
        assertEquals(7, body.getTotalElements());
        assertEquals(3, body.getTotalPages());
        assertEquals(0, body.getNumber());
        assertEquals(3, body.getSize());
        assertEquals("Maria Silva", body.getContent().get(0).nome());
        assertEquals("Centro", body.getContent().get(0).endereco().bairro());
        verify(clienteService).findAll(pageable);
    }

    @Test
    void clienteServiceImplDeveDelegarFindAllPaginadoParaFindByAtivoTrue() {
        ClienteRepository repository = mock(ClienteRepository.class);
        ClienteServiceImpl service = new ClienteServiceImpl(repository, new ValidatorUtil());
        Pageable pageable = PageRequest.of(0, 3);
        Page<Cliente> esperada = new PageImpl<>(List.of(), pageable, 0);

        when(repository.findByAtivoTrue(pageable)).thenReturn(esperada);

        Page<Cliente> resultado = service.findAll(pageable);

        assertEquals(esperada, resultado);
        verify(repository).findByAtivoTrue(pageable);
    }

    @Test
    void produtoControllerDeveRetornarPaginaDeProdutoResponseDtoComCategoria() {
        ProdutoService produtoService = mock(ProdutoService.class);
        CategoriaService categoriaService = mock(CategoriaService.class);
        ProdutoController controller = new ProdutoController(produtoService, categoriaService, new ObjectMapperUtil());

        Categoria categoria = new Categoria();
        ReflectionTestUtils.setField(categoria, "id", 10L);
        categoria.setNome("Bebidas");

        Produto produto = new Produto();
        ReflectionTestUtils.setField(produto, "id", 2L);
        produto.setNome("Suco Natural");
        produto.setDescricao("1 Litro");
        produto.setPrecoUnidade(new BigDecimal("12.50"));
        produto.setPrecoCusto(new BigDecimal("7.00"));
        produto.setQuantidadeEstoque(20);
        produto.setAtivo(true);
        produto.setCategoria(categoria);

        Pageable pageable = PageRequest.of(0, 3);
        Page<Produto> page = new PageImpl<>(List.of(produto), pageable, 4);
        when(produtoService.findAll(pageable)).thenReturn(page);

        ResponseEntity<Page<ProdutoResponseDTO>> response = controller.findAll(pageable);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Page<ProdutoResponseDTO> body = response.getBody();
        assertNotNull(body);
        assertEquals(1, body.getContent().size());
        assertEquals(4, body.getTotalElements());
        assertEquals(2, body.getTotalPages());
        assertEquals(10L, body.getContent().get(0).categoriaId());
        assertEquals("Bebidas", body.getContent().get(0).categoriaNome());
        verify(produtoService).findAll(pageable);
    }

    @Test
    void produtoServiceImplFindByNomeVazioDeveDelegarParaFindAllDoRepositorio() {
        ProdutoRepository repository = mock(ProdutoRepository.class);
        ProdutoServiceImpl service = new ProdutoServiceImpl(repository, new ValidatorUtil());
        Produto produto = new Produto();
        produto.setNome("Café");

        when(repository.findAll()).thenReturn(List.of(produto));

        List<Produto> resultado = service.findByNome("   ");

        assertEquals(1, resultado.size());
        verify(repository).findAll();
    }

    @Test
    void vendaControllerDeveRetornarPaginaDeVendaResponseDtoSemCarregarItens() {
        VendaService vendaService = mock(VendaService.class);
        VendaMapper vendaMapper = mock(VendaMapper.class);
        VendaController controller = new VendaController(vendaService, vendaMapper);

        Cliente cliente = new Cliente();
        ReflectionTestUtils.setField(cliente, "id", 5L);
        cliente.setNome("João Cliente");

        Venda venda = new Venda();
        ReflectionTestUtils.setField(venda, "id", 100L);
        venda.setDataHora(LocalDateTime.of(2026, 12, 7, 10, 0));
        venda.setValorTotal(new BigDecimal("89.90"));
        venda.setCliente(cliente);
        venda.setStatusVenda(StatusVenda.FINALIZADA);
        venda.setFormaPagamento(FormaPagamento.PIX);

        Pageable pageable = PageRequest.of(0, 3);
        Page<Venda> page = new PageImpl<>(List.of(venda), pageable, 1);
        when(vendaService.findAll(pageable)).thenReturn(page);

        ResponseEntity<Page<VendaResponseDTO>> response = controller.findAll(pageable);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Page<VendaResponseDTO> body = response.getBody();
        assertNotNull(body);
        assertEquals(1, body.getContent().size());
        assertEquals(5L, body.getContent().get(0).clienteId());
        assertEquals("João Cliente", body.getContent().get(0).clienteNome());
        assertTrue(body.getContent().get(0).itens().isEmpty());
        verify(vendaService).findAll(pageable);
    }

    @Test
    void pagamentoControllerDeveRetornarPaginaDePagamentoResponseDtoComCliente() {
        PagamentoService pagamentoService = mock(PagamentoService.class);
        ClienteService clienteService = mock(ClienteService.class);
        PagamentoController controller = new PagamentoController(
                pagamentoService, clienteService, new ObjectMapperUtil()
        );

        Cliente cliente = new Cliente();
        ReflectionTestUtils.setField(cliente, "id", 8L);
        cliente.setNome("Ana Paula");
        cliente.setSaldoDevedor(new BigDecimal("120.00"));

        Pagamento pagamento = new Pagamento();
        ReflectionTestUtils.setField(pagamento, "id", 200L);
        pagamento.setDataHora(LocalDateTime.of(2026, 12, 7, 11, 30));
        pagamento.setValorTotal(new BigDecimal("40.00"));
        pagamento.setFormaPagamento(FormaPagamento.DINHEIRO);
        pagamento.setCliente(cliente);

        Pageable pageable = PageRequest.of(0, 3);
        Page<Pagamento> page = new PageImpl<>(List.of(pagamento), pageable, 1);
        when(pagamentoService.findAll(pageable)).thenReturn(page);

        ResponseEntity<Page<PagamentoResponseDTO>> response = controller.findAll(pageable);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Page<PagamentoResponseDTO> body = response.getBody();
        assertNotNull(body);
        assertEquals(1, body.getContent().size());
        assertEquals(8L, body.getContent().get(0).clienteId());
        assertEquals("Ana Paula", body.getContent().get(0).clienteNome());
        assertEquals(new BigDecimal("120.00"), body.getContent().get(0).clienteSaldoDevedorAtual());
        verify(pagamentoService).findAll(pageable);
    }
}
