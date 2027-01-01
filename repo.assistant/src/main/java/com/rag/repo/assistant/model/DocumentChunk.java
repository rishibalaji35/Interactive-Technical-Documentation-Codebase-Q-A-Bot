package com.rag.repo.assistant.model;

public record DocumentChunk(
        String fileName,
        String content,
        float[] embedding
) {}
