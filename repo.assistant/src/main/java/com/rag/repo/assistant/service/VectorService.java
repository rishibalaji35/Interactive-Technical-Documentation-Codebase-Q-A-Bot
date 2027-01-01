package com.rag.repo.assistant.service;

import com.rag.repo.assistant.model.DocumentChunk;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class VectorService {

    private final List<DocumentChunk> documentChunks = new ArrayList<>();

    public void addChunk(DocumentChunk chunk) {
        documentChunks.add(chunk);
    }

    public void clear() {
        documentChunks.clear();
    }

    public int size() {
        return documentChunks.size();
    }

    public List<ScoredChunk> search(float[] queryVector, int topK) {
            return documentChunks.stream()
                    .map(chunk -> new ScoredChunk(chunk, cosineSimilarity(queryVector, chunk.embedding())))
                    .sorted(Comparator.comparingDouble(ScoredChunk::score).reversed())
                    .limit(topK)
                    .toList();
    }

    private double cosineSimilarity(float[] queryVector, float[] embedding) {
        if(queryVector.length != embedding.length) {
            throw new IllegalArgumentException("query vector and embedding dimensions do not match");
        }

        double dotProduct = 0.0;
        double normA = 0.0;
        double normB = 0.0;

        for(int i = 0; i < queryVector.length; i++) {
            dotProduct += queryVector[i] * embedding[i];
            normA += queryVector[i] * queryVector[i];
            normB += embedding[i] * embedding[i];
        }

        if(normA == 0.0 || normB == 0.0) {
            return 0.0;
        }

        return dotProduct / (normA * normB);
    }

    public record ScoredChunk(DocumentChunk chunk, double score) {}


}
