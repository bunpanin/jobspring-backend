package jobspring_backend.features.Candidates.Ollama;
import tools.jackson.databind.JsonNode;
import java.util.List;

public interface OllamaService {
    JsonNode extractData(String extractedText);
    JsonNode extractDataFromImages(List<String> pageImages);
}
