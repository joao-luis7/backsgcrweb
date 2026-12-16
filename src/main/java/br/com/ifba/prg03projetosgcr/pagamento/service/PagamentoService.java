/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package br.com.ifba.prg03projetosgcr.pagamento.service;

import br.com.ifba.prg03projetosgcr.pagamento.entity.Pagamento;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Contrato de regras de negócio para o módulo de pagamentos.
 *
 * @author João Luis
 */
public interface PagamentoService {
    
    Pagamento registrarPagamento(Pagamento pagamento);
    
    Page<Pagamento> findAll(Pageable pageable);
    
    Pagamento findById(Long id);
    
    List<Pagamento> findByClienteId(Long idCliente);
    
    Pagamento update(Pagamento pagamento);
    
    void delete(Long id);
    
    BigDecimal calcularFaturamentoUltimos30Dias();
}
