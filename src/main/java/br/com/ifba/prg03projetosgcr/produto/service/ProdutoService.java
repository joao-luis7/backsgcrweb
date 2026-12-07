/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package br.com.ifba.prg03projetosgcr.produto.service;

import br.com.ifba.prg03projetosgcr.produto.entity.Produto;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Contrato de regras de negócio do módulo de produtos.
 *
 * @author João Luis
 */
public interface ProdutoService {
    Produto save(Produto produto);
    Produto update(Produto produto);
    void delete(Long id);
    Page<Produto> findAll(Pageable pageable);
    Produto findById(Long id);
    List<Produto> findByNome(String nome);
    List<Produto> findAllAtivos();
    List<Produto> findAllAtivosComCategoria();
    List<Produto> listarProdutosComEstoqueBaixo();
}
