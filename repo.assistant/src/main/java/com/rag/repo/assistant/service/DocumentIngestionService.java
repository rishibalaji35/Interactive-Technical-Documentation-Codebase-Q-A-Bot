package com.rag.repo.assistant.service;

import com.rag.repo.assistant.model.DocumentChunk;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

@Service
public class DocumentIngestionService {

    private static final Integer CHUNK_SIZE = 500;
    private static final Integer OVERLAP = 100;
    public List<DocumentChunk> loadAndChunkDocument(String repoPath) throws Exception{
        List<DocumentChunk> documentChunks = new ArrayList<>();
        Path root = Path.of(repoPath);

        try(Stream<Path> path = Files.walk(root)) {
            path.filter(Files :: isRegularFile)
                    .filter(p -> p.toString().endsWith(".md") || p.toString().endsWith(".java"))
                    .filter(p -> !p.toString().contains("\\target\\") || p.toString().contains("/target/"))
                    .forEach(file -> {
                        System.out.println("Found file: " + file);
                        try {
                            String content = Files.readString(file);
                            String fileName = root.relativize(file).toString();
                            documentChunks.addAll(splitIntoChunks(fileName, content));
                        } catch(IOException e) {
                            System.err.println(e.getMessage());
                        }
                    });
        }
        System.out.println("Total raw chunks created: " + documentChunks.size());
        return documentChunks;
    }

    private List<DocumentChunk> splitIntoChunks(String fileName, String text) {
        List<DocumentChunk> fileChunks = new ArrayList<>();
        int step = CHUNK_SIZE - OVERLAP;

        for (int start = 0; start < text.length(); start += step) {
            int end = Math.min(start + CHUNK_SIZE, text.length());
            String chunkText = text.substring(start, end).trim();
            if (!chunkText.isEmpty()) {
                fileChunks.add(new DocumentChunk(fileName, chunkText, null));
            }
            if (end == text.length()) {
                break;
            }
        }
        return fileChunks;
    }
}
