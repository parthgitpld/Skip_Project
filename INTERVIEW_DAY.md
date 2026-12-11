# Ultimate interview-day guide

Interview: **Friday, December 11, 2026, 9:00 AM Canada/Central**

Your local time in Toronto: **10:00 AM Eastern**. Join at **9:55 AM Central / 10:55 AM Eastern**.

## The goal

During the 60-minute exercise:

1. Start the supplied app.
2. Confirm the base URL and one successful request.
3. Explain a short prioritized test plan.
4. Add one test and get it green.
5. Add the highest-risk tests.
6. Run focused and full suites.
7. Explain coverage, gaps, assumptions, and bugs.

Do not attempt to create a perfect suite. A small set of clear, passing tests is stronger than many unfinished tests.

## Night-before checklist

- [ ] Laptop is charged and plugged in.
- [ ] Colima is installed and running: `colima status`.
- [ ] Docker uses Colima: `docker context use colima`.
- [ ] Java 17 works: `java -version`.
- [ ] Maven works: `mvn -version`.
- [ ] VS Code is open on the project.
- [ ] The project compiles:

```bash
cd /Users/papatel/.copilot/chats/775468c5-2a7f-4ead-abd2-fcec12e8a487/skip-interview-prep
docker context use colima
mvn test
```

- [ ] Google Meet permissions allow screen sharing.
- [ ] A test Meet call can share the IDE, terminal, and browser.
- [ ] Notifications and DND are enabled.
- [ ] Paper, pen, water, and headphones are ready.
- [ ] The interview link is open.

## When the interviewer provides the app

### A. Save it

Use whichever format is supplied:

- ZIP/folder: extract it and remember the directory.
- Docker image archive: save it as `interview-app.tar`.
- Image name/tag: record the exact value.
- Compose file: keep it beside the app files.

Read the supplied README and API specification before writing tests.

### B. Start it

Use Colima as the Docker runtime:

```bash
docker context use colima
docker info
```

For a Compose project:

```bash
cd /path/to/interviewer-app
docker compose up --build -d --wait
docker compose ps
docker compose logs --tail=100
```

For a Docker image archive:

```bash
docker load -i interview-app.tar
docker images
docker run --rm -p 8080:8080 IMAGE_NAME:TAG
```

If the interviewer gave a specific run command, use it exactly first.

If the app uses a different host port, use the port shown by:

```bash
docker ps
docker compose ps
```

Examples:

```text
127.0.0.1:8080->8080/tcp
127.0.0.1:9000->8080/tcp
```

Use the published host port, not the container's internal port:

```text
http://127.0.0.1:8080
http://127.0.0.1:9000
```

### C. Confirm readiness

Check the supplied documentation first. If it does not specify readiness:

```bash
curl -i http://127.0.0.1:8080/
curl -i http://127.0.0.1:8080/health
```

Do not assume `/health` exists. A connection refusal means the app is not listening, the port is wrong, or startup failed.

### D. Explore manually

```bash
curl -i http://127.0.0.1:8080/ACTUAL_ENDPOINT

curl -i -X POST http://127.0.0.1:8080/ACTUAL_ENDPOINT \
  -H 'Content-Type: application/json' \
  -d '{"example":"value"}'
```

Write down:

- Base URL
- HTTP methods and paths
- Required fields
- Accepted types
- Success status codes
- Error status codes and error body
- Authentication headers
- Setup or reset endpoint
- State transitions
- Business rules

## 60-minute execution plan

| Time | Action |
|---|---|
| 0–5 min | Read the brief twice; ask 2–3 clarifying questions. |
| 5–10 min | Start the app and confirm one successful request. |
| 10–15 min | Write and prioritize a test plan. |
| 15–20 min | Configure the test and get one test green. |
| 20–50 min | Add prioritized tests and run focused tests often. |
| 50–55 min | Clean up names, duplication, and accidental dependencies. |
| 55–60 min | Summarize coverage, gaps, assumptions, bugs, and next steps. |

## Test-project setup

Open the project:

```bash
cd /Users/papatel/.copilot/chats/775468c5-2a7f-4ead-abd2-fcec12e8a487/skip-interview-prep
code .
```

Copy [INTERVIEW_TEST_TEMPLATE.java.txt](./INTERVIEW_TEST_TEMPLATE.java.txt) to:

```text
src/test/java/ca/parth/interview/InterviewApiTest.java
```

Replace placeholders and keep only tests that match the supplied app.

Run with the actual URL:

```bash
mvn -Dtest=InterviewApiTest \
  -DbaseUrl=http://127.0.0.1:8080 \
  test
```

If bearer authentication is required:

```bash
mvn -Dtest=InterviewApiTest \
  -DbaseUrl=http://127.0.0.1:8080 \
  -DauthToken=ACTUAL_TOKEN \
  test
```

If the app exposes a reset endpoint:

```bash
mvn -Dtest=InterviewApiTest \
  -DbaseUrl=http://127.0.0.1:8080 \
  -DresetPath=/ACTUAL_RESET_PATH \
  test
```

Do not include real credentials in source code or committed files. Use Maven properties or environment-provided values.

## Test priority

1. One happy path.
2. Missing required fields.
3. Wrong types and malformed input.
4. Boundary values.
5. Unknown resource.
6. Authentication or authorization, if applicable.
7. State transitions and conflicts.
8. Business rules and calculations.
9. POST response vs subsequent GET.
10. Duplicate/retry behavior.

## Framework methods

From `ApiTestBase`:

```java
get(path)
post(path, body)
put(path, body)
patch(path, body)
delete(path)

assertStatus(response, expectedStatus)
assertJsonValue(response, "json.path", expectedValue)
assertError(response, status, "error", "message fragment")
extractString(response, "id")
extractDouble(response, "total")
```

## Useful test patterns

One successful GET:

```java
@Test
void returnsExpectedResource() {
    Response response = get("/ACTUAL_ENDPOINT");

    assertStatus(response, 200);
    assertJsonValue(response, "ACTUAL_FIELD", "EXPECTED_VALUE");
}
```

One successful POST:

```java
@Test
void createsAResource() {
    Response response = post(
            "/ACTUAL_ENDPOINT",
            Map.of("name", "Example"));

    assertStatus(response, 201);
    assertThat(extractString(response, "id")).isNotBlank();
}
```

One validation failure:

```java
@Test
void rejectsMissingRequiredField() {
    Response response = post("/ACTUAL_ENDPOINT", Map.of());

    assertError(response, 400, "error", "required-field-name");
}
```

One create-then-read flow:

```java
@Test
void createdResourceCanBeRead() {
    Response created = post("/ACTUAL_ENDPOINT", Map.of("name", "Example"));
    assertStatus(created, 201);

    String id = extractString(created, "id");
    Response fetched = get("/ACTUAL_ENDPOINT/" + id);

    assertStatus(fetched, 200);
    assertJsonValue(fetched, "id", id);
}
```

## Commands to use while coding

```bash
mvn -Dtest=InterviewApiTest test
mvn -Dtest=InterviewApiTest#methodName test
mvn test
mvn -q test
```

If a test fails:

1. Read the first failing assertion.
2. Confirm the request URL and request body.
3. Inspect the response status and body.
4. Verify the app is still running.
5. Fix the test or report a real application defect.

Do not change the app unless the interviewer explicitly asks.

## What to say

Useful phrases:

- “I’ll verify a known-good request before automating.”
- “I am prioritizing this case because it has the highest user/business impact.”
- “I’m assuming this response is the intended contract; can you confirm?”
- “I expected X from the provided behavior, but observed Y.”
- “I have covered the happy path and validation; I am now checking state transitions.”
- “I am leaving X out due to the time limit; I would add it next.”

At the end:

- State what was covered.
- State what was not covered and why.
- Mention assumptions.
- Mention bugs or ambiguities.
- Describe the next test you would add.

## Troubleshooting

### Connection refused

```bash
docker ps
docker compose ps
curl -i http://127.0.0.1:8080/health
```

Confirm the container is running and the host port is correct.

### Docker/Colima is unavailable

```bash
colima status
colima start
docker context use colima
docker info
```

Do not use Docker Desktop's organization-restricted context when Colima is working.

### Maven cannot find tests

Confirm the test class is under:

```text
src/test/java
```

Confirm the class name matches `InterviewApiTest`.

### Maven cannot resolve dependencies

```bash
mvn -U test
```

Confirm internet access and Maven Central access.

### Test passes but behavior is wrong

Check that the test is targeting the intended app and port. Use `docker ps` and `curl` to confirm the running service.

## Cleanup

For a Compose app:

```bash
docker compose down
```

For a manually started container:

```bash
docker stop CONTAINER_NAME
docker rm CONTAINER_NAME
```

Keep Colima running unless it is no longer needed.
