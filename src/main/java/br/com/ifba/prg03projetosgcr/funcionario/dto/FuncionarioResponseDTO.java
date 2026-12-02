package br.com.ifba.prg03projetosgcr.funcionario.dto;

import br.com.ifba.prg03projetosgcr.funcionario.entity.Funcionario;
import br.com.ifba.prg03projetosgcr.funcionario.entity.enums.PerfilAcesso;
import java.util.Collection;
import java.util.List;

/**
 * DTO de saída para representação de funcionários na API REST.
 * Omite propositalmente o campo senha (invariante SEC-04).
 *
 * @author João Luis
 */
public record FuncionarioResponseDTO(
        Long id,
        String nome,
        String username,
        PerfilAcesso perfil,
        boolean ativo
) {

    /**
     * Converte uma entidade Funcionario em FuncionarioResponseDTO sem expor a senha.
     *
     * @param funcionario entidade persistida
     * @return DTO seguro com os dados públicos do funcionário, ou null se funcionario for null
     */
    public static FuncionarioResponseDTO fromEntity(Funcionario funcionario) {
        if (funcionario == null) {
            return null;
        }
        return new FuncionarioResponseDTO(
                funcionario.getId(),
                funcionario.getNome(),
                funcionario.getUsername(),
                funcionario.getPerfil(),
                funcionario.isAtivo()
        );
    }

    public static List<FuncionarioResponseDTO> fromEntities(Collection<Funcionario> funcionarios) {
        if (funcionarios == null || funcionarios.isEmpty()) {
            return List.of();
        }
        return funcionarios.stream()
                .map(FuncionarioResponseDTO::fromEntity)
                .toList();
    }
}
