package br.com.ifba.prg03projetosgcr.infrastructure.mapper;

import br.com.ifba.prg03projetosgcr.categoria.dto.CategoriaRequestDTO;
import br.com.ifba.prg03projetosgcr.categoria.entity.Categoria;
import br.com.ifba.prg03projetosgcr.cliente.dto.ClienteRequestDTO;
import br.com.ifba.prg03projetosgcr.cliente.dto.EnderecoRequestDTO;
import br.com.ifba.prg03projetosgcr.cliente.entity.Cliente;
import br.com.ifba.prg03projetosgcr.produto.dto.ProdutoRequestDTO;
import br.com.ifba.prg03projetosgcr.produto.entity.Produto;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ObjectMapperUtilTest {

    private final ObjectMapperUtil objectMapperUtil = new ObjectMapperUtil();

    @Test
    void deveMapearRecordSimplesParaEntidadeSemPreencherId() {
        CategoriaRequestDTO dto = new CategoriaRequestDTO("Bebidas", "Refrigerantes", true);

        Categoria entidade = objectMapperUtil.map(dto, Categoria.class);

        assertNotNull(entidade);
        assertNull(entidade.getId());
        assertEquals("Bebidas", entidade.getNome());
        assertEquals("Refrigerantes", entidade.getDescricao());
        assertEquals(true, entidade.isAtivo());
    }

    @Test
    void deveIgnorarCategoriaIdEmModoStrictSemCorromperIdDoProduto() {
        ProdutoRequestDTO dto = new ProdutoRequestDTO(
                "Arroz 5kg", "Tipo 1", new BigDecimal("28.90"), new BigDecimal("20.00"), 15, true, 99L
        );

        Produto produto = objectMapperUtil.map(dto, Produto.class);

        assertNull(produto.getId(), "MatchingStrategies.STRICT nunca deve mapear categoriaId para Produto.id");
        assertNull(produto.getCategoria());
        assertEquals("Arroz 5kg", produto.getNome());
        assertEquals(new BigDecimal("28.90"), produto.getPrecoUnidade());
        assertEquals(15, produto.getQuantidadeEstoque());
    }

    @Test
    void deveMapearRecordAninhadoDeClienteEEnderecoSemAlterarSaldoDevedor() {
        EnderecoRequestDTO endDto = new EnderecoRequestDTO("Centro", "Rua A", "10", "Praça");
        ClienteRequestDTO dto = new ClienteRequestDTO("João", "77999887766", true, endDto);

        Cliente cliente = objectMapperUtil.map(dto, Cliente.class);

        assertNull(cliente.getId());
        assertEquals(BigDecimal.ZERO, cliente.getSaldoDevedor());
        assertNotNull(cliente.getEndereco());
        assertEquals("Centro", cliente.getEndereco().getBairro());
        assertEquals("10", cliente.getEndereco().getNumero());
    }

    @Test
    void deveMapearColecaoComMapAll() {
        List<CategoriaRequestDTO> dtos = List.of(
                new CategoriaRequestDTO("Laticínios", "Leites e queijos", true),
                new CategoriaRequestDTO("Padaria", "Pães", true)
        );

        List<Categoria> entidades = objectMapperUtil.mapAll(dtos, Categoria.class);

        assertEquals(2, entidades.size());
        assertEquals("Laticínios", entidades.get(0).getNome());
        assertEquals("Padaria", entidades.get(1).getNome());
    }
}
