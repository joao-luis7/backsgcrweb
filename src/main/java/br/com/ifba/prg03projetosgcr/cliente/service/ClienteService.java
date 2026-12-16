/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package br.com.ifba.prg03projetosgcr.cliente.service;

import br.com.ifba.prg03projetosgcr.cliente.entity.Cliente;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Contrato de regras de negócio para a entidade Cliente.
 *
 * @author João Luis
 */
public interface ClienteService {

    Cliente save(Cliente cliente);

    List<Cliente> findByNome(String nome);

    Page<Cliente> findAll(Pageable pageable);
    
    Cliente findById(Long id);

    Cliente update(Cliente cliente);
    
    void delete (Long id);
    
    void atualizarSaldo(Long id, BigDecimal novoValor);
    
    Long contarClientesAtivosIdentificados();
}
