package br.com.ifba.prg03projetosgcr.lembrete.repository;

import br.com.ifba.prg03projetosgcr.lembrete.entity.Lembrete;
import br.com.ifba.prg03projetosgcr.lembrete.entity.enums.StatusLembrete;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface LembreteRepository extends JpaRepository<Lembrete, Long> {

    @Override
    @EntityGraph(attributePaths = {"cliente", "funcionario"})
    Page<Lembrete> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"cliente", "funcionario"})
    Page<Lembrete> findByStatus(StatusLembrete status, Pageable pageable);

    @EntityGraph(attributePaths = {"cliente", "funcionario"})
    @Query("SELECT l FROM Lembrete l WHERE l.id = :id")
    Optional<Lembrete> findByIdComRelacionamentos(@Param("id") Long id);

    @Query("SELECT l.cliente.id, MAX(l.dataEnvio) FROM Lembrete l "
            + "WHERE l.cliente.id IN :clienteIds AND l.status = :status "
            + "GROUP BY l.cliente.id")
    List<Object[]> buscarUltimosEnviosPorClientes(
            @Param("clienteIds") List<Long> clienteIds,
            @Param("status") StatusLembrete status
    );
}
