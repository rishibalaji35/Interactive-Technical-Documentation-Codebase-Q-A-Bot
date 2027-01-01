package com.rag.repo.assistant.controller;

import com.rag.repo.assistant.model.DocumentChunk;
import com.rag.repo.assistant.service.DocumentIngestionService;
import com.rag.repo.assistant.service.EmbeddingService;
import com.rag.repo.assistant.service.GeminiChatService;
import com.rag.repo.assistant.service.VectorService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/rag")
public class RagController {
    private DocumentIngestionService documentIngestionService;
    private EmbeddingService embeddingService;
    private VectorService vectorService;
    private GeminiChatService geminiChatService;

    public RagController(DocumentIngestionService documentIngestionService, EmbeddingService embeddingService, VectorService vectorService,  GeminiChatService geminiChatService) {
        this.documentIngestionService = documentIngestionService;
        this.embeddingService = embeddingService;
        this.vectorService = vectorService;
        this.geminiChatService = geminiChatService;
    }

    @PostMapping("/index")
    public Map<String,Object> index(@RequestParam String path) throws Exception {
        vectorService.clear();
        List<DocumentChunk> documentChunks = documentIngestionService.loadAndChunkDocument(path);

        for(DocumentChunk documentChunk : documentChunks) {
            float[] queryVector = embeddingService.embed(documentChunk.content());
            vectorService.addChunk(new DocumentChunk(documentChunk.fileName(), documentChunk.content(), queryVector));

            try {
                Thread.sleep(700);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return Map.of("Status", "indexed",
                "ChunksStored", vectorService.size());
    }

    @GetMapping("/search")
    public List<Map<String, Object>> search(@RequestParam String query,
                                                  @RequestParam(defaultValue = "3") int topK) {
        float[] queryVector = embeddingService.embed(query);
        return vectorService.search(queryVector, topK).stream()
                .map(scored -> Map.<String, Object>of(
                        "fileName", scored.chunk().fileName(),
                        "score", scored.score(),
                        "content", scored.chunk().content()
                ))
                .toList();
    }

    @GetMapping("/ask")
    public Map<String, Object> ask(@RequestParam String question,
                                   @RequestParam(defaultValue = "4") int topK) throws Exception {
        float[] queryVector = embeddingService.embed(question);
        List<VectorService.ScoredChunk> scoredChunks = vectorService.search(queryVector, topK);

        String answer = geminiChatService.answerWithContext(question, scoredChunks);

        List<String> sources = scoredChunks.stream()
                .map(sc -> sc.chunk().fileName())
                .distinct()
                .toList();

        return Map.of(
                "question", question,
                "answer", answer,
                "sources", sources

        );
    }
}
