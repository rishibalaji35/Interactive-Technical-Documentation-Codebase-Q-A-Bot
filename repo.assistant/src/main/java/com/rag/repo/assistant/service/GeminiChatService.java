package com.rag.repo.assistant.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class GeminiChatService {

    private final RestClient restClient;
    private final String apiKey;

    private static final String CHAT_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent";

    public GeminiChatService(@Value("${GEMINI_API_KEY}") String apiKey) {
        this.restClient = RestClient.create();
        this.apiKey = apiKey;
    }

    public String answerWithContext(String question, List<VectorService.ScoredChunk> scoredChunks) {
        StringBuilder contextBuilder = new StringBuilder();
        for (int i = 0; i < scoredChunks.size(); i++) {
            VectorService.ScoredChunk sc = scoredChunks.get(i);
            contextBuilder.append(String.format(
                    "[Source %d: %s (score: %.2f)]\n%s\n\n",
                    i + 1,
                    sc.chunk().fileName(),
                    sc.score(),
                    sc.chunk().content()
                    ));
        }

        String prompt = """
                You are a helpful Technical Documentation & Codebase Assistant.
                Answer the user's question ONLY using the repository context provided below.
                If the answer is not in the context, reply: "I could not find this in the indexed repository."
                Always mention the exact file name(s) you used.

                Repository Context:
                %s

                Question: %s
                """.formatted(contextBuilder.toString(), question);

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(Map.of("text", prompt)))
                )
        );

        @SuppressWarnings("unchecked")
        Map<String, Object> response = restClient.post()
                .uri(CHAT_URL + "?key=" + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .body(Map.class);

        return extractText(response);
    }

    @SuppressWarnings("unchecked")
    private String extractText(Map<String, Object> response) {
        if(response == null || !response.containsKey("candidates")) {
            return "No response received from Gemini";
        }
        List<Map<String, Object>> candidates = (List<Map<String, Object>>) response.get("candidates");
        if(candidates.isEmpty()) {
            return "No answers generated from Gemini";
        }

        Map<String, Object> content = (Map<String, Object>) candidates.get(0).get("content");
        List<Map<String, Object>> parts =  (List<Map<String, Object>>) content.get("parts");
        return String.valueOf(parts.get(0).get("text"));
    }
}
