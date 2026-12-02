package br.com.ifba.prg03projetosgcr.funcionario.dto;

import br.com.ifba.prg03projetosgcr.funcionario.entity.enums.PerfilAcesso;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * DTO de entrada para cadastro de funcionários.
 * Não expõe o campo id, evitando manipulação direta via payload.
 *
 * @author João Luis
 */
public record FuncionarioRequestDTO(
        @NotBlank(message = "O nome do funcionário é obrigatório.")
        @Size(min = 2, max = 120, message = "O nome do funcionário deve ter entre 2 e 120 caracteres.")
        String nome,

        @NotBlank(message = "O username do funcionário é obrigatório.")
        @Size(min = 3, max = 60, message = "O username do funcionário deve ter entre 3 e 60 caracteres.")
        @Pattern(regexp = "^\\S+$", message = "O username não pode conter espaços em branco.")
        String username,

        @NotBlank(message = "A senha do funcionário é obrigatória.")
        @Size(min = 4, max = 100, message = "A senha deve ter entre 4 e 100 caracteres.")
        String senha,

        @NotNull(message = "O perfil de acesso do funcionário é obrigatório.")
        PerfilAcesso perfil,

        Boolean ativo
) {
}
