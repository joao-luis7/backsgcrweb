package br.com.ifba.prg03projetosgcr.produto.service;

import br.com.ifba.prg03projetosgcr.infrastructure.exception.RecursoNaoEncontradoException;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.RegraNegocioException;
import br.com.ifba.prg03projetosgcr.produto.entity.Produto;
import br.com.ifba.prg03projetosgcr.produto.repository.ProdutoRepository;
import br.com.ifba.prg03projetosgcr.util.ValidatorUtil;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementação das regras de negócio e controle de estoque do módulo de produtos.
 *
 * @author João Luis
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class ProdutoServiceImpl implements ProdutoService {

    private final ProdutoRepository produtoRepository;
    private final ValidatorUtil validatorUtil;

    private void validarProduto(Produto produto) {
        validatorUtil.validateStringNotNullOrEmpty(produto.getNome(), "nome do produto");
        validatorUtil.validateValorMaiorQueZero(produto.getPrecoUnidade(), "preço de venda");
        if (produto.getPrecoCusto() != null && produto.getPrecoCusto().compareTo(BigDecimal.ZERO) < 0) {
            throw new RegraNegocioException("O preço de custo não pode ser negativo.");
        }
        validatorUtil.validateNaoNegativo(produto.getQuantidadeEstoque(), "estoque");

        log.info("Validação do produto concluída com sucesso.");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Produto save(Produto produto) {
        log.info("Salvando novo produto: {}", produto.getNome());
        validarProduto(produto);
        return produtoRepository.save(produto);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Produto update(Produto produto) {
        if (produto.getId() == null) {
            log.warn("Tentativa de atualizar produto sem ID informado.");
            throw new RegraNegocioException("O ID do produto é obrigatório para atualização.");
        }
        log.info("Atualizando produto ID: {}", produto.getId());
        findById(produto.getId());
        validarProduto(produto);
        return produtoRepository.save(produto);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        log.info("Deletando produto ID: {}", id);
        Produto produto = findById(id);
        produto.setAtivo(false);
        produtoRepository.save(produto);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Produto> findAll(Pageable pageable) {
        log.debug("Buscando produtos paginados: página {}, tamanho {}",
                pageable.getPageNumber(), pageable.getPageSize());
        return produtoRepository.findAll(pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Produto findById(Long id) {
        return produtoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produto não encontrado com o ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Produto> findByNome(String nome) {
        if (nome == null || nome.trim().isEmpty()) {
            return produtoRepository.findAll();
        }
        return produtoRepository.findByNomeContainingIgnoreCase(nome);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Produto> findAllAtivos() {
        return produtoRepository.findByAtivoTrue();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Produto> findAllAtivosComCategoria() {
        log.debug("A listar todos os produtos ativos trazendo as suas respectivas categorias");
        return produtoRepository.findAllComCategoriaByAtivoTrue();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Produto> listarProdutosComEstoqueBaixo() {
        int estoqueMinimoCritico = 5;
        log.debug("Buscando produtos com estoque igual ou menor que {}", estoqueMinimoCritico);
        return produtoRepository.findByQuantidadeEstoqueLessThanEqualAndAtivoTrue(estoqueMinimoCritico);
    }
}
