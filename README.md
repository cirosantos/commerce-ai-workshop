# Commerce AI Workshop — Weeks 1–2

Java 21 + Spring Boot 3.5 + Maven + OpenAI Responses API.

## Endpoints
- `POST /api/assistant/ask` — first direct LLM request.
- `POST /api/assistant/intent` — strict JSON-schema response mapped to a Java record.
- `POST /api/assistant/commerce` — tool calling against a fictional, in-memory product catalog.

## Run
Prerequisites: JDK 21, Maven 3.6.3+, an OpenAI API key with API billing enabled.

macOS/Linux:
```bash
export OPENAI_API_KEY="your-key"
export OPENAI_MODEL="gpt-6.2-astra"
mvn spring-boot:run
```
PowerShell:
```powershell
$env:OPENAI_API_KEY="your-key"
$env:OPENAI_MODEL="gpt-6.2-astra"
mvn spring-boot:run
```
If the configured model ID is not available to your API project, use a model ID enabled for your account. Spring Boot does not automatically load `.env`.

## Test endpoints
```bash
curl -X POST http://localhost:8080/api/assistant/ask -H "Content-Type: application/json" -d '{"question":"Explain REST APIs in three bullets."}'
curl -X POST http://localhost:8080/api/assistant/intent -H "Content-Type: application/json" -d '{"question":"I need a business laptop under CAD 1600 with 16 GB RAM and 512 GB SSD."}'
curl -X POST http://localhost:8080/api/assistant/commerce -H "Content-Type: application/json" -d '{"question":"Find a business laptop with 16 GB RAM and a 512 GB SSD."}'
```

The catalog is fictional sample data, not connected to SAP Commerce. This is a learning scaffold, not production-ready: it has no authentication, tenant isolation, rate limiting, durable conversation store, production retries/circuit breaker, or audit pipeline. Never commit API keys. Keep the model server-side and execute only allow-listed tools.
