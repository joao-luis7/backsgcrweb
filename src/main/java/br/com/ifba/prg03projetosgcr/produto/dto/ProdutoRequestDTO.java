package br.com.ifba.prg03projetosgcr.produto.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * DTO de entrada para criação e atualização de produtos.
 * Utiliza tipos Wrapper (Double/Integer) para impedir que campos numéricos omitidos no JSON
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
        @Positive(message = "O preço de venda deve ser maior que zero.")
        Double precoUnidade,

        @NotNull(message = "O preço de custo é obrigatório.")
        @PositiveOrZero(message = "O preço de custo não pode ser negativo.")
        Double precoCusto,

        @NotNull(message = "A quantidade em estoque é obrigatória.")
        @PositiveOrZero(message = "O estoque não pode ser negativo.")
        Integer quantidadeEstoque,

        Boolean ativo,

        @Positive(message = "O ID da categoria deve ser um número positivo.")
        Long categoriaId
) {
}
