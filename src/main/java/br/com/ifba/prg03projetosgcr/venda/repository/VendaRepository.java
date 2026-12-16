/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package br.com.ifba.prg03projetosgcr.venda.repository;

import br.com.ifba.prg03projetosgcr.venda.entity.enums.StatusVenda;
import br.com.ifba.prg03projetosgcr.pagamento.entity.FormaPagamento;
import br.com.ifba.prg03projetosgcr.venda.entity.Venda;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Repositório Spring Data JPA para a entidade Venda.
 *
 * @author João Luis
 */
@Repository
public interface VendaRepository extends JpaRepository<Venda, Long> {
    
    @Override
    @EntityGraph(attributePaths = "cliente")
    List<Venda> findAll();

    @Override
    @EntityGraph(attributePaths = "cliente")
    Page<Venda> findAll(Pageable pageable);
    
    // Otimizado para que a listagem de vendas na view já tenha os nomes dos clientes carregados
    @EntityGraph(attributePaths = "cliente")
    List<Venda> findByStatusVenda(StatusVenda statusVenda);

    @EntityGraph(attributePaths = "cliente")
    List<Venda> findByClienteIdOrderByDataHoraDesc(Long clienteId);
    
    //Fetch explícito do Cliente (herdado de Transacao)
    @EntityGraph(attributePaths = "cliente")
    @Query("SELECT v FROM Venda v WHERE v.id = :id")
    Optional<Venda> findByIdComCliente(@Param("id") Long id);
    
    // NOVO MÉTODO: Faz o fetch (carregamento antecipado) dos itens na mesma consulta
    @Query("SELECT v FROM Venda v JOIN FETCH v.cliente JOIN FETCH v.itens i JOIN FETCH i.produto WHERE v.id = :id")
    Optional<Venda> findByIdComItens(@Param("id") Long id);
    
    // preventivo caso a View exija o relatório completo de Cliente + Itens da Venda
    @Query("SELECT v FROM Venda v JOIN FETCH v.cliente JOIN FETCH v.itens WHERE v.id = :id")
    Optional<Venda> findByIdComClienteEItens(@Param("id") Long id);
    
    // Calcula o faturamento apenas do dia de hoje
    @Query("SELECT SUM(v.valorTotal) FROM Venda v WHERE v.dataHora >= :inicio AND v.dataHora < :fim AND v.statusVenda IN (:statusList)")
    BigDecimal calcularFaturamentoDoDia(
        @Param("inicio") LocalDateTime inicio, 
        @Param("fim") LocalDateTime fim, 
        @Param("statusList") List<StatusVenda> statusList
    );

    // Conta a quantidade total de vendas (pedidos) do dia de hoje
    @Query("SELECT COUNT(v) FROM Venda v WHERE v.dataHora >= :inicio AND v.dataHora < :fim AND v.statusVenda IN (:statusList)")
    Long contarVendasDoDia(
        @Param("inicio") LocalDateTime inicio, 
        @Param("fim") LocalDateTime fim, 
        @Param("statusList") List<StatusVenda> statusList
    );

    @Query("SELECT v FROM Venda v "
            + "WHERE v.cliente.id IN :clienteIds "
            + "AND v.formaPagamento = :formaPagamento "
            + "AND v.statusVenda = :statusVenda "
            + "ORDER BY v.cliente.id ASC, v.dataHora DESC")
    List<Venda> findVendasFiadoFinalizadasPorClientes(
            @Param("clienteIds") List<Long> clienteIds,
            @Param("formaPagamento") FormaPagamento formaPagamento,
            @Param("statusVenda") StatusVenda statusVenda
    );
}
