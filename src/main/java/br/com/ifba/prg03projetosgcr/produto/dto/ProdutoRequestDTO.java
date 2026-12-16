package br.com.ifba.prg03projetosgcr.produto.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * DTO de entrada para criação e atualização de produtos.
 * Utiliza BigDecimal e Integer para impedir que campos numéricos omitidos no JSON
 * assumam valor zero silenciosamente sem passar por @NotNull, e omite o campo id.
 *
 * @author João Luis
 */
public record ProdutoRequestDTO(
        @NotBlank(message = "O nome do produto é obrigatório.")
        @Size(min = 2, max = 120, message = "O nome do produto deve ter entre 2 e 120 caracteres.")
        String nome,

        @Size(max = 255, message = "A descrição do produto deve ter no máximo 255 caracteres.")
        String descricao,

        @NotNull(message = "O preço de venda é obrigatório.")
        @DecimalMin(value = "0.01", message = "O preço de venda deve ser maior que zero.")
        @Digits(integer = 10, fraction = 2, message = "O preço de venda deve ter no máximo 10 dígitos inteiros e 2 casas decimais.")
        BigDecimal precoUnidade,

        @NotNull(message = "O preço de custo é obrigatório.")
        @DecimalMin(value = "0.00", message = "O preço de custo não pode ser negativo.")
        @Digits(integer = 10, fraction = 2, message = "O preço de custo deve ter no máximo 10 dígitos inteiros e 2 casas decimais.")
        BigDecimal precoCusto,

        @NotNull(message = "A quantidade em estoque é obrigatória.")
        @PositiveOrZero(message = "O estoque não pode ser negativo.")
        Integer quantidadeEstoque,

        Boolean ativo,

        @Positive(message = "O ID da categoria deve ser um número positivo.")
        Long categoriaId
) {
}
