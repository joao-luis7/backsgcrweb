/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package br.com.ifba.prg03projetosgcr.cliente.repository;

import br.com.ifba.prg03projetosgcr.cliente.entity.Cliente;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repositório Spring Data JPA para a entidade Cliente.
 *
 * @author João Luis
 */
@Repository
public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    @Override
    @EntityGraph(attributePaths = "endereco")
    Page<Cliente> findAll(Pageable pageable);

    @EntityGraph(attributePaths = "endereco")
    Page<Cliente> findByAtivoTrue(Pageable pageable);

    // Busca TODOS (ativos e inativos)
    List<Cliente> findByNomeContainingIgnoreCase(String nome);
    
    List<Cliente> findByNomeContainingIgnoreCaseAndAtivoTrue(String nome);
    
    List<Cliente> findByAtivoTrue();
    
    Long countByAtivoTrueAndNomeNot(String nomeClienteNaoIdentificado);

    @EntityGraph(attributePaths = "endereco")
    Page<Cliente> findByAtivoTrueAndSaldoDevedorGreaterThanAndNomeNot(
            BigDecimal saldoMinimo,
            String nomeClienteNaoIdentificado,
            Pageable pageable
    );
    
}
