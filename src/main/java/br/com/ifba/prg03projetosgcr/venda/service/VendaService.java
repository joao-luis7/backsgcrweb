/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package br.com.ifba.prg03projetosgcr.venda.service;

import br.com.ifba.prg03projetosgcr.venda.entity.Venda;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Contrato de regras de negócio para o módulo de vendas.
 *
 * @author João Luis
 */
public interface VendaService {
    Venda realizarVenda(Venda venda);
    Page<Venda> findAll(Pageable pageable);
    List<Venda> findByClienteId(Long idCliente);
    void cancelarVenda(Long id);
    Venda findByIdComItens(Long id);
    BigDecimal calcularFaturamentoDoDia();
    Long contarVendasDoDia();
}
