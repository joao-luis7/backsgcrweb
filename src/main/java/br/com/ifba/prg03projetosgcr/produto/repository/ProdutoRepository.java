/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package br.com.ifba.prg03projetosgcr.produto.repository;

import br.com.ifba.prg03projetosgcr.produto.entity.Produto;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repositório Spring Data JPA para a entidade Produto.
 *
 * @author João Luis
 */
@Repository
public interface ProdutoRepository extends JpaRepository<Produto, Long> {

        @Override
        @EntityGraph(attributePaths = {"categoria"})
        Optional<Produto> findById(Long id);

        @EntityGraph(attributePaths = {"categoria"})
        List<Produto> findByNomeContainingIgnoreCase(String nome);
        
        @EntityGraph(attributePaths = {"categoria"})
        List<Produto> findByAtivoTrue();
        
        @EntityGraph(attributePaths = {"categoria"})
        List<Produto> findAllComCategoriaByAtivoTrue();
        
        @Override
        @EntityGraph(attributePaths = {"categoria"})
        List<Produto> findAll();

        @Override
        @EntityGraph(attributePaths = {"categoria"})
        Page<Produto> findAll(Pageable pageable);
        
        @EntityGraph(attributePaths = {"categoria"})
        List<Produto> findByQuantidadeEstoqueLessThanEqualAndAtivoTrue(int estoqueMinimo);
}
