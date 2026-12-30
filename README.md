# spring-ai-rag-eval

Question answering over your own documents (RAG) with **Spring AI 2.1** and Claude, built around two questions most demos skip:

- **Does search find the right passage?** A labelled question set runs in the build, which fails when search gets worse.
- **Can the answer be trusted?** Every citation is checked. An answer with a missing or made-up citation is withheld.

The documents are a short handbook for a fictional company.

## How it works

```
question -> local embeddings -> top 3 passages -> Claude -> citation check -> answer + sources
                                     |
                                     +-- nothing relevant: say so, without calling the model
```

| Class | Job |
|---|---|
| `HandbookLoader` | Splits each Markdown file into one passage per section |
| `PassageSearch` | Finds passages by meaning, with a minimum score |
| `AnswerService` | Asks Claude to answer from the passages only, then checks the reply |
| `Citations` | Finds markers such as `[1]`, `[1, 2]` and `[1-3]`, and spots invented ones |

## Run it

You need Java 21. The first start downloads the embedding model (about 90 MB), which then runs on your machine.

Search works without an API key:

```
./mvnw spring-boot:run
curl -G localhost:8080/search --data-urlencode "q=My phone was taken on the tram"
```

For written answers, set a key from the [Claude Console](https://platform.claude.com) before you start the app:

```
export ANTHROPIC_API_KEY=...
./mvnw spring-boot:run
curl localhost:8080/ask -H "Content-Type: application/json" \
  -d '{"question": "What is the hotel limit in a capital city?"}'
```

The reply has a `status`:

| Status | Meaning |
|---|---|
| `ANSWERED` | Every citation points to a passage that was sent |
| `NOT_IN_HANDBOOK` | The documents do not cover it |
| `BAD_CITATIONS` | Citations were missing or invented, so the text is withheld |
| `NO_COMPLETE_REPLY` | The model declined, or its text was cut off |

The model is `claude-opus-5-6`. Set `CLAUDE_MODEL` to use another one.

## Search results

`./mvnw test` prints these numbers. No API key is needed.

| Questions | Right passage first | In the top 3 |
|---|---|---|
| Close to the document's wording (6) | 6/6 | 6/6 |
| Reworded (12) | 11/12 | 12/12 |
| **Held-out (10)** | **7/10** | **10/10** |

All 12 unrelated questions, such as "What is photosynthesis?", were rejected.

The minimum score of 0.20 was chosen on the first two groups and 6 of the unrelated questions. The held-out questions were not used for that, so they give the fairer score. Claude gets all three passages, which is why the top 3 matters most.

## Limits

- The question set is small. It catches things that break, but it does not prove quality on your documents. Write your own questions in `src/test/resources/eval-questions.csv`.
- The margin is thin: the best unrelated held-out question scored 0.19, just under the cut-off.
- The citation check proves that a cited passage exists, not that it supports the sentence.
- Tests use a local stand-in for the Claude API. They check the requests and how replies are handled, not the quality of Claude's answers.
- Passages are kept in memory. For real data, use one of Spring AI's vector stores, such as PGvector.
- There is no login. The app only listens on `127.0.0.1`.

## Licence

MIT
