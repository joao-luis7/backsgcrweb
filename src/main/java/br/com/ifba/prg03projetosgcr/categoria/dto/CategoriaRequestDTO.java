package br.com.ifba.prg03projetosgcr.categoria.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dados de entrada para cadastro e atualização de categorias.
 * Não possui o campo id: na atualização o identificador vem apenas da URL,
 * impedindo que o cliente HTTP escolha qual registro será sobrescrito.
 *
 * @author João Luis
 */
public record CategoriaRequestDTO(

        @NotBlank(message = "O nome da categoria é obrigatório.")
        @Size(min = 2, max = 100, message = "O nome da categoria deve ter entre 2 e 100 caracteres.")
        String nome,

        @Size(max = 255, message = "A descrição da categoria deve ter no máximo 255 caracteres.")
        String descricao,

        Boolean ativo
) {
}
