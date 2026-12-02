package br.com.ifba.prg03projetosgcr.cliente.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dados de entrada do endereço vinculado a um cliente.
 *
 * @author João Luis
 */
public record EnderecoRequestDTO(
        @NotBlank(message = "O bairro é obrigatório.")
        @Size(min = 2, max = 100, message = "O bairro deve ter entre 2 e 100 caracteres.")
        String bairro,

        @NotBlank(message = "A rua é obrigatória.")
        @Size(min = 2, max = 150, message = "A rua deve ter entre 2 e 150 caracteres.")
        String rua,

        @NotBlank(message = "O número é obrigatório.")
        @Size(max = 20, message = "O número deve ter no máximo 20 caracteres.")
        String numero,

        @Size(max = 255, message = "O ponto de referência deve ter no máximo 255 caracteres.")
        String pontoReferencia
) {
}
