# Log Doctor POC

POC goal:

```text
User issue
→ PostgreSQL full-text search
→ matching log lines + surrounding context
→ Spring AI / LLM analysis
→ root cause + suggested fix
```

## Requirements

- Java 21
- Maven
- Docker Desktop
- OpenRouter API key, or another OpenAI-compatible API key

## Run PostgreSQL

```bash
docker compose up -d
```

## Configure OpenRouter

Windows PowerShell:

```powershell
$env:OPENROUTER_API_KEY="sk-or-v1-..."
$env:OPENROUTER_MODEL="openrouter/free"
```

Git Bash:

```bash
export OPENROUTER_API_KEY="sk-or-v1-..."
export OPENROUTER_MODEL="openrouter/free"
```

## Add sample logs

Put files in:

```text
./logs
```

Example:

```text
logs/payment-service.log
logs/order-service.log
logs/user-service.log
```

## Start the app

```bash
mvn spring-boot:run
```

## Index logs

```bash
curl -X POST http://localhost:8080/api/logs/index
```

## Analyze an issue

```bash
curl -X POST http://localhost:8080/api/analyze \
  -H "Content-Type: application/json" \
  -d "{\"issue\":\"User cannot validate payment. Checkout fails after clicking pay.\",\"searchLimit\":10,\"contextRadius\":30}"
```

## Notes

V1 intentionally avoids pgvector.

- PostgreSQL full-text search locates evidence.
- Spring AI asks the LLM to explain the evidence.
- pgvector can be added later if semantic search is worth comparing.


## Troubleshooting

Check that logs were indexed:

```bash
curl http://localhost:8080/api/logs/count
```

If `/api/analyze` returns no evidence, first call:

```bash
curl -X POST http://localhost:8080/api/logs/index
```

The search query is intentionally relaxed: the issue sentence is transformed into a PostgreSQL `to_tsquery` using OR + prefix matching.
For example:

```text
User cannot validate payment. Checkout fails after clicking pay.
```

becomes roughly:

```text
cannot:* | validate:* | payment:* | checkout:* | fails:* | pay:*
```

This avoids the problem where a natural-language sentence becomes too strict for one log line.


## Analyze with a time window

The request supports optional `from` and `to` fields using ISO-8601 timestamps:

```bash
curl -X POST http://localhost:8080/api/analyze \
  -H "Content-Type: application/json" \
  -d "{\"issue\":\"User cannot validate payment. Checkout fails after clicking pay.\",\"from\":\"2026-05-02T10:00:00Z\",\"to\":\"2026-05-02T11:00:00Z\",\"searchLimit\":10,\"contextRadius\":30}"
```

This avoids mixing the current incident with old similar errors.

Example to investigate an old incident:

```bash
curl -X POST http://localhost:8080/api/analyze \
  -H "Content-Type: application/json" \
  -d "{\"issue\":\"User cannot validate payment. Checkout fails after clicking pay.\",\"from\":\"2026-02-02T10:00:00Z\",\"to\":\"2026-02-02T11:00:00Z\",\"searchLimit\":10,\"contextRadius\":30}"
```

Important: after installing this version, restart the app and re-index the logs so the `log_time` column is populated:

```bash
mvn clean spring-boot:run
curl -X POST http://localhost:8080/api/logs/index
```


## Fix in v4

v4 fixes this PostgreSQL error:

```text
ERROR: could not determine data type of parameter $3
```

The previous SQL used nullable parameters like:

```sql
? IS NULL OR log_time >= ?
```

PostgreSQL could not infer the parameter type when the value was null.

The repository now builds the SQL dynamically:

- no `from` value → no lower-bound time filter
- no `to` value → no upper-bound time filter
- `from`/`to` provided → only then add `log_time >= ?` / `log_time <= ?`
