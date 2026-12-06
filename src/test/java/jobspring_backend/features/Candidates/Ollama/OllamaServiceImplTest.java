package jobspring_backend.features.Candidates.Ollama;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OllamaServiceImplTest {

    @Test
    void extractDataSendsTheJsonSchemaAsTheResponseFormat() throws IOException {
        ObjectMapper objectMapper = new ObjectMapper();
        AtomicReference<String> requestBody = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);

        server.createContext("/api/chat", exchange -> {
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] response = """
                {"message":{"content":"{\\"workExperiences\\":[]}"}}
                """.getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();

        try {
            OllamaServiceImpl service = new OllamaServiceImpl(
                "http://localhost:" + server.getAddress().getPort(),
                "qwen3.5:2b",
                objectMapper
            );

            service.extractData("Jane Doe");

            JsonNode request = objectMapper.readTree(requestBody.get());
            assertTrue(request.path("format").isObject());
            assertEquals("object", request.path("format").path("type").asText());
            assertTrue(request.path("think").isBoolean());
            assertFalse(request.path("think").asBoolean());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void extractDataRejectsEmptyOllamaContent() throws IOException {
        ObjectMapper objectMapper = new ObjectMapper();
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);

        server.createContext("/api/chat", exchange -> {
            exchange.getRequestBody().readAllBytes();
            byte[] response = """
                {"message":{"content":""}}
                """.getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();

        try {
            OllamaServiceImpl service = new OllamaServiceImpl(
                "http://localhost:" + server.getAddress().getPort(),
                "qwen3.5:4b",
                objectMapper
            );

            IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> service.extractData("Jane Doe")
            );
            assertEquals("Ollama returned no extracted data", error.getMessage());
        } finally {
            server.stop(0);
        }
    }
}
