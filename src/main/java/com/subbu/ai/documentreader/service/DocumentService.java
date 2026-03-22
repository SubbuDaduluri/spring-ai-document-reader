package com.subbu.ai.documentreader.service;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.InputStreamResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DocumentService {

    private static final Logger logger = LoggerFactory.getLogger(DocumentService.class);
    private static final int CHUNK_SIZE = 800;
    private static final int CHUNK_OVERLAP = 100;

    private final VectorStore vectorStore;
    private final EmbeddingModel embeddingModel;

    public DocumentService(VectorStore vectorStore, EmbeddingModel embeddingModel) {
        this.vectorStore = vectorStore;
        this.embeddingModel = embeddingModel;
    }

    public void processFile(MultipartFile file) {
        try {
            logger.info("Processing file: {}", file.getOriginalFilename());

            // Extract text using Tika
            TikaDocumentReader reader = new TikaDocumentReader(new InputStreamResource(file.getInputStream()));
            List<Document> documents = reader.get();

            // Combine all text into single string
            StringBuilder combinedText = new StringBuilder();
            for (Document doc : documents) {
                combinedText.append(doc.getText()).append("\n"); // ✅ FIXED
            }

            String fullText = combinedText.toString();
            logger.info("Extracted text length: {} characters", fullText.length());

            // Manual chunking with overlap
            List<Document> chunks = manualChunk(fullText, file.getOriginalFilename());
            logger.info("Created {} chunks", chunks.size());

            // Store in vector store (auto-embeds using configured EmbeddingModel)
            vectorStore.add(chunks);
            logger.info("Successfully stored chunks in vector store");

        } catch (IOException e) {
            logger.error("Failed to process file: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to process file: " + e.getMessage(), e);
        }
    }

    /**
     * Manual chunking with overlap support
     */
    private List<Document> manualChunk(String text, String filename) {
        List<Document> chunks = new ArrayList<>();
        int textLength = text.length();

        for (int i = 0; i < textLength; i += CHUNK_SIZE - CHUNK_OVERLAP) {
            int end = Math.min(i + CHUNK_SIZE, textLength);
            String chunkContent = text.substring(i, end);

            // Create Document with metadata
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("filename", filename);
            metadata.put("chunk_index", chunks.size());

            Document chunk = new Document(chunkContent, metadata);
            chunks.add(chunk);

            // Stop if we've reached the end
            if (end >= textLength) {
                break;
            }
        }

        return chunks;
    }

    public String getStoredContent() {
        return "Documents processed";
    }

    /**
     * Optional: Test method to manually verify embeddings
     * (For debugging/verification only)
     */
    public void testEmbedding(String sampleText) {
        try {
            logger.info("Testing embedding for sample text...");
            var embedding = embeddingModel.embed(sampleText);
            logger.info("Embedding dimension: {}", embedding.length);
            logger.info("Sample embedding values: {} (showing first 5)", 
                java.util.Arrays.toString(java.util.Arrays.copyOfRange(embedding, 0, Math.min(5, embedding.length))));
        } catch (Exception e) {
            logger.error("Embedding test failed: {}", e.getMessage(), e);
        }
    }
}
