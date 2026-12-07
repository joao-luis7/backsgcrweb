package br.com.ifba.prg03projetosgcr.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Cliente HTTP didático utilizando Spring WebClient para consumir o endpoint
 * paginado de produtos do back-end SGCR.
 *
 * @author João Luis
 */
@Slf4j
public class SpringClient {

    private static final String DEFAULT_BASE_URL = "http://localhost:8080";
    private static final int DEFAULT_PAGE = 0;
    private static final int DEFAULT_SIZE = 3;

    /**
     * Executa uma requisição GET paginada para /produtos/findall utilizando WebClient.
     *
     * @param baseUrl URL base da API alvo (ex.: http://localhost:8080)
     * @param page índice da página solicitada (base 0)
     * @param size quantidade máxima de registros por página
     * @return corpo JSON retornado pela API
     */
    public static String buscarProdutosPaginados(String baseUrl, int page, int size) {
        WebClient webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .build();

        log.info("Consumindo {}/produtos/findall?page={}&size={} via WebClient", baseUrl, page, size);

        String resposta = webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/produtos/findall")
                        .queryParam("page", page)
                        .queryParam("size", size)
                        .build())
                .retrieve()
                .bodyToMono(String.class)
                .block();

        log.info("Resposta recebida de /produtos/findall: {}", resposta);
        return resposta;
    }

    public static void main(String[] args) {
        String baseUrl = args.length > 0 ? args[0] : DEFAULT_BASE_URL;
        buscarProdutosPaginados(baseUrl, DEFAULT_PAGE, DEFAULT_SIZE);
    }
}
