# Skip the Dishes interview test project

Minimal Java 17 + Maven + REST Assured project for the live API exercise.

## Files

- [`INTERVIEW_DAY.md`](./INTERVIEW_DAY.md): complete interview-day workflow.
- [`INTERVIEW_TEST_TEMPLATE.java.txt`](./INTERVIEW_TEST_TEMPLATE.java.txt): copy-ready test class.
- [`ApiTestBase.java`](./src/test/java/ca/parth/interview/framework/ApiTestBase.java): reusable HTTP helpers.

## Before the interview

```bash
java -version
mvn -version
colima status
docker context use colima
docker info
```

## During the interview

1. Start the supplied app using its provided Docker command.
2. Confirm its URL and one successful request with `curl`.
3. Copy the test template to:

   ```text
   src/test/java/ca/parth/interview/InterviewApiTest.java
   ```

4. Replace placeholders with the actual endpoint, fields, and expected values.
5. Run the test:

   ```bash
   mvn -Dtest=InterviewApiTest \
     -DbaseUrl=http://127.0.0.1:8080 \
     test
   ```

6. Add the highest-risk tests, then run:

   ```bash
   mvn test
   ```

Optional properties:

```bash
-DauthToken=ACTUAL_TOKEN
-DresetPath=/ACTUAL_RESET_PATH
```

Do not put credentials in source files.
