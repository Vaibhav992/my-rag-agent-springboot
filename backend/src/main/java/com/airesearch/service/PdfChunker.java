package com.airesearch.service;

import com.airesearch.config.AiSettings.RagProperties;
import com.airesearch.dto.DocumentDtos.TextChunk;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.IOUtils;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.ai.tokenizer.JTokkitTokenCountEstimator;
import org.springframework.ai.tokenizer.TokenCountEstimator;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.stereotype.Component;

@Component
public class PdfChunker {

    private final RagProperties.Ingestion settings;
    private final TokenTextSplitter splitter;
    private final TokenCountEstimator tokens = new JTokkitTokenCountEstimator();

    public PdfChunker(RagProperties properties) {
        this.settings = properties.ingestion();
        this.splitter = TokenTextSplitter.builder()
                .withChunkSize(settings.chunkTokens())
                .withMinChunkLengthToEmbed(10)
                .build();
    }

    public record Window(int totalPages, int processedUpTo, List<TextChunk> chunks) {}

    public Window read(Path file, int fromPage) throws IOException {
        try (PDDocument pdf = Loader.loadPDF(file.toFile(), IOUtils.createTempFileOnlyStreamCache())) {
            int totalPages = pdf.getNumberOfPages();
            int upTo = Math.min(fromPage + settings.pagesPerWindow(), totalPages);
            var stripper = new PDFTextStripper();
            List<TextChunk> chunks = new ArrayList<>();

            for (int page = fromPage + 1; page <= upTo; page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                chunks.addAll(split(page, stripper.getText(pdf).replace("\u0000", "").strip()));
            }
            return new Window(totalPages, upTo, chunks);
        }
    }

    private List<TextChunk> split(int page, String text) {
        if (text.isBlank()) {
            return List.of();
        }
        List<String> pieces = splitter.split(new org.springframework.ai.document.Document(text)).stream()
                .map(org.springframework.ai.document.Document::getText)
                .toList();
        List<TextChunk> chunks = new ArrayList<>(pieces.size());

        for (int index = 0; index < pieces.size(); index++) {
            String piece = pieces.get(index);
            chunks.add(new TextChunk(page, index, piece, tokens.estimate(piece)));
        }
        return chunks;
    }
}
