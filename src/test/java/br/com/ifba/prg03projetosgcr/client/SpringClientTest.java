package br.com.ifba.prg03projetosgcr.client;

import com.sun.net.httpserver.HttpServer;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpringClientTest {

    @Test
    void deveConsumirEndpointPaginadoDeProdutosViaWebClient() throws Exception {
        AtomicReference<String> metodoCapturado = new AtomicReference<>();
        AtomicReference<String> caminhoCapturado = new AtomicReference<>();
        AtomicReference<String> queryCapturada = new AtomicReference<>();
        AtomicReference<String> acceptCapturado = new AtomicReference<>();

        String payloadEsperado = "{\"content\":[{\"id\":1,\"nome\":\"Arroz 5kg\"}],\"totalElements\":1,\"totalPages\":1,\"size\":3,\"number\":0}";

        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/produtos/findall", exchange -> {
            metodoCapturado.set(exchange.getRequestMethod());
            caminhoCapturado.set(exchange.getRequestURI().getPath());
            queryCapturada.set(exchange.getRequestURI().getQuery());
            acceptCapturado.set(exchange.getRequestHeaders().getFirst("Accept"));

            byte[] bytes = payloadEsperado.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();

        try {
            String baseUrl = "http://localhost:" + server.getAddress().getPort();
            String resposta = SpringClient.buscarProdutosPaginados(baseUrl, 0, 3);

            assertEquals("GET", metodoCapturado.get());
            assertEquals("/produtos/findall", caminhoCapturado.get());
            assertEquals("page=0&size=3", queryCapturada.get());
            assertEquals("application/json", acceptCapturado.get());
            assertNotNull(resposta);
            assertTrue(resposta.contains("\"content\""));
            assertTrue(resposta.contains("Arroz 5kg"));
        } finally {
            server.stop(0);
        }
    }
}
