# Step-by-step workshop: Weeks 1–2

**Pace:** 5–7 hours/week. **Stack:** Java 21, Spring Boot 3.5, Maven, OpenAI Responses API, Jackson, JUnit concepts.

## Week 1 — First LLM API integration

### Session 1: Environment (60–90 min)
1. Check `java -version` and `mvn -version`.
2. Set `OPENAI_API_KEY` in your shell; never hardcode it or commit it.
3. Inspect the layers: controller (HTTP), service (use case), config (provider client), DTO (contract).
4. Run `mvn spring-boot:run`; check `/actuator/health`.

### Session 2: First request (90 min)
1. Open `AssistantService.ask()`.
2. Inspect the request fields: `model`, `instructions`, `input`, `max_output_tokens`.
3. Call `/api/assistant/ask`:
```bash
curl -X POST http://localhost:8080/api/assistant/ask -H "Content-Type: application/json" -d '{"question":"Explain REST APIs to a senior Java developer."}'
```
4. Try the same question for a junior developer and an enterprise architect.
5. Ask for current inventory of an unknown SKU. The assistant should say it has no such data, not invent an answer.
6. Change the instruction string and compare results.

**Concepts:** instructions guide behavior; user input is untrusted data; a model response is not a business fact. `max_output_tokens` is a generation ceiling, not an exact length.

### Session 3: Tokens, latency, errors (60 min)
Learn input/output tokens, context windows, latency, rate limits and HTTP error categories.
- Exercise A: measure elapsed milliseconds around the provider call; log model and duration, never secrets or sensitive prompt contents.
- Exercise B: test empty, whitespace, 4,001-character inputs; explain why validation belongs in Java.
- Exercise C: test an invalid key and unavailable model ID in a safe local environment. Improve error mapping so callers get a safe message, not stack traces or credentials.

**Week 1 deliverable:** a running endpoint, externalized configuration, request validation, a basic test, and a short explanation of the request flow.

**Self-check:** Why server-side keys? Instructions vs user input? Why can answers be wrong? What does token limit control? Where is authorization enforced?

## Week 2 — Structured output and tool calling

### Session 1: Typed JSON (75–90 min)
1. Review `ProductIntent.java`.
2. Review the strict JSON schema in `AssistantService.intent()`.
3. Call:
```bash
curl -X POST http://localhost:8080/api/assistant/intent -H "Content-Type: application/json" -d '{"question":"I need a laptop under CAD 1600 with 16 GB RAM and 512 GB SSD."}'
```
4. Try product comparison, no budget, monitor requirements, and general browsing.
5. Add domain validation: reject negative budgets, cap `mustHave` length, normalize categories, define behavior for null category.

**Concept:** schema-conforming JSON is easier to route on than prose, but Java must still validate business meaning.

### Session 2: Tool calling (90 min)
1. Inspect `toolDefinitions()`: the model sees a function name, description and JSON argument schema.
2. Inspect `dispatch()`: Java allow-lists the tool, validates query length, executes a local catalog search, serializes results.
3. Call:
```bash
curl -X POST http://localhost:8080/api/assistant/commerce -H "Content-Type: application/json" -d '{"question":"Find a business laptop with 16 GB RAM and 512 GB SSD."}'
```
4. Follow the flow: first model response -> `function_call` -> Java dispatcher -> `function_call_output` -> final model response.
5. Add a second read-only tool, `get_product_by_sku`, with input validation and an unknown-SKU test.
6. Try adversarial prompts: ask it to invent a price, call an unknown tool, search with a huge query, or report unknown inventory. Verify no fabricated facts and no unknown tool execution.

**Concept:** the model requests a tool; your application executes it. The model never gets direct database or SAP Commerce access.

### Session 3: Architecture and testing (60 min)
Draw a sequence diagram. Mark:
- LLM/application trust boundary
- tool allow-list and validation
- future identity/tenant context
- audit event locations
- source-of-truth systems

Extract a `LlmGateway` interface so unit tests can mock the provider. Test unknown tools and invalid arguments.

**Week 2 deliverable:** natural-language endpoint, typed intent endpoint, one read-only commerce tool, allow-list dispatcher, tests, and sequence diagram.

## Roadmap: evolve into an enterprise commerce AI portfolio project

| Weeks | Milestone | Implementation |
|---|---|---|
| 3–4 | Commerce domain | `ProductCatalog` interface, product model, search criteria, in-memory test adapter, REST adapter to a commerce backend |
| 5–6 | RAG | Document ingestion, chunking, embeddings, vector store, retrieval, source references, tenant/access filters |
| 7–8 | Bounded agent workflow | Intent -> catalog search -> documentation retrieval -> comparison -> clarify if needed -> evidence-based response |
| 9–10 | Enterprise hardening | Spring Security, OAuth2/JWT, tenant authorization, rate limits, quotas, retries/timeouts, PII controls, tracing, usage metrics, audit |
| 11–12 | Portfolio | C4 diagrams, sequence diagrams, ADRs, threat model, evaluation set, automated tests, demo video, architecture trade-offs |

## Architecture principles to demonstrate
1. Start with direct HTTP to understand the protocol; later compare with Spring AI `ChatClient`.
2. The LLM orchestrates; the commerce platform remains system of record.
3. Tools call application/domain services, never raw databases.
4. Authorization and tenant scoping are enforced in Java.
5. Retrieval similarity is not authorization.
6. Write operations require explicit policy and, where appropriate, human confirmation.
7. Evaluate factual grounding, latency, token cost and failure behavior.

## Official references
- OpenAI Responses API: https://developers.openai.com/api/reference/responses/overview
- OpenAI Function calling: https://developers.openai.com/api/docs/guides/function-calling
- OpenAI API authentication: https://developers.openai.com/api/reference/overview
- Spring Boot 3.5 system requirements: https://docs.spring.io/spring-boot/3.5/system-requirements.html
- Spring AI ChatClient: https://docs.spring.io/spring-ai/reference/api/chatclient.html
- Spring AI structured output: https://docs.spring.io/spring-ai/reference/api/structured-output.html
- Spring AI tool calling: https://docs.spring.io/spring-ai/reference/api/tools.html

Provider model IDs and schemas evolve; verify the current API model enabled for your account before running. The code is a learning scaffold, not a production-ready service.
