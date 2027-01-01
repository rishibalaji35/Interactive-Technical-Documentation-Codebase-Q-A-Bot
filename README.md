# Interactive Technical Documentation & Codebase Q&A Bot (RAG from Scratch)

A lightweight, end-to-end **Retrieval-Augmented Generation (RAG)** service built from scratch in **Java 21** and **Spring Boot**—without black-box AI frameworks—to answer natural-language questions over any local Java/Markdown repository with exact source citations and a built-in web chat UI.

## Architecture

```text
Browser UI (src/main/resources/static/index.html)
        │  (POST /api/rag/index  &  GET /api/rag/ask)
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
```

## Key Features

* **Zero-Framework RAG Mechanics:** Built directly on Spring's `RestClient` and native Java math (`cosineSimilarity`) to maintain full visibility into prompt augmentation, vector storage, and API contracts.
* **Built-In Web Chat UI:** Lightweight, zero-dependency single-page interface (`index.html`) served directly by Spring Boot with live loading spinners, repository indexing status, and clickable-style source file badges.
* **Sliding-Window Chunking:** Preserves boundary context across `.java` and `.md` files using configurable chunk size (500 chars) and overlap (100 chars).
* **Grounded Generation & Anti-Hallucination:** Injects top-K retrieved chunks into a strict system prompt instructing the model to cite exact source file names or refuse when context is missing.
* **Rate-Limit Aware Indexing:** Throttles batch embedding requests to stay within Gemini Free Tier RPM limits.

## Tech Stack

* **Language & Framework:** Java 21, Spring Boot, Spring Web (`RestClient`)
* **Frontend:** Vanilla HTML/CSS/JavaScript (single-page UI served from `src/main/resources/static/index.html`)
* **AI Models:** Google Gemini API (`gemini-embedding-001` for embeddings, `gemini-3.5-flash-lite` for generation)
* **Retrieval:** In-memory vector store with custom Cosine Similarity scoring

## Setup & Usage

1. **Set your API key** as an environment variable (never commit keys to `application.yml`):
   ```bash
   export GEMINI_API_KEY="your-gemini-api-key"
   ```
   *(On Windows, add `GEMINI_API_KEY` under User Environment Variables and restart your IDE.)*

2. **Run the application:**
   ```bash
   ./mvnw spring-boot:run
   ```

3. **Use the Web Chat UI (Recommended):**
   * Open **`http://localhost:8080/`** in your browser.
   * Enter a local repository path (using `/` slashes, e.g., `C:/path/to/repo`) and click **Index Repo** (takes ~1–3 minutes depending on repo size).
   * Ask any question about the codebase and review the grounded answer along with the cited source file badges.

4. **Or use the REST API directly via `curl` / Postman:**
   * **Index a local repository:**
     ```bash
     curl -X POST "http://localhost:8080/api/rag/index?path=/path/to/your/repo"
     ```
   * **Search raw vector matches (Retrieval only):**
     ```bash
     curl "http://localhost:8080/api/rag/search?query=how%20does%20this%20service%20prevent%20overselling&topK=3"
     ```
   * **Ask a grounded question (Full RAG):**
     ```bash
     curl "http://localhost:8080/api/rag/ask?question=how%20does%20this%20service%20prevent%20overselling%20during%20a%20flash%20sale"
     ```

## Sample Output

**Grounded Query:**
> *"how does this service prevent overselling during a flash sale"*
* Returns a structured explanation grounded in retrieved chunks and cites exact repository files (`README.md`, `OrderConcurrencyTest.java`).

**Anti-Hallucination Test:**
> *"how does this service integrate with Stripe webhooks"*
* Replies that the information could not be found in the indexed repository instead of fabricating code.

## Known Limitations & Next Steps

* **Chunk Deduplication:** Identical chunks across nested folders (e.g., root vs. module `README.md`) can occupy multiple top-K slots; adding content hashing will improve retrieval diversity.
* **Code-Aware Chunking:** Replacing fixed 500-character sliding windows with AST/method-level Java chunking will keep annotations and lock logic intact.
* **Persistent Vector Store:** Swapping the in-memory `List<DocumentChunk>` behind `VectorStoreService` for PostgreSQL `pgvector` or Redis Stack will remove the need to re-index on restart.