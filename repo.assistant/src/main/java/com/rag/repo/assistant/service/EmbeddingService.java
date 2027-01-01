package com.rag.repo.assistant.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class EmbeddingService {

    private final RestClient restClient;
    private final String apiKey;

    // text-embedding-004 is Google's embedding model (turns text into a 768-float vector)
    private static final String EMBEDDING_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-embedding-001:embedContent";

    public EmbeddingService(@Value("${GEMINI_API_KEY}") String apiKey) {
        this.apiKey = apiKey;
        this.restClient = RestClient.create();
    }

    /**
     * Sends a single piece of text to Gemini's Embedding API and returns its float[] vector.
     */
    public float[] embed(String text) {
        // 1. Build the exact JSON body Gemini expects
        Map<String, Object> requestBody = Map.of(
                "model", "models/gemini-embedding-001",
                "content", Map.of(
                        "parts", List.of(Map.of("text", text))
                )
        );
        // 2. Make the HTTP POST call with our API key in the query param
        EmbeddingResponse response = restClient.post()
                .uri(EMBEDDING_URL + "?key=" + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .body(EmbeddingResponse.class);

        if (response == null || response.embedding() == null || response.embedding().values() == null) {
            throw new IllegalStateException("Empty embedding response from Gemini API");
        }

        // 3. Convert List<Double> (from JSON) -> float[]
        List<Double> values = response.embedding().values();
        float[] vector = new float[values.size()];
        for (int i = 0; i < values.size(); i++) {
            vector[i] = values.get(i).floatValue();
        }
        return vector;
    }

    // Minimal records matching Gemini's JSON response structure
    private record EmbeddingResponse(EmbeddingData embedding) {}
    private record EmbeddingData(List<Double> values) {}
}