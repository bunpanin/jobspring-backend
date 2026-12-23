package jobspring_backend.features.Candidates.ExtractCvV2;

import jobspring_backend.features.Candidates.Ollama.OllamaService;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ExtractCvV2ServiceImpl implements ExtractCvV2Service {

    private static final long MAX_FILE_BYTES = 10L * 1024 * 1024;
    private static final long MAX_RENDERED_BYTES = 32L * 1024 * 1024;
    private static final int MAX_PAGES = 10;
    private static final int MAX_PAGE_DIMENSION = 2500;
    private static final float RENDER_SCALE = 150f / 72f;

    private final OllamaService ollamaService;

    @Override
    public Map<String, Object> extractPdf(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please upload a PDF file");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new IllegalArgumentException("PDF file cannot exceed 10 MiB");
        }

        byte[] pdfBytes = file.getBytes();
        if (pdfBytes.length > MAX_FILE_BYTES) {
            throw new IllegalArgumentException("PDF file cannot exceed 10 MiB");
        }
        if (pdfBytes.length < 5
                || !new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-")) {
            throw new IllegalArgumentException("Invalid PDF file");
        }

        List<String> pageImages = renderPages(pdfBytes);
        var aiData = ollamaService.extractDataFromImages(pageImages);

        Map<String, Object> result = new HashMap<>();
        result.put("fileName", file.getOriginalFilename());
        result.put("totalPages", pageImages.size());
        result.put("aiData", aiData);
        result.put("model", "Ollama");
        return result;
    }

    private List<String> renderPages(byte[] pdfBytes) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            int totalPages = document.getNumberOfPages();
            if (totalPages == 0) {
                throw new IllegalArgumentException("PDF must contain at least one page");
            }
            if (totalPages > MAX_PAGES) {
                throw new IllegalArgumentException("PDF cannot contain more than 10 pages");
            }

            PDFRenderer renderer = new PDFRenderer(document);
            renderer.setSubsamplingAllowed(true);
            List<String> images = new ArrayList<>(totalPages);
            long renderedBytes = 0;

            for (int index = 0; index < totalPages; index++) {
                PDPage page = document.getPage(index);
                float width = page.getCropBox().getWidth();
                float height = page.getCropBox().getHeight();
                if (!Float.isFinite(width) || !Float.isFinite(height) || width <= 0 || height <= 0) {
                    throw new IllegalArgumentException("PDF contains invalid page dimensions");
                }
                float scale = Math.min(RENDER_SCALE, MAX_PAGE_DIMENSION / Math.max(width, height));
                BufferedImage image = renderer.renderImage(index, scale, ImageType.RGB);
                try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                    if (!ImageIO.write(image, "png", output)) {
                        throw new IOException("Unable to encode PDF page image");
                    }
                    renderedBytes += output.size();
                    if (renderedBytes > MAX_RENDERED_BYTES) {
                        throw new IllegalArgumentException("Rendered PDF is too large; upload a smaller CV");
                    }
                    images.add(Base64.getEncoder().encodeToString(output.toByteArray()));
                } finally {
                    image.flush();
                }
            }
            return images;
        }
    }
}
