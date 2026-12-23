package jobspring_backend.features.Candidates.ExtractCvV2;

import jobspring_backend.features.Candidates.Ollama.OllamaService;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.client.ResourceAccessException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

class ExtractCvV2ServiceImplTest {

    @Test
    void rendersScannedPagesAsOrderedPngImagesAndReturnsAiData() throws IOException {
        OllamaService ollama = mock(OllamaService.class);
        ExtractCvV2ServiceImpl service = new ExtractCvV2ServiceImpl(ollama);
        JsonNode aiData = new ObjectMapper().readTree("{\"personalInformation\":{\"full_name\":\"Panin\"}}");
        when(ollama.extractDataFromImages(anyList())).thenReturn(aiData);
        Map<String, Object> result = service.extractPdf(upload(pdf(PDRectangle.A4, Color.RED, Color.BLUE)));
        assertEquals("cv.pdf", result.get("fileName"));
        assertEquals(2, result.get("totalPages"));
        assertSame(aiData, result.get("aiData"));
        assertEquals("Ollama", result.get("model"));
        assertFalse(result.containsKey("extractedText"));
        ArgumentCaptor<List<String>> images = ArgumentCaptor.forClass(List.class);
        verify(ollama).extractDataFromImages(images.capture());
        assertEquals(2, images.getValue().size());
        assertPage(images.getValue().get(0), Color.RED);
        assertPage(images.getValue().get(1), Color.BLUE);
        verify(ollama, never()).extractData(anyString());
    }

    @Test
    void boundsTheDimensionsOfAnUnusuallyLargePdfPage() throws IOException {
        OllamaService ollama = mock(OllamaService.class);
        when(ollama.extractDataFromImages(anyList())).thenReturn(new ObjectMapper().readTree("{}"));
        new ExtractCvV2ServiceImpl(ollama).extractPdf(upload(pdf(new PDRectangle(10000, 10000), Color.GREEN)));
        ArgumentCaptor<List<String>> images = ArgumentCaptor.forClass(List.class);
        verify(ollama).extractDataFromImages(images.capture());
        assertPage(images.getValue().getFirst(), Color.GREEN);
    }

    @Test
    void rejectsMissingOrEmptyUploadsBeforeCallingOllama() {
        OllamaService ollama = mock(OllamaService.class);
        ExtractCvV2ServiceImpl service = new ExtractCvV2ServiceImpl(ollama);
        assertThrows(IllegalArgumentException.class, () -> service.extractPdf(null));
        assertThrows(IllegalArgumentException.class, () -> service.extractPdf(upload(new byte[0])));
        verifyNoInteractions(ollama);
    }

    @Test
    void rejectsNonPdfInputBeforeCallingOllama() {
        OllamaService ollama = mock(OllamaService.class);
        assertThrows(IllegalArgumentException.class, () -> new ExtractCvV2ServiceImpl(ollama)
            .extractPdf(upload("not a pdf".getBytes(StandardCharsets.US_ASCII))));
        verifyNoInteractions(ollama);
    }

    @Test
    void rejectsUploadsLargerThanTenMiBBeforeParsing() {
        OllamaService ollama = mock(OllamaService.class);
        byte[] bytes = new byte[10 * 1024 * 1024 + 1];
        System.arraycopy("%PDF-".getBytes(StandardCharsets.US_ASCII), 0, bytes, 0, 5);
        assertThrows(IllegalArgumentException.class, () -> new ExtractCvV2ServiceImpl(ollama).extractPdf(upload(bytes)));
        verifyNoInteractions(ollama);
    }

    @Test
    void rejectsMoreThanTenPagesWithoutSendingAPartialCv() throws IOException {
        OllamaService ollama = mock(OllamaService.class);
        Color[] colors = new Color[11];
        Arrays.fill(colors, Color.WHITE);
        byte[] bytes = pdf(PDRectangle.A4, colors);
        assertThrows(IllegalArgumentException.class, () -> new ExtractCvV2ServiceImpl(ollama).extractPdf(upload(bytes)));
        verifyNoInteractions(ollama);
    }

    @Test
    void rejectsAPdfWithNoPages() throws IOException {
        OllamaService ollama = mock(OllamaService.class);
        byte[] bytes = pdf(PDRectangle.A4);
        assertThrows(IllegalArgumentException.class, () -> new ExtractCvV2ServiceImpl(ollama).extractPdf(upload(bytes)));
        verifyNoInteractions(ollama);
    }

    @Test
    void reportsUnreadablePdfWithoutCallingOllama() {
        OllamaService ollama = mock(OllamaService.class);
        assertThrows(IOException.class, () -> new ExtractCvV2ServiceImpl(ollama)
            .extractPdf(upload("%PDF-1.7\nbroken".getBytes(StandardCharsets.US_ASCII))));
        verifyNoInteractions(ollama);
    }

    @Test
    void reportsPasswordProtectedPdfWithoutCallingOllama() throws IOException {
        OllamaService ollama = mock(OllamaService.class);
        byte[] bytes;
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            document.addPage(new PDPage());
            document.protect(new StandardProtectionPolicy("owner", "password", new AccessPermission()));
            document.save(output);
            bytes = output.toByteArray();
        }
        assertThrows(IOException.class, () -> new ExtractCvV2ServiceImpl(ollama).extractPdf(upload(bytes)));
        verifyNoInteractions(ollama);
    }

    @Test
    void propagatesOllamaTransportFailureForTheController() throws IOException {
        OllamaService ollama = mock(OllamaService.class);
        when(ollama.extractDataFromImages(anyList())).thenThrow(new ResourceAccessException("Ollama unavailable"));
        byte[] bytes = pdf(PDRectangle.A4, Color.WHITE);
        assertThrows(ResourceAccessException.class, () -> new ExtractCvV2ServiceImpl(ollama).extractPdf(upload(bytes)));
    }

    private static MockMultipartFile upload(byte[] bytes) {
        return new MockMultipartFile("file", "cv.pdf", "application/pdf", bytes);
    }

    private static byte[] pdf(PDRectangle size, Color... colors) throws IOException {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            for (Color color : colors) {
                PDPage page = new PDPage(size);
                document.addPage(page);
                BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_RGB);
                Graphics2D graphics = image.createGraphics();
                graphics.setColor(color);
                graphics.fillRect(0, 0, 16, 16);
                graphics.dispose();
                try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                    content.drawImage(LosslessFactory.createFromImage(document, image), 0, 0, size.getWidth(), size.getHeight());
                }
                image.flush();
            }
            document.save(output);
            return output.toByteArray();
        }
    }

    private static void assertPage(String encoded, Color expected) throws IOException {
        byte[] bytes = Base64.getDecoder().decode(encoded);
        assertEquals((byte) 0x89, bytes[0]);
        assertEquals('P', bytes[1]);
        assertEquals('N', bytes[2]);
        assertEquals('G', bytes[3]);
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
        assertNotNull(image);
        assertTrue(image.getWidth() > 0 && image.getWidth() <= 2500);
        assertTrue(image.getHeight() > 0 && image.getHeight() <= 2500);
        assertEquals(expected.getRGB(), image.getRGB(image.getWidth() / 2, image.getHeight() / 2));
        image.flush();
    }
}
