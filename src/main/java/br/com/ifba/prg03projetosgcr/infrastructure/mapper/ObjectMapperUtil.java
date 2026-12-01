package br.com.ifba.prg03projetosgcr.infrastructure.mapper;

import java.util.Collection;
import java.util.List;
import org.modelmapper.ModelMapper;
import org.modelmapper.config.Configuration;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.stereotype.Component;

/**
 * Componente utilitário para mapeamento entre objetos (DTOs e Entidades)
 * utilizando ModelMapper em modo estrito (MatchingStrategies.STRICT).
 *
 * @author João Luis
 */
@Component
public class ObjectMapperUtil {

    private static final ModelMapper MODEL_MAPPER;

    static {
        MODEL_MAPPER = new ModelMapper();
        MODEL_MAPPER.getConfiguration()
                .setAmbiguityIgnored(true)
                .setMatchingStrategy(MatchingStrategies.STRICT)
                .setFieldMatchingEnabled(true)
                .setFieldAccessLevel(Configuration.AccessLevel.PRIVATE);
    }

    /**
     * Converte um objeto de origem em uma nova instância da classe de destino.
     *
     * @param <Input> tipo do objeto de entrada
     * @param <Output> tipo da classe de destino (deve possuir construtor padrão)
     * @param object instância de origem
     * @param clazz classe de destino
     * @return nova instância de Output preenchida com os campos equivalentes, ou null se object for null
     */
    public <Input, Output> Output map(final Input object, final Class<Output> clazz) {
        if (object == null) {
            return null;
        }
        return MODEL_MAPPER.map(object, clazz);
    }

    /**
     * Copia os atributos compatíveis de um objeto de origem para uma instância de destino já existente.
     * Útil em operações de atualização (PUT) onde a entidade gerenciada já possui ID carregado do banco.
     *
     * @param <Source> tipo do objeto de origem
     * @param <Destination> tipo do objeto de destino
     * @param source instância contendo os novos dados
     * @param destination instância alvo a ser atualizada
     */
    public <Source, Destination> void map(final Source source, final Destination destination) {
        if (source == null || destination == null) {
            return;
        }
        MODEL_MAPPER.map(source, destination);
    }

    /**
     * Converte uma coleção de objetos de origem em uma lista de instâncias da classe de destino.
     *
     * @param <Input> tipo dos elementos de entrada
     * @param <Output> tipo dos elementos de saída
     * @param objectList coleção de origem
     * @param clazz classe de destino
     * @return lista imutável contendo os objetos convertidos
     */
    public <Input, Output> List<Output> mapAll(final Collection<Input> objectList, final Class<Output> clazz) {
        if (objectList == null || objectList.isEmpty()) {
            return List.of();
        }
        return objectList.stream()
                .map(obj -> map(obj, clazz))
                .toList();
    }
}
