package br.com.ifba.prg03projetosgcr.funcionario.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO de entrada para alteração autenticada de senha pelo próprio funcionário (anti-IDOR).
 *
 * @author João Luis
 */
public record AlterarSenhaRequestDTO(
        @NotBlank(message = "A senha atual é obrigatória.")
        @Size(max = 100, message = "A senha atual deve ter no máximo 100 caracteres.")
        String senhaAtual,

        @NotBlank(message = "A nova senha é obrigatória.")
        @Size(min = 8, max = 100, message = "A nova senha deve ter entre 8 e 100 caracteres.")
        String novaSenha
) {
}
