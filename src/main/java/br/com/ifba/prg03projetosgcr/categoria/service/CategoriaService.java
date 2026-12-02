package br.com.ifba.prg03projetosgcr.categoria.service;

import br.com.ifba.prg03projetosgcr.categoria.entity.Categoria;
import java.util.List;

/**
 * Contrato de serviço para o módulo de categorias.
 *
 * @author João Luis
 */
public interface CategoriaService {

    Categoria save(Categoria categoria);

    Categoria update(Categoria categoria);

    void delete(Long id);

    Categoria findById(Long id);

    List<Categoria> findAll();

    List<Categoria> findAllAtivas();
}
