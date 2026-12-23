package jobspring_backend.features.Candidates.Ollama;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class OllamaServiceImplTest {
    private static final String CV = """
        {"personalInformation":{"full_name":"Panin","phone_number":"012345678",
         "email":"panin@example.com","location":"Phnom Penh","dob":"","gender":""},
         "workExperiences":[],"educations":[],"skills":["Java"],"languages":[],"references":[]}
        """;

    @Test
    void textExtractionRetainsTheExistingSchemaAndTextPayload() {
        Fixture fixture = new Fixture();
        fixture.server.expect(requestTo("http://ollama.test/api/chat"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(request -> {
                JsonNode body = fixture.mapper.readTree(((MockClientHttpRequest) request).getBodyAsString());
                assertEquals("qwen3.5:4b", body.path("model").asText());
                assertEquals("object", body.path("format").path("type").asText());
                assertFalse(body.path("think").asBoolean(true));
                assertFalse(body.path("stream").asBoolean(true));
                assertEquals(2048, body.path("options").path("num_predict").asInt());
                assertEquals("CV TEXT:\nJane Doe", body.path("messages").get(1).path("content").asText());
                assertTrue(body.path("messages").get(1).path("images").isMissingNode());
            })
            .andRespond(withSuccess(fixture.response(CV), MediaType.APPLICATION_JSON));
        JsonNode result = fixture.service.extractData("Jane Doe");
        assertEquals("Panin", result.path("personalInformation").path("full_name").asText());
        assertEquals("Java", result.path("skills").get(0).asText());
        fixture.server.verify();
    }

    @Test
    void visionExtractionSendsOrderedImagesAndTheSameSixSectionSchema() {
        Fixture fixture = new Fixture();
        fixture.server.expect(requestTo("http://ollama.test/api/chat"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(request -> {
                JsonNode body = fixture.mapper.readTree(((MockClientHttpRequest) request).getBodyAsString());
                JsonNode user = body.path("messages").get(1);
                assertEquals("qwen3.5:4b", body.path("model").asText());
                assertEquals(2, user.path("images").size());
                assertEquals("cGFnZS0x", user.path("images").get(0).asText());
                assertEquals("cGFnZS0y", user.path("images").get(1).asText());
                assertTrue(user.path("content").asText().contains("page images"));
                for (String section : List.of("personalInformation", "workExperiences", "educations", "skills", "languages", "references")) {
                    assertTrue(body.path("format").path("properties").has(section));
                }
                assertEquals(8192, body.path("options").path("num_predict").asInt());
                assertFalse(body.path("stream").asBoolean(true));
                assertFalse(body.path("think").asBoolean(true));
            })
            .andRespond(withSuccess(fixture.response(CV), MediaType.APPLICATION_JSON));
        JsonNode result = fixture.service.extractDataFromImages(List.of("cGFnZS0x", "cGFnZS0y"));
        assertEquals("Panin", result.path("personalInformation").path("full_name").asText());
        fixture.server.verify();
    }

    @Test
    void textExtractionRejectsBlankInputBeforeMakingARequest() {
        Fixture fixture = new Fixture();
        for (String text : Arrays.asList(null, "", "   ")) {
            assertThrows(IllegalArgumentException.class, () -> fixture.service.extractData(text));
        }
        fixture.server.verify();
    }

    @Test
    void visionExtractionRejectsMissingImagesBeforeMakingARequest() {
        Fixture fixture = new Fixture();
        assertThrows(IllegalArgumentException.class, () -> fixture.service.extractDataFromImages(null));
        assertThrows(IllegalArgumentException.class, () -> fixture.service.extractDataFromImages(List.of()));
        assertThrows(IllegalArgumentException.class, () -> fixture.service.extractDataFromImages(List.of("   ")));
        assertThrows(IllegalArgumentException.class, () -> fixture.service.extractDataFromImages(Arrays.asList((String) null)));
        fixture.server.verify();
    }

    @Test
    void textExtractionStillRejectsEmptyOllamaContent() {
        Fixture fixture = new Fixture();
        fixture.server.expect(requestTo("http://ollama.test/api/chat"))
            .andRespond(withSuccess(fixture.response(""), MediaType.APPLICATION_JSON));
        assertThrows(IllegalStateException.class, () -> fixture.service.extractData("Jane Doe"));
        fixture.server.verify();
    }

    @Test
    void visionExtractionRejectsEmptyMalformedOrIncompleteModelOutput() {
        for (String content : List.of("", "not json", "[]", "{\"workExperiences\":[]}")) {
            Fixture fixture = new Fixture();
            fixture.server.expect(requestTo("http://ollama.test/api/chat"))
                .andRespond(withSuccess(fixture.response(content), MediaType.APPLICATION_JSON));
            assertThrows(IllegalStateException.class,
                () -> fixture.service.extractDataFromImages(List.of("cGFnZS0x")));
            fixture.server.verify();
        }
    }

    @Test
    void visionExtractionRejectsAnEmptyHttpResponse() {
        Fixture fixture = new Fixture();
        fixture.server.expect(requestTo("http://ollama.test/api/chat"))
            .andRespond(withSuccess("", MediaType.APPLICATION_JSON));
        assertThrows(IllegalStateException.class,
            () -> fixture.service.extractDataFromImages(List.of("cGFnZS0x")));
        fixture.server.verify();
    }

    @Test
    void visionExtractionPropagatesUpstreamFailures() {
        Fixture fixture = new Fixture();
        fixture.server.expect(requestTo("http://ollama.test/api/chat"))
            .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        assertThrows(RestClientException.class,
            () -> fixture.service.extractDataFromImages(List.of("cGFnZS0x")));
        fixture.server.verify();
    }

    @Test
    void rejectsTruncatedModelOutputEvenIfItContainsValidJson() {
        Fixture fixture = new Fixture();
        String response = fixture.mapper.writeValueAsString(Map.of(
            "message", Map.of("content", CV), "done_reason", "length"
        ));
        fixture.server.expect(requestTo("http://ollama.test/api/chat"))
            .andRespond(withSuccess(response, MediaType.APPLICATION_JSON));

        assertThrows(IllegalStateException.class,
            () -> fixture.service.extractDataFromImages(List.of("cGFnZS0x")));
        fixture.server.verify();
    }

    @Test
    void createsTheOllamaBeanWithoutRequiringABuilderBean() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("ollama", Map.of(
                "ollama.base-url", "http://ollama.test",
                "ollama.model", "qwen3.5:4b"
            )));
            context.registerBean(ObjectMapper.class, () -> new ObjectMapper());
            context.register(OllamaServiceImpl.class);

            context.refresh();

            assertNotNull(context.getBean(OllamaService.class));
        }
    }

    private static class Fixture {
        final ObjectMapper mapper = new ObjectMapper();
        final RestClient.Builder builder = RestClient.builder();
        final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        final OllamaServiceImpl service = new OllamaServiceImpl(builder, "http://ollama.test", "qwen3.5:4b", mapper);
        String response(String content) {
            return mapper.writeValueAsString(Map.of("message", Map.of("content", content)));
        }
    }
}
