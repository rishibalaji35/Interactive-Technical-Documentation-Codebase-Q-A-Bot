# Interactive Technical Documentation & Codebase Q&A Bot (RAG from Scratch)

A lightweight, end-to-end **Retrieval-Augmented Generation (RAG)** service built from scratch in **Java 21** and **Spring Boot**—without black-box AI frameworks—to answer natural-language questions over any local Java/Markdown repository with exact source citations.

## Architecture

```text
Repo Files (.java / .md)
        │
        ▼
┌────────────────────────────┐
│  DocumentIngestionService  │  Recursive walk + sliding-window chunking (500 chars, 100 overlap)
└─────────────┬──────────────┘
              │
              ▼
┌────────────────────────────┐
│      EmbeddingService      │  REST call -> gemini-embedding-001 (rate-limited for Free Tier)
└─────────────┬──────────────┘
              │
              ▼
┌────────────────────────────┐
│     VectorStoreService     │  In-memory List<DocumentChunk> + Cosine Similarity ranking (top-K)
└─────────────┬──────────────┘
              │
              ▼
┌────────────────────────────┐
│      GeminiChatService     │  Grounded prompt + gemini-3.5-flash-lite -> Answer + File Citations
└────────────────────────────┘
