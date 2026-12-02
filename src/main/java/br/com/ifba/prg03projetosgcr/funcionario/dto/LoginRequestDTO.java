package br.com.ifba.prg03projetosgcr.funcionario.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO de entrada para autenticação de funcionários via corpo JSON (POST),
 * evitando exposição de credenciais em URLs ou logs de acesso.
 *
 * @author João Luis
 */
public record LoginRequestDTO(
        @NotBlank(message = "O username do funcionário é obrigatório.")
        @Size(max = 60, message = "O username do funcionário deve ter no máximo 60 caracteres.")
        String username,

        @NotBlank(message = "A senha do funcionário é obrigatória.")
        @Size(max = 100, message = "A senha deve ter no máximo 100 caracteres.")
        String senha
) {
}
