package br.com.ifba.prg03projetosgcr.categoria.service;

import br.com.ifba.prg03projetosgcr.categoria.entity.Categoria;
import br.com.ifba.prg03projetosgcr.categoria.repository.CategoriaRepository;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.RecursoNaoEncontradoException;
import br.com.ifba.prg03projetosgcr.infrastructure.exception.RegraNegocioException;
import br.com.ifba.prg03projetosgcr.util.ValidatorUtil;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementação das regras de negócio do módulo de categorias.
 *
 * @author João Luis
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class CategoriaServiceImpl implements CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final ValidatorUtil validatorUtil;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Categoria save(Categoria categoria) {
        log.info("A salvar nova categoria: {}", categoria.getNome());
        validatorUtil.validateStringNotNullOrEmpty(categoria.getNome(), "nome da categoria");
        return categoriaRepository.save(categoria);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Categoria update(Categoria categoria) {
        if (categoria.getId() == null) {
            log.warn("Tentativa de atualizar categoria sem ID");
            throw new RegraNegocioException("O ID da categoria não pode ser nulo na atualização.");
        }
        log.info("A atualizar a categoria com ID: {}", categoria.getId());
        findById(categoria.getId());
        validatorUtil.validateStringNotNullOrEmpty(categoria.getNome(), "nome da categoria");
        return categoriaRepository.save(categoria);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        log.info("A processar a inativação lógica da categoria com ID: {}", id);
        Categoria categoria = findById(id);
        categoria.setAtivo(false);
        categoriaRepository.save(categoria);
        log.info("Categoria com ID {} inativada com sucesso", id);
    }

    @Override
    @Transactional(readOnly = true)
    public Categoria findById(Long id) {
        log.debug("A procurar categoria pelo ID: {}", id);
        return categoriaRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Categoria com ID {} não encontrada", id);
                    return new RecursoNaoEncontradoException("Categoria não encontrada para o ID: " + id);
                });
    }

    @Override
    @Transactional(readOnly = true)
    public List<Categoria> findAll() {
        log.debug("A listar todas as categorias");
        return categoriaRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Categoria> findAllAtivas() {
        log.debug("A listar todas as categorias ativas");
        return categoriaRepository.findByAtivoTrue();
    }
}
