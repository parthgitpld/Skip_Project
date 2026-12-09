# Interview prep kit: Senior Quality Engineer, Skip the Dishes

Practice target for the Friday technical round. The real exercise will use its own containerized app; the goal here is to make the workflow—run, explore, plan, automate, and explain—automatic.

## Interview logistics

- **Time:** Friday, December 11, 2026, 9:00 AM Canada/Central (10:00 AM Toronto/Eastern).
- **Format:** 60-minute live coding exercise against an app supplied by the interviewers.
- **Interviewer:** Momen Gamil, Staff Quality Engineer.
- Review the Interview Tips PDF from the invitation.

## What's in this project

- `docker-compose.yml`, `app/Dockerfile`, and `app/server.py`: local Quick Bites food-delivery API.
- `src/test/java/ca/parth/interview/quickbites/`: API test base, payload builder, and health/catalog, order creation, totals, and lifecycle suites.
- `src/test/java/ca/parth/interview/PracticeApiTest.java`: two in-process tests that don't require Docker.
- `CHEATSHEET.md`: test-design techniques, Java examples, timed plan, and senior QE discussion prompts.

## Prerequisites

- Java 17+ (`java -version`)
- Maven 3.9+ (`mvn -version`)
- Docker Desktop running (`docker info`)
- VS Code with the Java Extension Pack or IntelliJ IDEA

## Start the practice app and run the integration suite

From this directory:

```sh
docker compose up --build -d --wait
curl -s http://127.0.0.1:8080/health
mvn test
```

Docker publishes the practice API on `127.0.0.1:8080` only. The API has a health endpoint, seeded open/closed restaurants, order creation and validation, 13% HST calculations, order retrieval, and order status transitions. Tests reset order state before each case.

If Docker Desktop is unavailable, run the API directly with Python; it binds to loopback by default:

```sh
python3 app/server.py
```

In another terminal, run `mvn test`. If Docker Desktop requires organization sign-in, ask your administrator about access; do not work around the restriction.

Useful focused runs:

```sh
mvn -Dtest=OrderCreationTest test
mvn -Dtest=OrderCreationTest#rejectsClosedRestaurant test
mvn -DbaseUrl=http://localhost:9000 test
mvn -Dtest=PracticeApiTest test
```

The in-process example uses an available ephemeral port, so it can also run while the container is up. Stop the container when finished:

```sh
docker compose down
```

## Timed practice drills

1. **Cold read (15 min):** start the app, call every endpoint with `curl`, and write down the observed rules before opening tests.
2. **Blank-page drill (30 min):** rewrite one order-creation test from memory in a temporary copy, then compare your scenarios.
3. **Break-it drill (10 min):** change the practice app's tax rate, restart it, and read the resulting test failures; restore the original value immediately afterward.
4. **Add-coverage drill (30 min):** add five negative cases, such as a non-list `items`, whitespace in email, empty `menuItemId`, or wrong-case restaurant ID.
5. **Flake check (5 min):** run the suite three times and compare results.
6. **Explain-aloud drill (3 min):** describe your test plan for `POST /orders` as if speaking to the interviewer.

## Interview-day checklist

- Charge the laptop, silence notifications, and set Do Not Disturb.
- Start Docker Desktop and confirm `docker info`; verify this project with `docker compose up --build -d --wait` and `mvn test`.
- Open the IDE, terminal, and browser; confirm screen-sharing permissions.
- Have paper, a pen, water, and headphones ready.
- Join five minutes early: 8:55 AM Central / 9:55 AM Toronto.

Before the interview, consider asking the recruiter which language/framework, API docs, internet/package access, and API-vs-UI scope to expect.

The real app will differ from Quick Bites. Adapt to its documented behavior instead of assuming this practice API's routes or rules.
