package br.com.ifba.prg03projetosgcr.cliente.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Dados de entrada para cadastro e atualização de clientes.
 * Não expõe id nem saldoDevedor para impedir adulteração via payload HTTP (SEC-03).
 *
 * @author João Luis
 */
public record ClienteRequestDTO(
        @NotBlank(message = "O nome do cliente é obrigatório.")
        @Size(max = 120, message = "O nome do cliente deve ter no máximo 120 caracteres.")
        String nome,

        @NotBlank(message = "O telefone do cliente é obrigatório.")
        @Pattern(regexp = "^(?:\\D*\\d){11}\\D*$", message = "O telefone deve conter 11 dígitos numéricos (DDD + número).")
        String telefone,

        Boolean ativo,

        @Valid
        EnderecoRequestDTO endereco
) {
}
