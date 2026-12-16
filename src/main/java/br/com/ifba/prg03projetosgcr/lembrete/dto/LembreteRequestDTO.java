package br.com.ifba.prg03projetosgcr.lembrete.dto;

import br.com.ifba.prg03projetosgcr.lembrete.entity.enums.CanalLembrete;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record LembreteRequestDTO(
        @NotNull(message = "O ID do cliente é obrigatório.")
        @Positive(message = "O ID do cliente deve ser um número positivo.")
        Long clienteId,

        @NotNull(message = "O canal do lembrete é obrigatório.")
        CanalLembrete canal,

        @NotBlank(message = "A mensagem do lembrete é obrigatória.")
        @Size(max = 500, message = "A mensagem do lembrete deve ter no máximo 500 caracteres.")
        String mensagem
) {
}
