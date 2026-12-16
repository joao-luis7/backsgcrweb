package br.com.ifba.prg03projetosgcr.infrastructure.validation;

import br.com.ifba.prg03projetosgcr.categoria.dto.CategoriaRequestDTO;
import br.com.ifba.prg03projetosgcr.cliente.dto.ClienteRequestDTO;
import br.com.ifba.prg03projetosgcr.cliente.dto.EnderecoRequestDTO;
import br.com.ifba.prg03projetosgcr.funcionario.dto.FuncionarioRequestDTO;
import br.com.ifba.prg03projetosgcr.funcionario.dto.FuncionarioUpdateRequestDTO;
import br.com.ifba.prg03projetosgcr.funcionario.dto.LoginRequestDTO;
import br.com.ifba.prg03projetosgcr.funcionario.entity.enums.PerfilAcesso;
import br.com.ifba.prg03projetosgcr.pagamento.dto.PagamentoRequestDTO;
import br.com.ifba.prg03projetosgcr.pagamento.dto.PagamentoUpdateRequestDTO;
import br.com.ifba.prg03projetosgcr.pagamento.entity.FormaPagamento;
import br.com.ifba.prg03projetosgcr.produto.dto.ProdutoRequestDTO;
import br.com.ifba.prg03projetosgcr.venda.dto.ItemVendaRequestDTO;
import br.com.ifba.prg03projetosgcr.venda.dto.VendaRequestDTO;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequestDtoBeanValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        if (validatorFactory != null) {
            validatorFactory.close();
        }
    }

    private static <T> Set<String> camposComErro(Set<ConstraintViolation<T>> violations) {
        return violations.stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }

    @Test
    void categoriaRequestDtoDeveRejeitarNomeEmBrancoOuComUmCaractere() {
        assertTrue(validator.validate(new CategoriaRequestDTO("Bebidas", "Sucos", true)).isEmpty());

        Set<String> errosCurto = camposComErro(validator.validate(new CategoriaRequestDTO("A", null, true)));
        assertTrue(errosCurto.contains("nome"));

        Set<String> errosBranco = camposComErro(validator.validate(new CategoriaRequestDTO("   ", null, true)));
        assertTrue(errosBranco.contains("nome"));
    }

    @Test
    void clienteEEnderecoRequestDtoDevemValidarTelefoneECascataDeEndereco() {
        EnderecoRequestDTO enderecoValido = new EnderecoRequestDTO("Centro", "Rua A", "5", null);
        ClienteRequestDTO clienteValido = new ClienteRequestDTO("Maria Silva", "(77) 99988-7766", true, enderecoValido);
        assertTrue(validator.validate(clienteValido).isEmpty());

        EnderecoRequestDTO enderecoInvalido = new EnderecoRequestDTO(" ", "X", "", null);
        ClienteRequestDTO clienteInvalido = new ClienteRequestDTO(
                "M",
                "12345",
                true,
                enderecoInvalido
        );

        Set<String> campos = camposComErro(validator.validate(clienteInvalido));
        assertTrue(campos.contains("nome"));
        assertTrue(campos.contains("telefone"));
        assertTrue(campos.contains("endereco.bairro"));
        assertTrue(campos.contains("endereco.rua"));
        assertTrue(campos.contains("endereco.numero"));
    }

    @Test
    void produtoRequestDtoDeveRejeitarWrappersNulosECategoriaIdNaoPositivo() {
        ProdutoRequestDTO valido = new ProdutoRequestDTO(
                "Arroz 5kg", "Tipo 1", new BigDecimal("25.00"), new BigDecimal("18.00"), 0, true, 1L);
        assertTrue(validator.validate(valido).isEmpty());

        ProdutoRequestDTO tresCasas = new ProdutoRequestDTO(
                "Arroz 5kg", "Tipo 1", new BigDecimal("10.999"), new BigDecimal("5.00"), 1, true, 1L);
        assertTrue(camposComErro(validator.validate(tresCasas)).contains("precoUnidade"));

        ProdutoRequestDTO comNulos = new ProdutoRequestDTO("Arroz 5kg", null, null, null, null, true, 0L);
        Set<String> campos = camposComErro(validator.validate(comNulos));
        assertTrue(campos.contains("precoUnidade"));
        assertTrue(campos.contains("precoCusto"));
        assertTrue(campos.contains("quantidadeEstoque"));
        assertTrue(campos.contains("categoriaId"));
    }

    @Test
    void funcionarioDtosDevemValidarUsernameSemEspacoESenhaOpcionalSeguraNoUpdate() {
        FuncionarioRequestDTO cadastroValido = new FuncionarioRequestDTO(
                "João Caixa", "joao.caixa", "1234", PerfilAcesso.CAIXA, true
        );
        assertTrue(validator.validate(cadastroValido).isEmpty());

        FuncionarioRequestDTO cadastroInvalido = new FuncionarioRequestDTO(
                "J", "joao caixa", "123", null, true
        );
        Set<String> errosCadastro = camposComErro(validator.validate(cadastroInvalido));
        assertTrue(errosCadastro.contains("nome"));
        assertTrue(errosCadastro.contains("username"));
        assertTrue(errosCadastro.contains("senha"));
        assertTrue(errosCadastro.contains("perfil"));

        // Update com senha nula ou vazia deve ser aceito (preserva senha atual)
        assertTrue(validator.validate(new FuncionarioUpdateRequestDTO(
                "João Caixa", "joao.caixa", null, PerfilAcesso.CAIXA, true)).isEmpty());
        assertTrue(validator.validate(new FuncionarioUpdateRequestDTO(
                "João Caixa", "joao.caixa", "", PerfilAcesso.CAIXA, true)).isEmpty());

        // Update com senha curta (< 4) ou só espaços deve ser rejeitado
        assertFalse(validator.validate(new FuncionarioUpdateRequestDTO(
                "João Caixa", "joao.caixa", "123", PerfilAcesso.CAIXA, true)).isEmpty());
        assertFalse(validator.validate(new FuncionarioUpdateRequestDTO(
                "João Caixa", "joao.caixa", "    ", PerfilAcesso.CAIXA, true)).isEmpty());

        // LoginRequestDTO deve rejeitar campos vazios
        Set<String> errosLogin = camposComErro(validator.validate(new LoginRequestDTO("", "   ")));
        assertTrue(errosLogin.contains("username"));
        assertTrue(errosLogin.contains("senha"));
    }

    @Test
    void pagamentoDtosDevemRejeitarValorTotalNuloEClienteIdNaoPositivo() {
        assertTrue(validator.validate(new PagamentoRequestDTO(1L, new BigDecimal("50.00"), FormaPagamento.PIX)).isEmpty());
        assertTrue(validator.validate(new PagamentoUpdateRequestDTO(new BigDecimal("50.00"), FormaPagamento.DINHEIRO)).isEmpty());
        assertTrue(camposComErro(validator.validate(new PagamentoRequestDTO(1L, new BigDecimal("10.999"), FormaPagamento.PIX)))
                .contains("valorTotal"));

        Set<String> errosCreate = camposComErro(validator.validate(new PagamentoRequestDTO(0L, null, null)));
        assertTrue(errosCreate.contains("clienteId"));
        assertTrue(errosCreate.contains("valorTotal"));
        assertTrue(errosCreate.contains("formaPagamento"));

        Set<String> errosUpdate = camposComErro(validator.validate(new PagamentoUpdateRequestDTO(null, null)));
        assertTrue(errosUpdate.contains("valorTotal"));
        assertTrue(errosUpdate.contains("formaPagamento"));
    }

    @Test
    void vendaEItemVendaDtosDevemPermitirClienteNuloAVistaMasBloquearItensInvalidosOuNulos() {
        VendaRequestDTO vendaAVistaValida = new VendaRequestDTO(
                null,
                FormaPagamento.PIX,
                List.of(new ItemVendaRequestDTO(1L, 2))
        );
        assertTrue(validator.validate(vendaAVistaValida).isEmpty());

        VendaRequestDTO vendaComItemInvalido = new VendaRequestDTO(
                -1L,
                null,
                List.of(new ItemVendaRequestDTO(0L, null))
        );
        Set<String> campos = camposComErro(validator.validate(vendaComItemInvalido));
        assertTrue(campos.contains("clienteId"));
        assertTrue(campos.contains("formaPagamento"));
        assertTrue(campos.contains("itens[0].produtoId"));
        assertTrue(campos.contains("itens[0].quantidade"));

        VendaRequestDTO vendaComElementoNulo = new VendaRequestDTO(
                1L,
                FormaPagamento.DINHEIRO,
                Collections.singletonList(null)
        );
        Set<String> camposItemNulo = camposComErro(validator.validate(vendaComElementoNulo));
        assertTrue(camposItemNulo.stream().anyMatch(c -> c.startsWith("itens[0]")));
    }
}
