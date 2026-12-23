package jobspring_backend.features.Candidates.Ollama;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@Service
@Slf4j
public class OllamaServiceImpl implements OllamaService{

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String model;

    @Autowired
    public OllamaServiceImpl(
            @Value("${ollama.base-url}") String baseUrl,
            @Value("${ollama.model}") String model,
            ObjectMapper objectMapper
    ) {
        this(RestClient.builder(), baseUrl, model, objectMapper);
    }

    OllamaServiceImpl(
            RestClient.Builder restClientBuilder,
            String baseUrl,
            String model,
            ObjectMapper objectMapper
    ) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
        this.model = model;
        this.objectMapper = objectMapper;
    }


    @Override
    public JsonNode extractDataFromImages(List<String> pageImages) {
        if (pageImages == null || pageImages.isEmpty()
                || pageImages.stream().anyMatch(image -> image == null || image.isBlank())) {
            throw new IllegalArgumentException("PDF has no page images");
        }
        return extractCv(
            "Read all supplied CV page images in page order. Extract the visible CV information "
                + "directly from the images, including scanned pages. Return JSON matching the supplied schema.",
            List.copyOf(pageImages),
            8192
        );
    }

    @Override
    public JsonNode extractData(String extractedText) {
        if (extractedText == null || extractedText.isBlank()) {
            throw new IllegalArgumentException("PDF has no extractable text.");
        }

        return extractCv("CV TEXT:\n" + extractedText, null, 2048);
    }

    private JsonNode extractCv(String userContent, List<String> pageImages, int outputTokens) {

        String systemPrompt = """
            You are a CV data extraction system.
            
            CRITICAL CANDIDATE IDENTITY RULES:
            1. Identify the CV owner's personal information before extracting references.
            2. The candidate's name is usually near their personal email, phone number,
               address, and main professional title.
            3. PDF column extraction may place the candidate's information after the
               REFERENCES heading. Do not classify the candidate as a reference merely
               because of this incorrect text order.
            4. A person whose phone or email matches personalInformation must never
               appear in references.
            5. In this text, an uppercase personal name near an email address, phone
               number, location, and primary job title is the candidate's full_name.
            6. Professional references are other people explicitly identified as
               reference contacts, commonly with titles such as Mr., Mrs., instructor,
               manager, or senior developer.
        
            Extract EVERY record from:
            - PERSONAL INFORMATION
            - EXPERIENCE
            - EDUCATION
            - SKILLS
            - LANGUAGES
            - REFERENCES
            
            Work-experience rules:
            1. Create one workExperiences item for every distinct job.
            2. Never merge separate jobs, even if they have the same company.
            3. jobTitle contains only the position.
            4. companyName contains only the employer.
            5. jobResponsibility contains all duties belonging to that job,
               joined using newline characters.
            6. Never use the job title as jobResponsibility.
            7. If endDate is "Present", set isCurrent to true.
            8. Otherwise, set isCurrent to false.
        
            Education rules:
            1. Create one educations item for every education record.
            2. degree is the qualification, such as Bachelor's Degree.
            3. institution is the school or university name.
            4. major is the field of study, such as Information Technology.
            5. Do not mix education information with work experience.
            6. If endDate is "Present", set isCurrent to true.
        
            Skills rules:
            1. Return each distinct skill as a separate string.
            2. Do not return section headings or descriptions as skills.
            3. Do not duplicate skills.
        
            Personal-information rules:
            1. full_name is the CV owner's name, not a reference person's name.
            2. phone_number is the phone adjacent to the candidate's email or location.
            3. email is the candidate's personal email.
            4. location is the candidate's address near their phone number and email.
            5. Normalize accidental PDF spacing inside names and emails.
               Example: "DEA  SAMBO" becomes "DEA SAMBO".
               Example: "gmail .com" becomes "gmail.com".
            6. Normalize accidental spacing around commas and apostrophes in location.
               Example: "Trapeang  Chhouk , Ou  Baek  K 'am"
               becomes "Trapeang Chhouk, Ou Baek K'am".
            7. Extract dob only when a date of birth is explicitly stated in the CV.
            8. Extract gender only when gender is explicitly stated in the CV.
            9. Never infer dob or gender from the candidate's name, photograph,
               title, location, or other information.
            10. Use an empty string when dob or gender is absent.
            11. Use an empty string for another personal field only when that value
                truly does not appear in the CV.
        
            Reference rules:
            1. Never include the candidate in references.
            2. Exclude any reference whose email or phone equals personalInformation.
            3. Create one reference item for every other reference person.
            4. Keep each reference person's name, job title, company, email, and phone together.
            
            Language rules:
            1. Create one languages item for each language.
            2. language_name contains only the language.
            3. proficiency_level contains its stated level.
            4. Do not invent a proficiency level.
            5. Use an empty string when the level is unavailable.
        
            General rules:
            1. Extract only information appearing in the CV.
            2. Never invent missing information.
            3. Use an empty string when a required text value is unavailable.
            4. Use an empty array when a section has no records.
            5. Preserve dates and phone numbers as written.
            6. The extracted PDF text may have mixed column ordering.
               Reconstruct records using headings, dates, names, and nearby content.
            7. Return only JSON matching the supplied schema.
            """;

        // Define JSON Schema constraint for Ollama
        Map<String, Object> jsonSchema = Map.of(
                "type", "object",
                "properties", Map.of(
                        "workExperiences", Map.of(
                                "type", "array",
                                "items", Map.of(
                                        "type", "object",
                                        "properties", Map.of(
                                                "jobTitle", Map.of("type", "string"),
                                                "companyName", Map.of("type", "string"),
                                                "startDate", Map.of("type", "string"),
                                                "endDate", Map.of("type", "string"),
                                                "isCurrent", Map.of("type", "boolean"),
                                                "jobResponsibility", Map.of(
                                                        "type", "string",
                                                        "description",
                                                        "All duties belonging to this role, joined with newline characters. " + "Do not repeat the job title, company, or dates."
                                                )
                                        ),
                                        "required", List.of("jobTitle", "companyName", "isCurrent","startDate", "endDate", "jobResponsibility")
                                )
                        ),
                        "educations", Map.of(
                                "type", "array",
                                "items", Map.of(
                                        "type", "object",
                                        "properties", Map.of(
                                                "degree", Map.of("type", "string"),
                                                "institution", Map.of("type", "string"),
                                                "major", Map.of("type", "string"),
                                                "startDate", Map.of("type", "string"),
                                                "endDate", Map.of("type", "string"),
                                                "isCurrent", Map.of("type", "boolean")
                                        ),
                                        "required", List.of("degree", "institution","major","startDate","endDate","isCurrent")
                                )
                        ),
                        "skills", Map.of(
                                "type", "array",
                                "description", "Distinct technical and professional skills",
                                "items", Map.of("type", "string")
                        ),

                        "references", Map.of(
                                "type", "array",
                                "items", Map.of(
                                        "type", "object",
                                        "properties", Map.of(
                                                "name", Map.of("type", "string"),
                                                "jobTitle", Map.of("type", "string"),
                                                "companyName", Map.of("type", "string"),
                                                "email", Map.of("type", "string"),
                                                "phoneNumber", Map.of("type", "string")
                                        ),
                                        "required", List.of(
                                                "name",
                                                "jobTitle",
                                                "companyName",
                                                "email",
                                                "phoneNumber"
                                        ),
                                        "additionalProperties", false
                                )
                        ),
                        "personalInformation", Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "full_name", Map.of("type", "string", "description",
                                                "The CV owner's full name. Usually near their personal phone, email, "
                                                + "address, and main professional title. Never use a reference person's name."
                                        ),
                                        "phone_number", Map.of("type", "string", "description",
                                                "The CV owner's phone number, not a reference phone number."
                                        ),
                                        "email", Map.of("type", "string", "description",
                                                "The CV owner's email address, not a reference email."
                                        ),
                                        "location", Map.of("type", "string", "description",
                                                "Candidate's address or location, normalized without accidental PDF spacing."
                                        ),
                                        "dob", Map.of("type", "string", "description",
                                                "Explicitly stated date of birth. Empty string when absent."
                                        ),
                                        "gender", Map.of("type", "string", "description",
                                                "Explicitly stated gender. Empty string when absent; never infer it."
                                        )

                                ),
                                "required", List.of(
                                        "full_name",
                                        "phone_number",
                                        "location",
                                        "dob",
                                        "gender",
                                        "email"
                                ),
                                "additionalProperties", false
                        ),

                        "languages", Map.of(
                                "type", "array",
                                "items", Map.of(
                                        "type", "object",
                                        "properties", Map.of(
                                                "language_name", Map.of("type", "string"),
                                                "proficiency_level", Map.of("type", "string")
                                        ),
                                        "required", List.of(
                                                "language_name",
                                                "proficiency_level"
                                        ),
                                        "additionalProperties", false
                                )
                        )
                ),
                "required", List.of("workExperiences", "educations", "skills", "references","personalInformation","languages")
        );

        Map<String, Object> userMessage = new HashMap<>();
        userMessage.put("role", "user");
        userMessage.put("content", userContent);
        if (pageImages != null) {
            userMessage.put("images", pageImages);
        }

        Map<String, Object> request = Map.of(
                "model", model,
                "stream", false,
                "think", false,
                "format", jsonSchema, // Pass schema directly to enforce structure
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        userMessage
                ),
                "options", Map.of(
                        "temperature", 0.0,
                        "num_predict", outputTokens
                )
        );

        JsonNode response = restClient.post()
                .uri("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(JsonNode.class);

        log.info("Received Ollama CV extraction response using model {}", model);



        if (response == null) {
            throw new IllegalStateException("Ollama returned an empty response");
        }
        if ("length".equals(response.path("done_reason").asText())) {
            throw new IllegalStateException("Ollama output was truncated; upload a shorter CV");
        }

        // Ollama wraps chat outputs in response.path("message").path("content")
        String contentText = response.path("message").path("content").asText("");
        if (contentText.isBlank()) {
            throw new IllegalStateException("Ollama returned no extracted data");
        }

        try {
            JsonNode result = objectMapper.readTree(contentText);
            if (result == null
                    || !result.isObject()
                    || !result.path("personalInformation").isObject()
                    || !result.path("workExperiences").isArray()
                    || !result.path("educations").isArray()
                    || !result.path("skills").isArray()
                    || !result.path("languages").isArray()
                    || !result.path("references").isArray()) {
                throw new IllegalStateException("Invalid AI response structure");
            }
            return result;
        } catch (tools.jackson.core.JacksonException e) {
            throw new IllegalStateException("Ollama returned invalid JSON", e);
        }
    }






}
