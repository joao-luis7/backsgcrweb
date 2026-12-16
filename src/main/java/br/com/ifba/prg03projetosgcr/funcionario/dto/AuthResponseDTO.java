package br.com.ifba.prg03projetosgcr.funcionario.dto;

/**
 * DTO de saída retornado em POST /funcionarios/autenticar contendo o JWT e os dados públicos do funcionário.
 *
 * @author João Luis
 */
public record AuthResponseDTO(
        String token,
        String tipo,
        long expiraEmMs,
        FuncionarioResponseDTO funcionario
) {

    public static AuthResponseDTO bearer(
            String token,
            long expiraEmMs,
            FuncionarioResponseDTO funcionario) {
        return new AuthResponseDTO(token, "Bearer", expiraEmMs, funcionario);
    }
}
