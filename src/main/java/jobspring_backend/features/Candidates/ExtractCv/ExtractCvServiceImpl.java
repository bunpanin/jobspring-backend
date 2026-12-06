package jobspring_backend.features.Candidates.ExtractCv;
import jobspring_backend.features.Candidates.Ollama.OllamaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.Map;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import java.util.HashMap;

@Service
@RequiredArgsConstructor
@Slf4j
public class ExtractCvServiceImpl implements ExtractCvService {

    private final OllamaService ollamaService;


    @Override
    public Map<String, Object> extractPdf(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "Please upload a PDF file"
            );
        }

        byte[] pdfBytes = file.getBytes();
        if (pdfBytes.length < 5 || !new String(pdfBytes, 0, 5, java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-")) {
            throw new IllegalArgumentException("Invalid PDF file");
        }


        String text;

        int totalPages;

        // Step 1: Extract PDF text
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {

            PDFTextStripper stripper = new PDFTextStripper();
//          stripper.setSortByPosition(true);
            stripper.setSortByPosition(false);

            text = stripper.getText(document).trim();
            totalPages = document.getNumberOfPages();
        }

        // OCR fallback will be added separately
        if (text.isBlank()) {
            throw new IllegalArgumentException(
                    "Scanned PDF detected. OCR is required."
            );
        }

        // Step 2: Send text to Ollama
        var aiData = ollamaService.extractData(text);

        // Step 3: Return JSON data
        Map<String, Object> result = new HashMap<>();

        result.put("fileName", file.getOriginalFilename());
        result.put("totalPages", totalPages);
        result.put("extractedText", text);
        result.put("aiData", aiData);
        result.put("model", "Ollama");

        return result;
    }
}