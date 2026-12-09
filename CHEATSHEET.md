# Cheat sheet: approaching any test-automation exercise

## 1. The 60-minute plan

| Time | Do this |
|---|---|
| 0–5 | Read the brief twice. Ask 2–3 clarifying questions. Confirm the base URL and how to run the app. |
| 5–10 | Start the app. `curl` every endpoint and write down the rules you observe. |
| 10–15 | Write a short, prioritized test plan before coding. |
| 15–20 | Build the base class (base URL, JSON spec, reset and helpers). Get one test green end to end. |
| 20–50 | Implement tests in priority order. Parameterize repeated cases. Run the suite often. |
| 50–55 | Clean up: names, duplication, sleeps, hard-coded IDs. |
| 55–60 | Summarize coverage, gaps, assumptions, bugs, and what you would add next. |

A well-chosen set of 15 green tests beats 40 half-finished ones. Keep the suite runnable at all times.

## 2. Five-step method

1. **Understand:** identify callers, inputs, outputs, and states.
2. **Explore:** use `curl` or browser dev tools; record observed responses, not assumptions.
3. **Plan:** list scenarios and mark priorities.
4. **Automate:** build shared helpers first, then test from simplest to hardest.
5. **Verify:** run tests repeatedly, check readable failures, and confirm tests pass in any order.

## 3. Scenario checklist

- Happy path with typical data.
- Required fields: missing, null, empty string, whitespace.
- Wrong types: string for number, number for string, boolean, array vs object.
- Boundaries: min, min−1, max, max+1 for numbers, lengths, and list sizes.
- Equivalence classes: one valid and one invalid example per category.
- Not found, malformed IDs, and authorization failures where applicable.
- State conflicts, invalid transitions, duplicates, and terminal states.
- Business rules: availability, tax, totals, and rounding.
- Consistency: POST response vs GET response; totals vs line items.
- Error contract: status and body; ensure no stack traces leak.
- Idempotency/retries, concurrency, and non-functional concerns to discuss if time is short.

## 4. Test-design techniques

- **Equivalence partitioning:** group inputs into classes and test representatives.
- **Boundary-value analysis:** test at and around each edge.
- **Decision tables:** cover combinations of conditions.
- **State-transition testing:** one test per important legal and illegal move.
- **Pairwise testing:** cover parameter pairs when combinations grow.
- **Error guessing:** nulls, empty lists, unicode, and unusually large values.
- **Exploratory testing:** time-box actions and record what you observe.

## 5. Java toolkit

### JUnit 5

```java
@Test
@DisplayName("rejects a closed restaurant")
void rejectsClosedRestaurant() { }

@BeforeEach
void reset() { }

@ParameterizedTest
@ValueSource(ints = {1, 20})
void acceptsBoundaries(int quantity) { }
```

### REST Assured

```java
given().spec(jsonSpec).body(payload)
       .when().post("/orders")
       .then().statusCode(201).body("status", equalTo("PLACED"));

Response response = createOrder(payload);
String id = response.jsonPath().getString("id");
```

Use a reusable request specification, dynamic IDs returned by the API, independent test data, clear behavior-based names, and a builder for mostly-valid payloads.

### AssertJ and money

```java
assertThat(actual).isEqualTo(expected);
assertThat(total).isCloseTo(32.77, within(0.005));
```

Prefer decimal-safe arithmetic or a small tolerance for JSON numeric values; do not compare binary floating-point values exactly.

## 6. Test code quality

- Independent tests create their own data and reset state.
- One behavior per test; name it for the behavior.
- Assert status and important contract fields.
- Avoid `Thread.sleep`; use bounded polling only for actual eventual consistency.
- Configure base URL outside test code.
- Use helpful failure messages and test public behavior, not internals.

## 7. Environment and troubleshooting

```bash
docker info
docker compose up --build -d --wait
docker compose logs -f quickbites
docker compose ps
curl -i http://127.0.0.1:8080/health
mvn -Dtest=OrderCreationTest test
mvn -Dtest=OrderCreationTest#rejectsClosedRestaurant test
mvn -DbaseUrl=http://localhost:9000 test
```

Use the supplied app's actual readiness instructions and port. Don't assume it exposes `/health`. For UI exercises, Selenium or Playwright for Java, stable test IDs, and explicit waits are good starting points.

## 8. Speaking through the exercise

- “I’ll first verify the service is ready and inspect one successful response.”
- “I’m prioritizing this case because of its user/business impact.”
- “I’m assuming this invalid transition should return a conflict; can you confirm?”
- “I expected X based on the stated rule, but observed Y.”
- “I covered A and B; C remains, and I would add it next because…”

Explain defects without silently changing the application. Clarify scope, state assumptions, discuss trade-offs, and close with coverage, gaps, and next steps.

## 9. Senior QE discussion prompts

- Test pyramid, contract testing, and API/UI coverage balance.
- Flakiness: isolation, timing, shared state, and remediation.
- CI gates: PR checks, smoke vs regression, parallelization, and reports.
- Test data factories, reset mechanisms, and avoiding production data.
- Metrics: escaped defects, detection effectiveness, runtime, and flake rate; coverage is a signal, not a goal.
- Performance smoke vs load testing; when k6, Gatling, or JMeter fit.
- Risk-based testing and basic access-control/security checks.
- Prepare three STAR stories: a missed defect found, a flake stabilized, and a quality trade-off influenced.

## 10. Questions for the interviewers

- How does QE work with development teams?
- How are tests run in CI, and how long does the full suite take?
- How do you handle flaky tests and measure quality?
- What class of production defect most often gets through?
