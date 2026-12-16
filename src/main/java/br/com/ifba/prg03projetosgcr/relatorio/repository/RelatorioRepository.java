package br.com.ifba.prg03projetosgcr.relatorio.repository;

import br.com.ifba.prg03projetosgcr.cliente.entity.Cliente;
import br.com.ifba.prg03projetosgcr.pagamento.entity.FormaPagamento;
import br.com.ifba.prg03projetosgcr.relatorio.dto.FaturamentoFormaPagamentoDTO;
import br.com.ifba.prg03projetosgcr.relatorio.dto.ProdutoMaisVendidoDTO;
import br.com.ifba.prg03projetosgcr.venda.entity.Venda;
import br.com.ifba.prg03projetosgcr.venda.entity.enums.StatusVenda;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/**
 * Repositório somente leitura para consultas analíticas agregadas do módulo de relatórios.
 *
 * @author João Luis
 */
@org.springframework.stereotype.Repository
public interface RelatorioRepository extends Repository<Venda, Long> {

    @Query("""
            SELECT new br.com.ifba.prg03projetosgcr.relatorio.dto.FaturamentoFormaPagamentoDTO(
                v.formaPagamento,
                COUNT(v),
                SUM(v.valorTotal)
            )
            FROM Venda v
            WHERE v.dataHora >= :inicio
              AND v.dataHora < :fimExclusivo
              AND v.statusVenda <> :statusCancelada
            GROUP BY v.formaPagamento
            ORDER BY SUM(v.valorTotal) DESC
            """)
    List<FaturamentoFormaPagamentoDTO> buscarFaturamentoPorFormaPagamento(
            @Param("inicio") LocalDateTime inicio,
            @Param("fimExclusivo") LocalDateTime fimExclusivo,
            @Param("statusCancelada") StatusVenda statusCancelada
    );

    @Query("""
            SELECT SUM(p.valorTotal)
            FROM Pagamento p
            WHERE p.dataHora >= :inicio
              AND p.dataHora < :fimExclusivo
              AND p.formaPagamento <> :formaFiado
            """)
    BigDecimal somarRecebidoFiadoNoPeriodo(
            @Param("inicio") LocalDateTime inicio,
            @Param("fimExclusivo") LocalDateTime fimExclusivo,
            @Param("formaFiado") FormaPagamento formaFiado
    );

    @Query("""
            SELECT SUM((i.precoUnitario - COALESCE(p.precoCusto, 0)) * i.quantidade)
            FROM ItemVenda i
            JOIN i.venda v
            JOIN i.produto p
            WHERE v.dataHora >= :inicio
              AND v.dataHora < :fimExclusivo
              AND v.statusVenda <> :statusCancelada
            """)
    BigDecimal calcularLucroEstimadoNoPeriodo(
            @Param("inicio") LocalDateTime inicio,
            @Param("fimExclusivo") LocalDateTime fimExclusivo,
            @Param("statusCancelada") StatusVenda statusCancelada
    );

    @Query("""
            SELECT new br.com.ifba.prg03projetosgcr.relatorio.dto.ProdutoMaisVendidoDTO(
                p.id,
                p.nome,
                COALESCE(SUM(i.quantidade), 0L),
                SUM(i.subtotal)
            )
            FROM ItemVenda i
            JOIN i.venda v
            JOIN i.produto p
            WHERE v.dataHora >= :inicio
              AND v.dataHora < :fimExclusivo
              AND v.statusVenda <> :statusCancelada
            GROUP BY p.id, p.nome
            ORDER BY SUM(i.quantidade) DESC, SUM(i.subtotal) DESC
            """)
    List<ProdutoMaisVendidoDTO> buscarProdutosMaisVendidos(
            @Param("inicio") LocalDateTime inicio,
            @Param("fimExclusivo") LocalDateTime fimExclusivo,
            @Param("statusCancelada") StatusVenda statusCancelada,
            Pageable pageable
    );

    @Query("""
            SELECT c
            FROM Cliente c
            LEFT JOIN FETCH c.endereco
            WHERE c.ativo = true
              AND c.saldoDevedor > 0
              AND c.nome <> :nomeNaoIdentificado
            ORDER BY c.nome ASC
            """)
    List<Cliente> buscarClientesAtivosDevedores(@Param("nomeNaoIdentificado") String nomeNaoIdentificado);

    @Query("""
            SELECT v
            FROM Venda v
            WHERE v.cliente.id IN :clienteIds
              AND v.formaPagamento = :formaPagamento
              AND v.statusVenda = :statusVenda
            ORDER BY v.cliente.id ASC, v.dataHora DESC
            """)
    List<Venda> buscarVendasFiadoFinalizadasPorClientes(
            @Param("clienteIds") List<Long> clienteIds,
            @Param("formaPagamento") FormaPagamento formaPagamento,
            @Param("statusVenda") StatusVenda statusVenda
    );
}
