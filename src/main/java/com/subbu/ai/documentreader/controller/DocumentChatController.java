package com.subbu.ai.documentreader.controller;

import com.subbu.ai.documentreader.service.ChatService;
import com.subbu.ai.documentreader.service.DocumentChatService;
import com.subbu.ai.documentreader.service.DocumentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collections;
import java.util.Map;

@Controller
public class DocumentChatController {

    private static final Logger logger = LoggerFactory.getLogger(DocumentChatController.class);

    private final DocumentService documentService;
    private final ChatService chatService;
    private final DocumentChatService documentChatService;

    public DocumentChatController(DocumentService documentService, ChatService chatService, DocumentChatService documentChatService) {
        this.documentService = documentService;
        this.chatService = chatService;
        this.documentChatService = documentChatService;
    }

    /**
     * Serves the initial HTML page.
     */
    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("uploadedFile", documentService.getStoredContent());
        return "index";
    }

    /**
     * Handles file uploads via AJAX. Returns JSON with the filename.
     */
    @PostMapping("/upload")
    @ResponseBody
    public Map<String, String> upload(@RequestParam("file") MultipartFile file) {
        logger.info("Uploading file dynamically: {}", file.getOriginalFilename());
        documentService.processFile(file);
        // Return JSON so the JS can update the UI label
        return Collections.singletonMap("fileName", file.getOriginalFilename());
    }

    /**
     * Standard AI Chat (No Document Context).
     */
    @PostMapping("/api/chat")
    @ResponseBody
    public Map<String, String> chat(@RequestBody Map<String, String> payload) {
        String message = payload.get("message");
        logger.info("Processing AJAX chat: {}", message);
        String response = chatService.ask(message);
        return Collections.singletonMap("response", response);
    }

    /**
     * Document-specific AI Chat.
     */
    @PostMapping("/api/document-chat")
    @ResponseBody
    public Map<String, String> documentChat(@RequestBody Map<String, String> payload) {
        String message = payload.get("message");
        logger.info("Processing AJAX document chat: {}", message);
        String response = documentChatService.ask(message);
        return Collections.singletonMap("response", response);
    }
}