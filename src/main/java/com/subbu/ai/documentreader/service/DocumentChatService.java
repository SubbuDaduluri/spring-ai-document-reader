package com.subbu.ai.documentreader.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for handling RAG (Retrieval-Augmented Generation)
 * using Ollama and ChromaDB.
 */
@Service
public class DocumentChatService {

    private static final Logger logger = LoggerFactory.getLogger(DocumentChatService.class);

    private final ChatClient chatClient;
    private final VectorStore vectorStore;

    // Use ChatClient.Builder for better flexibility in Spring AI
    public DocumentChatService(ChatClient.Builder chatClientBuilder, VectorStore vectorStore) {
        this.chatClient = chatClientBuilder.build();
        this.vectorStore = vectorStore;
    }

    public String ask(String question) {
        logger.info("Querying Vector Store for question: {}", question);

        // 1. Prepare search request with a similarity threshold
        // This ensures we only get chunks that are actually relevant (0.5 = 50% match)
        // 1. Prepare search request using the BUILDER explicitly
        SearchRequest searchRequest = SearchRequest.builder()
                .query(question)             // This is the correct way to set the query string
                .topK(5)                     // Use topK() instead of withTopK() in some versions
                .similarityThreshold(0.5)    // Filter for relevance
                .build();

        // 2. Perform similarity search in ChromaDB
        List<Document> relevantDocs = vectorStore.similaritySearch(searchRequest);

        // 3. Handle cases where no context is found
        if (relevantDocs.isEmpty()) {
            logger.warn("No relevant chunks found in ChromaDB for: {}", question);
            return "Not found in document. Please try rephrasing or check if the document was processed.";
        }

        // 4. Combine retrieved document text into a single context string
        String context = relevantDocs.stream()
                .map(Document::getText) // Using getContent() for compatibility
                .collect(Collectors.joining("\n---\n"));

        logger.debug("Retrieved Context: {}", context);

        // 5. Execute Chat Prompt with System and User roles
        try {
            return chatClient.prompt()
                    .system(s -> s.text("""
                        You are a professional document analysis assistant.
                        Use the provided CONTEXT to answer the user's QUESTION.
                        Rules:
                        1. Use ONLY the provided context.
                        2. If the answer is not in the context, say 'Not found in document'.
                        3. Be concise and accurate.
                        
                        CONTEXT:
                        {context}
                        """)
                            .param("context", context))
                    .user(question)
                    .call()
                    .content();
        } catch (Exception e) {
            logger.error("Error during AI generation: ", e);
            return "An error occurred while communicating with the AI model.";
        }
    }
}