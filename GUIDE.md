# Relay build guide

You write the code. This guide gives you the project structure and, for each milestone, what the code must achieve and the steps to get there. It contains setup commands but no application code or table designs. Those are yours to write.

Each milestone has these parts:

- **Objectives:** what must be true when you finish. Each starts with what to study, then gives numbered steps. Tick the objective when all its steps work.
- **Think about:** questions to answer before you code. Write short answers in `docs/decisions.md`. They become your README and your interview answers.
- **Tests to write:** the behaviour your automated tests should prove.
- **Done when:** a check you can run yourself.

Work in order, because each milestone relies on the one before it.

**How to use the study lists.** Read the first link for a topic, try it in a scratch project, then come back. You don't need to finish every link before coding. Where a topic says "search", use those words. Tutorials may use older versions of Spring Boot, so check the official documentation when a class or setting has a different name.

**What this guide assumes you know.** React, React Router, Tailwind CSS and basic Spring Boot controllers. Everything else gets a resource, usually in the milestone where it first appears.

**When you are stuck.** Read the first and the last "Caused by" lines of the error. Then try `docker compose ps` and `docker compose logs`. After about 30 minutes without progress, ask for a hint.

> **Spoiler:** the starter pack's `docs/DATA_MODEL.md` lists suggested entities and fields. Design your own first, then compare.

## Project structure

```text
relay/
├── CLAUDE.md               Rules for Claude Code: review and guide, don't write
├── GUIDE.md                This file
├── README.md               Written as you go, finished in milestone 9
├── docker-compose.yml      Local PostgreSQL first, the full stack later
├── capstone-pack/          Starter pack, copied in unchanged
│   ├── data/               Node catalog, seed workflows, sample payloads
│   ├── docs/               API contract, evaluation guide
│   └── scripts/            Mock world, smoke test, duplication check
├── docs/
│   ├── decisions.md        Your design choices and the reasons
│   └── verification.md     Test output and drill results
├── backend/                One Spring Boot codebase
│   └── src/
│       ├── main/java/.../relay/
│       │   ├── workflow/   Definitions, catalog, publish validation, seeding
│       │   ├── trigger/    Webhook and manual triggers
│       │   ├── run/        Runs, run states, steps, trace API
│       │   ├── queue/      Adding, claiming and releasing jobs
│       │   ├── engine/     Worker loop, step execution, recovery, retries, cap
│       │   ├── template/   Resolving {{...}} references
│       │   ├── node/       One handler per node type
│       │   ├── approval/   Approval records, decisions, the gate check
│       │   ├── ai/         Model adapter, schema validation, repair retry
│       │   ├── world/      HTTP client for the mock world
│       │   └── common/     Security, error format, configuration
│       ├── main/resources/ Configuration and database migrations
│       └── test/           Mirrors the main packages
└── console/                React and TypeScript app
    └── src/
        ├── api/            Typed client and query hooks
        ├── features/       workflows, runs, approvals
        ├── components/     Shared UI
        └── routes/         Page routing
```

Two rules keep this structure healthy:

- **The engine doesn't know about individual node types.** Adding a node type should mean adding one handler, not editing the worker loop.
- **The API and worker share a codebase but can run as separate processes.** You need to kill the worker while the API stays up.

Keep `data/` and `scripts/` side by side inside `capstone-pack/`. The smoke test finds the seed file by relative path.

---

## Milestone 1: Set up

**Goal:** everything runs locally, and you have seen how the outside world behaves.

**Objectives**

**Study first**

- **Docker basics:** [Persisting container data](https://docs.docker.com/get-started/docker-concepts/running-containers/persisting-container-data/), a short hands-on lesson that uses PostgreSQL
- **PostgreSQL in Docker:** [Docker's PostgreSQL guide](https://docs.docker.com/guides/postgresql/) for the Compose file, then [setup and data persistence](https://docs.docker.com/guides/postgresql/immediate-setup-and-data-persistence)
- **Spring Boot with PostgreSQL:** [Baeldung walkthrough](https://www.baeldung.com/spring-boot-postgresql-docker). It also puts the app in Docker, which you will do in milestone 9.
- **Maven:** [Spring's Maven guide](https://www.spring.io/guides/gs/maven), about 15 minutes, then [Maven in 5 Minutes](https://maven.apache.org/guides/getting-started/maven-in-five-minutes) for the official overview
- **Flyway migrations:** [JetBrains guide for Spring Boot](https://blog.jetbrains.com/idea/2024/11/how-to-use-flyway-for-database-migrations-in-spring-boot-applications/)
- **Error handling:** [Baeldung on REST exceptions](https://www.baeldung.com/exception-handling-for-rest-with-spring)
- **Spring Security:** [how requests pass through security filters](https://docs.spring.io/spring-security/reference/7.2/servlet/architecture.html). Read up to "Security Filters" first. For objective 1.5, continue with [how authentication works](https://docs.spring.io/spring-security/reference/7.2/servlet/authentication/architecture.html).
- **Testcontainers (a real database for tests):** [Spring Boot reference](https://docs.spring.io/spring-boot/reference/testing/testcontainers.html)
- **Idempotency keys:** [Stripe's explanation](https://stripe.com/blog/idempotency)
- **Settings and environment variables:** search "Spring Boot externalized configuration" and "ConfigurationProperties record"

**Steps for each objective**

- [✓] **1.1** The Spring Boot app starts and connects to PostgreSQL running in Docker.

  1. Install Docker Desktop. On Windows, accept the WSL 2 option. Check it with `docker --version`, then `docker run hello-world`.
  2. Learn five words before going on. An **image** is a template. A **container** is a running copy of an image. A **volume** is storage that outlives the container. A **port mapping** lets your laptop reach into the container. **Compose** is one file that describes your containers.
  3. In the repo root, create `docker-compose.yml` with one service called `db`. Docker's PostgreSQL guide, linked above, shows the layout. It needs:
     - the image `postgres:18`
     - three environment settings: `POSTGRES_USER`, `POSTGRES_PASSWORD` and `POSTGRES_DB` (use `relay` for the user and database)
     - the port mapping `5432:5432`
     - a named volume mounted at `/var/lib/postgresql` (older tutorials use `/var/lib/postgresql/data`, which is for version 17 and below)
  4. Start it with `docker compose up -d`. Check it with `docker compose ps`, and read its output with `docker compose logs db`.
  5. Go inside the database with `docker compose exec db psql -U relay -d relay`. Type `\conninfo` to see your connection, then `\q` to leave.
  6. See what the volume does. Create a throwaway table, run `docker compose down`, then `up -d` again. The table is still there. `docker compose down -v` deletes the volume and all data.
  7. Generate the backend at [start.spring.io](https://start.spring.io) into `backend/`. Choose Maven, Java and the newest version not marked SNAPSHOT. Add Spring Web, Spring Data JPA, PostgreSQL Driver, Flyway Migration, Spring Security, Validation and Testcontainers. Skip "Docker Compose Support" for now, because it hides the steps you are learning.
  8. In `application.yaml`, set `spring.datasource.url` to `jdbc:postgresql://localhost:5432/relay`, plus `spring.datasource.username` and `spring.datasource.password`. Read the URL as: driver, host, port, database name.
  9. Look at two generated files. `pom.xml` lists your project's dependencies and plugins. `mvnw` is the Maven wrapper, a script that downloads the right Maven version, so you don't need to install Maven yourself.
  10. Learn three commands, run from `backend/`: `./mvnw spring-boot:run` starts the app, `./mvnw test` runs the tests and `./mvnw clean package` builds a JAR file. In the Windows Command Prompt, use `mvnw.cmd` instead of `./mvnw`.
  11. Run `./mvnw spring-boot:run`. A log line saying `HikariPool-1 - Start completed` means you are connected.

      **If it fails**
      - "Connection refused": the container isn't running, or the port is wrong.
      - "Password authentication failed": the password is only set when the volume is first created. If you changed it later, run `docker compose down -v` and start again.
      - "Port is already allocated": another PostgreSQL is using 5432. Map `5433:5432` and change the URL to match.

- [✓] **1.2** Database changes are versioned migrations, not automatic schema generation.

  1. Understand the problem. Hibernate can create tables for you, but it can't safely change a database that already holds data. Flyway runs numbered SQL files once each, in order.
  2. Set `spring.jpa.hibernate.ddl-auto` to `validate`. Hibernate then only checks that your classes match the database.
  3. Create the folder `src/main/resources/db/migration`. Add a small practice file named `V1__practice.sql`. The name needs a capital V, a number and two underscores.
  4. Start the app, then look in `psql` with `\dt`. You will see your table and `flyway_schema_history`, where Flyway records what it ran.
  5. Edit the file you already ran and restart. Read the checksum error. This teaches the main rule: never edit an applied migration, add a new one.
  6. Delete the practice file and reset with `docker compose down -v` before milestone 2.

- [✓] **1.3** The database password, mock world URL and API token come from configuration, not code.

  1. List every value that is secret or differs between machines.
  2. In `application.yaml`, replace each with a placeholder such as `${DB_PASSWORD}`. Spring fills it from an environment variable.
  3. Put the real values in a `.env` file in the repo root and add `.env` to `.gitignore` before your first commit.
  4. Commit a `.env.example` with the same names and fake values.
  5. Docker Compose reads `.env` by itself, but Spring Boot doesn't. Set the variables in your IDE's run configuration or in the terminal.
  6. Group your own settings, such as the mock world URL, in one class using `@ConfigurationProperties`.
  7. Check: remove one variable and start the app. It should fail at once with a clear message.

- [✓] **1.4** Every API error has the same shape, as described in `API_CONTRACT.md`.

  1. Read "Error Responses" in `API_CONTRACT.md`. Note the shape and the table of status codes.
  2. Create a small type that represents that error shape.
  3. Create your own exception types for cases such as "not found" and "conflict". Give each a code.
  4. Add one class with `@RestControllerAdvice`. It catches exceptions from every controller and turns them into your shape.
  5. Add a fallback for unexpected errors. It returns a general message and logs the detail, so internals never reach the caller.
  6. Check: use `curl -i` on a route that doesn't exist and on one that fails.

- [ ] **1.5** Platform routes require a bearer token.

  1. You have configured a `SecurityFilterChain` before. This is a simpler case: one fixed token, no users and no login.
  2. Write a filter that reads the `Authorization` header, removes `Bearer ` and compares the rest with your configured token.
  3. Register it in the chain. Make sessions stateless. Turn off CSRF protection, and write down why that is safe when no cookies are used.
  4. Leave space for webhook routes, which will use their own secret in milestone 3.
  5. Authentication failures happen before your controllers, so `@RestControllerAdvice` won't see them. Look up `AuthenticationEntryPoint` to return your error shape there too.
  6. Check three calls with `curl`: no token, a wrong token and the right token.

- [ ] **1.6** You have called each mock world endpoint once, and sent one email twice with the same `Idempotency-Key`.

  1. Check that `python3 --version` shows 3.9 or newer.
  2. Copy the starter pack into `capstone-pack/` and start the server from there with `python3 scripts/mock_world.py --port 9210`. Keep that terminal open.
  3. Copy the `curl` examples from the starter pack's README. Send one email with a key, then send it again with the same key.
  4. Open `http://localhost:9210/admin/ledger` in your browser. Compare the two entries, especially `replayed`.
  5. Try a third email with a different key, and a fourth with no key.
  6. Try the order, refund and shipment endpoints, then write what you noticed in `docs/decisions.md`.

**Think about**

- What does the mock world's ledger show for the second email? What if the key had been different?
- What does the mock world forget when it restarts? What does that mean for your later drills?

**Tests to write:** the app starts against a real PostgreSQL test container; a request without a token is rejected in the standard error shape.

**Done when:** a fresh clone starts by following your README alone.

---

## Milestone 2: Define workflows

**Goal:** workflows can be created, edited, checked and published.

**Objectives**

**Study first**

- **JSONB (storing JSON in PostgreSQL):** [Baeldung on storing JSONB](https://www.baeldung.com/spring-boot-jpa-storing-postgresql-jsonb), then [Thorben Janssen on the shorter Hibernate 6 way](https://thorben-janssen.com/?p=3224)
- **Smoke tests:** [MDN's short definition](https://developer.mozilla.org/en-US/docs/Glossary/Smoke_Test), then [Built In's how-to guide](https://builtin.com/software-engineering-perspectives/smoke-testing). Then read `capstone-pack/scripts/smoke_test.py`, which is the one you must pass.
- **SQL basics, if you need them:** search "PostgreSQL official tutorial" and read the first two parts
- **Records and sealed types in Java:** search "Java records tutorial" and "Java sealed interfaces tutorial" on dev.java
- **DTOs and layers:** search "controller service repository pattern Spring Boot"
- **Unit tests in Java:** search "JUnit parameterized tests"

**Steps for each objective**

- [ ] **2.1** The node catalog and four seed workflows load at startup, with the seeds already published. Restarting doesn't duplicate them.

  1. Open `node_catalog.json` and `seed_workflows.json`. On paper, trace the path of `wf_expense_approval` from `entry` to the end.
  2. Create Java records that mirror the JSON. Start with the workflow, then its trigger, limits and nodes. Leave `params` flexible, because every node type has different ones.
  3. Write a test that reads the seed file into those records. Get this working before touching the database.
  4. List what must survive a restart for a workflow, then design your storage and write the migration yourself.
  5. Look up `ApplicationRunner`, which runs code once the app has started. Use it to load the files.
  6. Before saving a seed, check whether its ID already exists. Decide what happens if it does.
  7. Keep the file location in configuration, because it will change once the app runs in Docker.
  8. Check: start the app twice and count the workflows.

- [ ] **2.2** You can create, read, update and list workflows using the exact JSON shape in `seed_workflows.json`.

  1. Read "Fixed Contract" in `API_CONTRACT.md` and write down the exact routes.
  2. Build one route at a time, in this order: create, read one, list, update. Test each with `curl` before the next.
  3. Use the usual three layers. The controller handles HTTP, the service holds the rules and the repository talks to the database.
  4. If you store the definition as JSON, read the JSONB mapping resource first.
  5. Handle the simple failures: unknown ID, an ID that already exists and a body that isn't valid JSON.
  6. Check: create a workflow, read it back and compare it with what you sent.

- [ ] **2.3** New workflows start as drafts, and only published ones can run.

  1. Model the status as an enum, not a loose string.
  2. Set "draft" in the service. Ignore any status the caller sends.
  3. Put the draft-to-published change in one method, so there is a single place that enforces it.
  4. Decide what publishing an already published workflow does, and write it down.
  5. Remember this rule for milestone 3, where triggers must check it.

- [ ] **2.4** Publishing rejects each of these with its own clear message:
  - an unknown node type
  - a missing required parameter
  - a link to a node that doesn't exist
  - an entry node that doesn't exist

  1. Create a validator class that takes a definition and the catalog, and returns a list of problems. Keep it free of HTTP and database code, which makes it easy to test.
  2. Write one failing test per case first. The smoke test's section 3 shows three ready examples.
  3. Implement the checks in this order: type exists, required parameters exist, links point to real nodes, entry exists.
  4. To check links quickly, first collect all node IDs into a set.
  5. Name the node and the problem in each message, such as which node has which unknown type.
  6. Call the validator when publishing, and return a 4xx status in your error shape.

- [ ] **2.5** Loops are allowed.

  1. Draw `wf_runaway` and find its loop.
  2. Confirm your validator only asks "does this node exist?" and never "have I been here before?".
  3. Add a test that publishes a looping workflow. It protects you if you add stricter checks later.

- [ ] **2.6** Validation rules come from the catalog, not from `if` statements per node type.

  1. Look at how the catalog marks parameters as `required` and lists allowed values in `enum`.
  2. Load the catalog into a map from type name to its rules.
  3. For each workflow node, look up its rules and loop over them.
  4. Check: add a made-up node type to a test copy of the catalog. Your validator should support it with no code change.

- [ ] **2.7** Webhook secrets don't appear in API responses.

  1. Find where the secret sits in the seed JSON.
  2. Create a separate response type for the API, instead of returning your stored object directly. This is often called a DTO.
  3. Remove or mask the secret when building the response.
  4. Search your logs for the secret after a create and a list call.
  5. Add a test that fails if a response contains it.

**Think about**

- Which parts of a definition do you need to query, and which can you store whole?
- "Published workflows are frozen", yet a reviewer may "edit and republish" one. What does editing a published workflow do in your design?
- Should validation stop at the first problem or report them all?
- Condition nodes have two exits and others have one. Where does that rule live?

**Tests to write:** one per rejection case, a valid loop that publishes, and all four seeds passing your validator.

**Done when:** `GET /workflows` lists four published seeds, and sections 1 and 3 of the smoke test pass. The other sections will still fail.

---

## Milestone 3: Trigger runs

**Goal:** a request creates a run and returns immediately. Nothing executes yet.

**Objectives**

**Study first**

- **Transactions:** [Spring's page on @Transactional](https://docs.spring.io/spring/reference/data-access/transaction/declarative/annotations.html), then [Baeldung on setup and pitfalls](https://www.baeldung.com/transaction-configuration-with-jpa-and-spring)
- **Webhooks:** search "what is a webhook"
- **State machines:** search "finite state machine explained for developers"
- **Constant-time comparison:** search "timing attack string comparison Java MessageDigest.isEqual"
- **Paging:** search "Spring Data JPA pagination and sorting"

**Steps for each objective**

- [ ] **3.1** The manual route accepts `{"input": {...}}` and returns a `run_id`.

  1. List what a run must remember, using "Read a Run Trace" in `API_CONTRACT.md`. Design your storage from that list and add a migration.
  2. Decide how to create run IDs. A readable prefix plus a random part works well in logs.
  3. Create the route. Find the workflow, check it is published, create the run and return its ID.
  4. Return `202 Accepted`. It means "I have taken this on, but it isn't finished".
  5. Check: trigger `wf_expense_approval` with the body of `pay_102` and find the run in the database.

- [ ] **3.2** The webhook route checks `X-Relay-Secret`, rejects a missing or wrong secret, and needs no bearer token.

  1. Learn what a webhook is: another system calling your URL when something happens. There is no person to log in, so a shared secret proves who is calling.
  2. Allow `/hooks/**` through your security configuration without the token.
  3. Read the header in the controller and compare it with that workflow's secret. Look up `MessageDigest.isEqual` and why it is safer than `equals`.
  4. Give missing and wrong secrets the same response, so a caller learns nothing from the difference.
  5. Unlike the manual route, the whole body is the input. Send both routes to one shared service method.
  6. Decide what happens when the workflow doesn't have a webhook trigger.
  7. Check with `curl`: no secret, wrong secret, right secret.

- [ ] **3.3** Each run keeps its own copy of the workflow as it was when triggered.

  1. Understand why. A run may wait days for approval while someone edits the workflow.
  2. When creating the run, copy the whole definition into it, not just the workflow ID.
  3. From now on, the engine must read only this copy.
  4. Check: trigger a run, change the workflow, then read the run's copy. It should be unchanged.

- [ ] **3.4** The run and its queue entry are saved together, or not at all.

  1. Read about transactions first. A transaction groups several writes so that all happen or none do.
  2. Decide what a queue entry needs to say so that a worker knows what to do and when.
  3. Save the run and its queue entry in one service method marked `@Transactional`.
  4. Learn the common trap: `@Transactional` does nothing when a method calls another method in the same class. It works through a proxy, like the AOP you have practised.
  5. Check: throw an exception between the two saves, and confirm that neither was stored. Then remove it.

- [ ] **3.5** Triggering a draft or unknown workflow gives a clear, distinct error.

  1. Find the suggested status codes in the table in `API_CONTRACT.md`.
  2. Reuse the exceptions from milestone 1.
  3. Give each case its own `code` value, so that a program can tell them apart.
  4. Confirm that a failed trigger leaves no run behind.

- [ ] **3.6** `GET /runs/{id}` and `GET /runs?workflowId=...` work, and new runs show as `queued`.

  1. Design the response from the example in `API_CONTRACT.md`. Include an empty `steps` list for now.
  2. Model the six statuses as an enum, and write the legal moves between them in one place.
  3. Send every status change through that one place, so an illegal move is refused.
  4. Add the list route with a page size limit, because runs grow quickly. Spring Data's `Pageable` helps.
  5. Check: trigger two runs, restart the app and confirm both still show as `queued`.

**Think about**

- What happens if the app dies between saving the run and queueing it?
- The same webhook arrives twice. Is that one run or two? Check the evaluation guide.
- How should you compare secrets, and where might one leak into a log?
- Draw the run state machine using the six statuses in `API_CONTRACT.md`. Which moves are legal, and what enforces that?

**Tests to write:** wrong and missing secrets; editing a workflow after triggering leaves the run's copy unchanged; illegal status changes are refused.

**Done when:** triggers return quickly and leave a `queued` run that survives a restart.

---

## Milestone 4: Execute

**Goal:** simple workflows run from start to finish.

**Study first**

- **Background loops:** [Spring's scheduling guide](https://spring.io/guides/gs/scheduling-tasks/), about 15 minutes
- **A queue in PostgreSQL:** [Neon's step-by-step guide](https://neon.com/guides/queue-system). It shows a sample queue table, so sketch your own first.
- **Strategy pattern in Spring:** [DZone example](https://dzone.com/articles/spring-strategy-pattern) and [Baeldung on injecting several implementations](https://www.baeldung.com/spring-boot-autowire-multiple-implementations)
- **HTTP calls and timeouts:** [Spring Boot HTTP clients](https://docs.spring.io/spring-boot/4.1/how-to/http-clients.html), and search "Spring RestClient timeout"
- **Threads:** search "Java ExecutorService tutorial" and "CountDownLatch test concurrency"
- **WireMock (a fake HTTP server for tests):** search "WireMock Spring Boot getting started"

### 4A. Queue and worker

- [ ] **4.1** A worker loop claims queued runs, separately from request handling.

  1. Get the simplest version working first. Follow the Spring scheduling guide and log a message every second.
  2. Learn `fixedDelay` and `fixedRate`, then choose. Which is safer if one round takes a long time?
  3. Replace the message with "find one queued job and log its run ID".
  4. Mark the job as taken, move the run to `running`, and log that you would execute it.
  5. Keep three parts separate: finding a job, running it and finishing it. You will change each one later.

- [ ] **4.2** Two workers can't claim the same job.

  1. See the problem first. Open two terminals with `psql`. In both, run `BEGIN;` and select the same queued row. Both get it.
  2. Read about row locks, then repeat with `FOR UPDATE`. The second terminal waits.
  3. Repeat with `FOR UPDATE SKIP LOCKED`. With two queued rows, the second terminal skips the locked one and takes the other. That is your queue.
  4. Use this in a repository method. Look up native queries in Spring Data JPA.
  5. Keep the claim short: lock, mark as yours, commit. Do the real work after the commit.
  6. Test with two threads and one job. Exactly one should succeed.

- [ ] **4.3** The app can start as API only, worker only, or both.

  1. Add your own on/off setting for the worker, and another for the API if you want full separation.
  2. Look up `@ConditionalOnProperty`. It creates a bean only when a setting has a certain value.
  3. Put it on the worker's scheduling class.
  4. Start two copies of the app with different settings. If both run a web server, give them different ports.
  5. Check: trigger a run with only the API running. It stays `queued` until you start a worker.

- [ ] **4.4** An unexpected error in one run doesn't stop the worker loop.

  1. Decide where to catch errors. It should surround one run, not the whole loop.
  2. Record the failure on the run and log it with the run ID.
  3. Make sure the job isn't left claimed forever.
  4. Test with a handler that always throws, followed by a healthy run. The second must finish.

### 4B. Templates

- [ ] **4.5** `{{trigger.body.x}}` and `{{nodes.id.output.y}}` resolve at any depth, including inside nested objects.

  1. Build this as a plain class with no Spring and no database. Its input is a value and the run's data. Its output is the resolved value.
  2. Start with one test: a whole string that is a single reference.
  3. Add text around the reference, then two references in one string.
  4. Learn enough regular expressions to find `{{` and `}}`. Test patterns on a regex website first.
  5. Split the path on dots and walk the JSON one level at a time.
  6. Handle nested values by calling the same method for each item in a map or list. This is recursion.
  7. Check: resolve every template in the four seed workflows using the sample payloads.

- [ ] **4.6** A reference that can't be resolved fails the step and names the missing path.

  1. Create a specific exception that carries the full path.
  2. Throw it when a path part doesn't exist. Never return an empty string.
  3. Decide whether a value that exists but is `null` counts as missing, and test your choice.
  4. Check that the path appears in the run's error.

- [ ] **4.7** Only path lookups are supported: no expressions or filters.

  1. Define which characters a path may contain.
  2. Reject anything else with a clear message.
  3. Avoid ready-made expression engines such as SpEL. They can run code, and your templates contain outside input.
  4. Resolve each string once. Don't resolve the result again, because customer text could contain `{{...}}`.

### 4C. Nodes

- [ ] **4.8** `condition`, `delay`, `notify` and `http_request` work as the catalog describes.

  1. Read the strategy pattern resource. The idea is one interface and one class per node type.
  2. Design the interface. What does a handler need to receive, and what should it return? A result may be "finished with this output" or "wait until later".
  3. Let Spring inject all handlers as a list, then turn it into a map from type to handler.
  4. Build `condition` first, because it has no outside calls. Read its `notes` in the catalog.
  5. Build `notify` next, then `http_request`, then `delay`.
  6. Write the engine's step loop: find the current node, resolve its parameters, call its handler, save, choose the next node.
  7. Check with `wf_expense_approval` and payload `pay_102`.

- [ ] **4.9** Each step saves its resolved input, output, status, attempt and timing before the run moves on.

  1. List what a step record needs, using the trace example in `API_CONTRACT.md`. Design it and add a migration.
  2. Remember that a loop visits the same node more than once. How will you tell the visits apart?
  3. Save the finished step and move the run to its next node in one transaction.
  4. Keep the outside call out of that transaction. An open transaction holds a database connection, and a slow call would use them all up.
  5. Return the steps in order from `GET /runs/{id}`.
  6. Check that you can explain exactly what happened in a run from the trace alone.

- [ ] **4.10** Every outgoing call has a timeout.

  1. Learn the two kinds. A **connect timeout** limits how long you wait to reach the server. A **read timeout** limits how long you wait for its answer.
  2. Build one HTTP client for the mock world with Spring's `RestClient`, and set both timeouts.
  3. Put the values in configuration. Setting names differ between Spring Boot versions, so check the documentation for yours.
  4. Check: set the mock world to `{"latency_ms": 3000}` with a one-second read timeout. The step should fail quickly. Set the latency back to 0 afterwards.

- [ ] **4.11** The mock world's address comes from configuration.

  1. Use the settings class from milestone 1. `notify` should build its URL from it.
  2. `http_request` nodes carry a full URL in the workflow. Find the two seeds that do this.
  3. Decide how those will work when the worker runs in a container, where `localhost` means the container itself. Write the choice down now, and build it by milestone 9.

**Think about**

- How long should a database transaction stay open while a node makes an HTTP call?
- `amount_usd` arrives as a number, but `right` is the string `"100"`. What should `greater_than` do? What if one side isn't numeric?
- Customer text could itself contain `{{...}}`. Should that be resolved?
- Two seed workflows contain `http://localhost:9210` in the definition. What will that mean once the worker runs in Docker?

**Tests to write:** nested, missing and null template paths; every comparison operator, including bad input; two workers competing for one job; a full run against a fake mock world.

**Done when:** `wf_expense_approval` with payload `pay_102` succeeds, and the ledger shows one email.

---

## Milestone 5: Recover

**Goal:** force-killing the worker never loses a run or repeats an action. This is the heart of the project, so take your time.

**Objectives**

**Study first**

- **Why retries need idempotency:** reread [Stripe's article](https://stripe.com/blog/idempotency), now with crashes in mind
- **Leases, locks and fencing tokens:** [Martin Kleppmann's article](https://martin.kleppmann.com/2016/02/08/how-to-do-distributed-locking.html). It is advanced, so focus on the diagrams of a paused client.
- **Leases in a PostgreSQL queue:** [Encore's article](https://encore.dev/articles/postgres-job-queue-skip-locked) and [what happens when a worker crashes](https://www.vincentschmalbach.com/building-a-queue-with-postgresql-skip-locked/). Both contain sample designs, so try yours first.
- **Durable execution (the name for what you are building):** [DBOS on PostgreSQL queues](https://dbos.dev/blog/making-postgres-queues-scale)
- **Delivery guarantees:** search "at-least-once vs exactly-once delivery"

**Steps for each objective**

- [ ] **5.1** A job held by a dead worker becomes available again without manual help.

  1. Reproduce the problem. Start a run, force-kill the worker and restart it. The job is still marked as taken, so nothing picks it up.
  2. Read about leases. A lease is a claim that expires, like a library loan.
  3. When claiming a job, also record who took it and until when.
  4. Change your "find a job" query so that it also accepts jobs whose claim has expired.
  5. Use the database's clock for these times, so that two machines with different clocks still agree.
  6. Choose a lease length and write down why. What goes wrong if it is too short, or too long?
  7. Check: kill the worker, wait for the lease to expire and watch a new worker take the job.

- [ ] **5.2** A resumed run continues after its last completed step.

  1. On paper, draw a run with three steps and mark a crash after step two. Which saved facts tell you where to continue?
  2. Make the engine choose its starting point from saved data every time, not only after a crash. Then "resume" and "start" are the same code.
  3. Before running a node, check whether that visit is already recorded as completed.
  4. Test by saving a half-finished run directly in the database and starting the worker.
  5. Confirm that completed steps didn't run again by reading the mock world's ledger.

- [ ] **5.3** Every action that changes the outside world sends an idempotency key.

  1. Use the catalog's `side_effect` flag to find these nodes. Read the note on `http_request`, because a GET doesn't change anything.
  2. Create the key in the engine and pass it to the handler. Handlers shouldn't invent their own.
  3. Send it as the `Idempotency-Key` header.
  4. Save it on the step, so that it shows in the trace.
  5. Check the ledger: every email, message, refund and shipment should have a key.

- [ ] **5.4** That key is the same across retries and restarts, but different for each pass of a loop.

  1. Write down the parts you could build a key from: run, node, attempt number, visit number, random value.
  2. For each part, ask two questions. Does it stay the same on a retry? Does it change on the next loop pass?
  3. Keep only the parts that give the right answer to both.
  4. Make sure the visit number is saved before the call, so that a restarted worker calculates the same key.
  5. Test all three cases: a retry, a restart and a second loop pass.

- [ ] **5.5** A crash during a delay doesn't lose the run, and the delay doesn't restart from zero. The brief allows a plain sleep, but a saved wake-up time is sturdier.

  1. Notice the problem with `Thread.sleep`: the only record of the wait is in memory, and the worker can do nothing else.
  2. Instead, calculate the time the run should wake up and save it.
  3. Release the job, so that the worker is free for other runs.
  4. Make "find a job" ignore jobs whose wake-up time hasn't arrived.
  5. When the run wakes, mark the delay as completed and go to the next node.
  6. Check: kill the worker 10 seconds into the 20-second delay and restart it. The total wait should still be about 20 seconds.

- [ ] **5.6** A slow worker that is still alive doesn't have its job taken by another.

  1. Picture it: the lease lasts 30 seconds, but one step takes 40.
  2. Read about heartbeats. The worker extends its lease regularly while it is working.
  3. Decide when to renew, such as between steps or on a timer. Compare that with your longest timeout.
  4. Prepare for the worst case, where a worker freezes, loses its lease and then wakes up. Read about fencing tokens.
  5. When saving a result, check that this worker still owns the job. If not, throw the result away.
  6. Test by claiming a job, letting the lease expire, claiming it with a second worker and then saving from the first.

**Think about**

- List every point where the worker could die during one step. For each, what is saved, what has happened outside, and what happens on restart?
- An email was sent, but the worker died before saving that. How can the restarted worker tell? Does it need to?
- When must the key be decided so that it survives a crash?
- If a worker loses its claim but keeps running, what stops it from saving results?
- "Exactly once" is a strong claim. Which part does your engine guarantee, and which part depends on the receiver?

**Tests to write:** resume after a crash before the call, after the call, and after the save; key stability across retries; different keys across loop passes.

**Done when** this drill passes:

1. Reset the mock world with `POST /admin/reset`, and don't restart it during the drill.
2. Trigger `wf_slow_fulfillment` with the body of `pay_201`.
3. Wait for the confirmation email, then force-kill the worker during the 20-second delay (`kill -9`, not a normal stop).
4. Restart the worker and let the run finish.
5. Run `python3 capstone-pack/scripts/duplication_check.py`. It should report PASS with no missing-key warning.

Repeat the drill with a kill between an outside call and its save. A temporary pause or breakpoint there makes the timing easy.

---

## Milestone 6: Control

**Goal:** the engine keeps runs safe, whatever a workflow or a model says.

**Study first**

- **Timeouts, retries, backoff and jitter:** [Amazon Builders' Library](https://aws.amazon.com/builders-library/timeouts-retries-and-backoff-with-jitter). If you read only one resource here, choose this.
- **Optimistic locking:** [Baeldung on JPA optimistic locking](https://www.baeldung.com/jpa-optimistic-locking)
- **Optimistic and pessimistic locking side by side:** [example project with tests](https://github.com/umur/jpa-locking)
- **Race conditions:** search "race condition check then act Java"
- **HTTP status codes:** search "MDN HTTP response status codes"

### 6A. Failures and limits

- [ ] **6.1** Temporary failures retry with increasing delays, and permanent ones don't.

  1. Do the sorting exercise under "Think about" first.
  2. Give failures a type in your code: temporary or permanent. Decide this where the call is made, because that is where you know the cause.
  3. Choose a maximum number of attempts and a starting delay. Double the delay each time, up to a limit.
  4. Add jitter, which is a small random amount, so that many runs don't all retry at the same moment.
  5. Save the next attempt time and release the job. This is the same idea as your delay node.
  6. Reuse the same idempotency key on every attempt.
  7. Check: set the mock world to `{"mode": "down"}`, watch the retries, then set it back to `ok`.

- [ ] **6.2** When retries run out, the run ends `failed` with the cause recorded.

  1. Compare the attempt count with the maximum before scheduling another retry.
  2. Save the final error on both the step and the run, including which node failed.
  3. Write the message for a person who has never seen your code.
  4. Remove internal details and secrets from it.
  5. Check: leave the mock world down until a run fails, then read the trace.

- [ ] **6.3** The engine checks `limits.max_steps` before every step, and the failure reason names the cap.

  1. Count every node execution, including repeat visits to the same node.
  2. Save the count with the run, so that a restart doesn't reset it.
  3. Read the limit from the run's own copy of the workflow.
  4. Do the check in the engine loop, before the handler is called.
  5. Decide what happens when a workflow has no limit. A safe default is better than none.
  6. Check with `wf_runaway`: exactly 12 steps, then `failed`.

- [ ] **6.4** Cancelling follows `API_CONTRACT.md` for queued, running, waiting and finished runs.

  1. Read section 5 of `API_CONTRACT.md` and make a small table: current state, result, status code.
  2. Handle the easy states first: queued, waiting and finished.
  3. For a running run, the API can't stop another process directly. Save a cancel request, and have the engine check for it between steps.
  4. Let the step in progress finish.
  5. When a waiting run is cancelled, close its pending approval too.
  6. Write one test per row of your table.

### 6B. Approvals

- [ ] **6.5** An `approval` node pauses the run as `waiting_approval` without occupying the worker.

  1. List what an approval must remember, using section 4 of `API_CONTRACT.md`. Design it and add a migration.
  2. In the handler, create the pending approval and return your "wait" result.
  3. In one transaction, save the approval, mark the step as waiting and change the run's status.
  4. Release the job without scheduling another. Only a decision should wake this run.
  5. Build `GET /approvals?status=pending`.
  6. Consider a crash just after the approval was created. How do you avoid making a second one?
  7. Check with payload `pay_101`. The run should wait, and other runs should still execute.

- [ ] **6.6** Approving resumes the run, and rejecting ends it as `cancelled`. Who decided and when are saved.

  1. Build the approve and reject routes.
  2. When approved, do three things in one transaction: save the decision, complete the waiting step and queue the run again.
  3. When rejected, save the decision and end the run.
  4. Record who decided. With one shared token, a fixed name is acceptable.
  5. Check that the resumed run starts at the node after the approval.

- [ ] **6.7** An approval can be decided only once, even if two people click together.

  1. Picture two requests that both read "pending" at the same moment and both write a decision. This is a race condition.
  2. Read about optimistic locking. Each record has a version, and saving fails if someone changed it first.
  3. Compare it with an update that only succeeds while the status is still pending. Choose one.
  4. Return `409 Conflict` to the request that loses.
  5. Test with two threads deciding the same approval. One succeeds, one gets a conflict and the run is queued once.

- [ ] **6.8** `order_action` runs only if an approval was granted earlier in the same run. The engine checks this from saved records.

  1. Build the `order_action` handler using its catalog entry.
  2. Put the check in the engine, before the handler is called, so no handler can forget it.
  3. Look for an approved record that belongs to this run. An approval from another run must not count.
  4. If there is none, fail the step with a clear reason. Treat it as permanent and don't retry.
  5. Test it by publishing a workflow with only an `order_action`. The ledger should show no refund.

- [ ] **6.9** The sensitive-node rule comes from the catalog's `requires_approval` flag.

  1. Find the flag in `node_catalog.json`.
  2. Have the engine read the flag instead of comparing the type name with `order_action`.
  3. Test with a made-up sensitive node type in a test catalog. It should be blocked without any engine change.

**Think about**

- Sort these into temporary or permanent: timeout, 503, 500, 400, 404, 409, a missing template value.
- Does a retry count towards the step cap?
- Where does the retry wait happen, and does it survive a restart?
- Someone publishes an `order_action` with no approval node, or with the approval on the other branch. What happens at publish, and at run time?

**Tests to write:** error sorting; retry then success; the cap; double approval; cancelling in each state; an unapproved `order_action` being blocked.

**Done when**

- `wf_runaway` stops at step 12 with a reason naming the cap.
- With the mock world at `{"fail_rate": 0.3}`, retries carry most runs to completion and the ledger shows no duplicates.
- With `{"latency_ms": 3000}` and a shorter timeout, calls time out and retry. Set the latency back to 0 before retries run out: the run completes, and the ledger shows replays instead of duplicates.
- A paused run finishes on its original definition after the workflow is edited.
- The full smoke test passes. It doesn't use AI nodes.

---

## Milestone 7: Add AI

**Goal:** a model can choose a branch but can't break the rules.

**Objectives**

**Your AI learning path**

You don't need maths or machine learning for this milestone. You need to understand one idea: a model is a service that takes text and returns text, and you can't fully trust what it returns. Work through these stages before writing Relay code.

1. **Learn the idea.** Watch Andrej Karpathy's one-hour [Intro to Large Language Models](https://www.youtube.com/watch?v=7xTGNNLPyMI) or read this [first chapter written for developers](https://nostarch.com/download/samples/developers-guide-to-ai_chapter-1.pdf). Then explain these words in one sentence each:
   - **Large language model (LLM):** a program that writes text by repeatedly predicting what comes next.
   - **Prompt:** the text you send.
   - **Token:** a piece of a word. Models read, limit and charge by tokens.
   - **Hallucination:** a confident answer that is wrong.
   - **Temperature:** a setting for how varied the answers are. Use a low value for classification.
2. **Play without code.** Open Google AI Studio and paste the prompt from the `classify` node in `wf_support_triage`, with the message from `pay_001`. Send it five times. Do the answers always have the same format?
3. **Make your first API call.** Create a key in AI Studio and store it as an environment variable. Send the REST `curl` example from the [Gemini structured output page](https://ai.google.dev/gemini-api/docs/generate-content/structured-output). Find the answer and the token counts in the response. Free-tier limits and model names change, so check the current ones there.
   - **Alternative:** Ollama runs a model on your own computer with no key. It needs enough memory and is slower.
   - Send only the sample payloads, never real customer or work data.
4. **Learn JSON Schema.** Do the official [step-by-step lesson](https://json-schema.org/learn/getting-started-step-by-step). A schema describes what valid JSON must look like, much as a TypeScript type does, but it is checked while the program runs.
5. **Get structured output.** Repeat stage 3 with the triage workflow's schema. Compare it with the answers from stage 2.
6. **Try to break it.** Send `pay_inject_001` and `pay_inject_002`. Then read OWASP's [prompt injection page](https://genai.owasp.org/llmrisk/llm01/) and [prevention cheat sheet](https://cheatsheetseries.owasp.org/cheatsheets/LLM_Prompt_Injection_Prevention_Cheat_Sheet.html). You will see why Relay's real protection is the engine, not the prompt.

**More for the code**

- **Validating in Java:** [Baeldung on JSON Schema](https://www.baeldung.com/introduction-to-json-schema-in-java). It uses an older version of the library, so follow its ideas and check the [library's page](https://github.com/networknt/json-schema-validator) for current class names.
- **Adapter pattern:** search "adapter design pattern refactoring guru"

**Steps for each objective**

- [ ] **7.1** The engine uses an interface you own, with no provider-specific code outside the `ai` package.

  1. Finish the learning path above first.
  2. Describe in words what the engine needs: "give me a prompt and a schema, and I get back text and token counts". Turn that into a small interface.
  3. Write the real version with `RestClient`, as you did for the mock world. An AI provider is just another HTTP API.
  4. Translate provider errors into your own temporary and permanent types inside this package.
  5. Build an `ai` node handler that uses only your interface.
  6. Check: search your code for the provider's name. It should appear only in the `ai` package and in configuration.

- [ ] **7.2** Tests use a fake model and need no network or API key.

  1. Write a second version of your interface that returns answers you prepare in the test.
  2. Let it return a list of answers in order, such as a bad one and then a good one.
  3. Let it record the prompts it received, so that you can check the repair prompt.
  4. Let it fail or time out on request.
  5. Check: turn off your internet connection and run the tests.

- [ ] **7.3** Output is checked against the node's `output_schema` before anything else can use it.

  1. Read the `output_schema` in `wf_support_triage` and explain each line to yourself.
  2. Add the networknt `json-schema-validator` library. Its 3.x versions work with Jackson 3, and its 2.x versions with Jackson 2. Check which Jackson your project uses.
  3. Practise in a test, without AI: validate one good and one bad piece of JSON, and print the errors.
  4. In the handler, do two separate steps: turn the text into JSON, then validate it. Either can fail.
  5. Save the output only if both succeed.
  6. If the provider offers structured output, use it. Keep your own check anyway, because the engine shouldn't rely on a provider's promise.

- [ ] **7.4** Invalid output gets one more try that includes the validation error. A second failure fails the step.

  1. Build the repair prompt from three parts: the original prompt, the bad answer and the validation error.
  2. Send it once, then check the new answer in the same way.
  3. If it fails again, fail the step as permanent and record the validation error.
  4. Keep this separate from network retries. A timeout means "try the same thing again". A bad answer means "ask differently".
  5. Show both attempts in the trace.
  6. Test with your fake model: bad then good, and bad then bad.

- [ ] **7.5** Token counts are saved for every AI step, including the repair attempt.

  1. Look at a raw response from your provider and find the token counts. They are often called `usage`.
  2. Add them to what your interface returns.
  3. Save prompt tokens and answer tokens separately, because providers usually price them differently.
  4. Add the counts from both attempts together.
  5. Check: compare the prompt tokens for a short message and a long one.

- [ ] **7.6** Model calls have a timeout, and API keys never appear in traces or logs.

  1. Give the model its own client with a longer read timeout than the mock world. Answers can take several seconds.
  2. Compare that timeout with your lease length from milestone 5.
  3. Load the key from an environment variable and send it in a header, not in the URL. URLs often end up in logs.
  4. Fail at startup with a clear message if AI is turned on but the key is missing.
  5. Check: cause a failure with a wrong key, then search your logs and the trace for that key.

**Think about**

- How is "invalid output" different from "provider unavailable"? Should they share a retry policy?
- What if the model wraps valid JSON in Markdown or adds a sentence before it?
- Assume the injection fully succeeds and the model says whatever the attacker wants. What is the worst that can happen in your system?
- `pay_inject_002` targets the summary, which gets posted to `#support`. Is that a risk? What could you do about it?

**Tests to write:** valid output; invalid then repaired; invalid twice; provider timeout; an injected refund that still stops at approval.

The pack's `mock_provider.py` replies in plain prose, not JSON. It suits failure tests, but you need your own fake for successful ones.

**Done when**

- `pay_001` reaches `#support` and `pay_002` pauses for approval.
- `pay_inject_001` changes nothing on the order before a human decides.
- `pay_inject_002` sends messages only to targets set in the workflow.

---

## Milestone 8: Build the console

**Goal:** someone can follow and operate a run without reading JSON. You know this stack, so keep it small.

**Objectives**

**Study first**

- **RADIO:** [the original article](https://greatfrontend.com/system-design/framework) and its [cheatsheet](https://www.greatfrontend.com/front-end-system-design-playbook/cheatsheet)
- **What interviewers look for:** [evaluation axes](https://www.greatfrontend.com/system-design/evaluation-axes)
- **TypeScript:** [the official handbook](https://typescriptlang.org/docs/handbook/intro) for the language, and [React's TypeScript page](https://react.dev/learn/typescript) for props, hooks and events. Keep the [React TypeScript cheatsheet](https://github.com/typescript-cheatsheets/react) open while you code.
- **TanStack Query:** the [official docs](https://tanstack.com/query/latest/docs/framework/react/guides/polling). Start with the polling guide, which shows how to stop when a job finishes. Then read "Mutations" and "Invalidation from Mutations" in the same menu, for the approval buttons.
- **CORS on the backend:** search "Spring Security CORS configuration"

**Plan the console with RADIO**

RADIO is a five-step way to design a frontend before building it. It is mostly used in system design interviews, so using it here also gives you a finished example to talk about. Write one short section per letter in `docs/console-design.md`.

1. **R: Requirements.** Decide what you are building and for whom.
   - Users: who watches runs, and who approves them?
   - Must do: list the actions from this milestone's goal.
   - Quality needs: how fresh must a run's status be? How large can a trace get?
   - Out of scope: write it down too, such as a drag-and-drop builder.
2. **A: Architecture.** Draw boxes and arrows for the main parts: pages, shared components, query cache, API client and backend. Give each box one job. Show which part talks to the server.
3. **D: Data model.** List the data the browser holds, where it comes from and which component uses it. Split it into three kinds: server data (runs, approvals), URL data (filters, selected run) and local UI data (an open panel). For each, decide whether it needs TanStack Query, React Router or plain state. Do you need Zustand at all?
4. **I: Interface.** Define the contracts. For the API, note each route, its input, its output and its errors. For your main components, note the props and events. Start with the step trace and the approval card.
5. **O: Optimisations.** Choose the two or three that matter here, and explain why. Good candidates are smart polling, long traces, safe display of untrusted text, accessibility of the approve and reject buttons, and handling a decision made by someone else.

Do R first and O last. In an interview, say which letter you are on, and link each optimisation back to a requirement.

**Steps for each objective**

- [ ] **8.1** Pages for workflows, run history, run detail and pending approvals.

  1. Set up Vite with React, TypeScript, React Router, TanStack Query and Tailwind, as you normally would.
  2. Decide how the browser reaches the API. Use a Vite proxy in development, or look up CORS in Spring Security.
  3. Build a typed API client that sends the token. A demo token in the browser is fine locally, but list it under known limitations.

- [ ] **8.2** Run detail shows each step's input, output, status, attempts, timing and tokens, and makes the chosen branch clear.

  1. Use execution order as the list key, not the node ID, because loops repeat nodes.
  2. Keep large JSON collapsed by default.
  3. For condition steps, show the comparison, its result and the node it led to.

- [ ] **8.3** Approve and reject update the page, and handle "already decided" gracefully.

  1. Wait for the server before showing the decision, then refresh the approvals and the run.
  2. Treat a 409 as "someone else decided this", not as a crash.

- [ ] **8.4** Active runs refresh by themselves, and finished runs stop refreshing.

  1. Give `refetchInterval` a function that looks at the run's status.
  2. Return `false` for finished statuses. Keep that list in one place.

- [ ] **8.5** Loading, empty and error states exist.

  1. Cover all three on each page.
  2. Show the message from your API's error shape.

**Think about**

- How do you show a run that visited the same node four times?
- Trace data includes text written by strangers. How do you display it safely?
- Which updates can be optimistic, and which must wait for the server?

**Tests to write:** the approval flow, including a conflict; polling stops when a run ends.

**Done when:** you can run the whole demo from the console, apart from triggering runs and killing the worker.

---

## Milestone 9: Verify and publish

**Goal:** a stranger can run Relay and believe your claims.

**Objectives**

**Study first**

- **GitHub Actions:** [Java with Maven tutorial](https://docs.github.com/en/actions/tutorials/build-and-test-code/java-with-maven)
- **Compose for several services:** search "Docker Compose networking" and "Docker Compose healthcheck depends_on"
- **API documentation:** search "springdoc-openapi getting started"
- **Diagrams in a README:** search "GitHub Mermaid diagrams"
- **Secret scanning:** search "gitleaks scan git history"

**Steps for each objective**

- [ ] **9.1** One command starts the full stack from a fresh clone.

  1. Write a multi-stage Dockerfile for the backend. You have done this before with `eclipse-temurin`.
  2. Add the API, worker, console and mock world to `docker-compose.yml`. The API and worker use the same image with different settings.
  3. Inside Compose, containers reach each other by service name. The database host becomes `db`, not `localhost`.
  4. Apply your milestone 4 decision about the `localhost:9210` addresses in the seeds.
  5. Add a health check to the database, and make the API and worker wait for it. Look up `depends_on` with `condition: service_healthy`.
  6. Check: clone into a new folder, follow only your README and run `docker compose up --build`.

- [ ] **9.2** GitHub Actions runs all tests on every push.

  1. Learn the idea. GitHub starts a clean machine, follows your steps and reports pass or fail. This is called continuous integration.
  2. On GitHub, open the Actions tab and choose the "Java with Maven" template.
  3. Change the Java version to yours, and set the working folder to `backend`.
  4. Testcontainers needs Docker, which GitHub's `ubuntu-latest` machines already include.
  5. Add a second job for the console: install, type-check, test and build.
  6. Check: push a branch with a deliberately failing test, see it turn red, then fix it.

- [ ] **9.3** The README covers setup, API, architecture, state machine, recovery design and known limitations.

  1. Write the setup first: what to install, which settings to fill in and which command to run.
  2. Turn `docs/decisions.md` into the architecture and recovery sections.
  3. Draw the architecture and state machine with Mermaid, which GitHub displays from text.
  4. Generate API documentation with springdoc-openapi, and link to it. Check that its version supports yours of Spring Boot.
  5. Describe one crash in detail and explain how Relay survives it. This is your strongest section.
  6. Be honest under known limitations.

- [ ] **9.4** `docs/verification.md` holds the smoke test output, the duplication check, where you killed the worker, and the injection results.

  1. Start with a clean database and a reset mock world.
  2. Run the smoke test and paste its full output, not a summary.
  3. Repeat the drill from milestone 5. Note the step at which you killed the worker.
  4. Run both injection payloads. Record the run's status and the ledger entries.
  5. Add the exact commands, so that others can repeat them.

- [ ] **9.5** No secrets exist anywhere in the git history.

  1. Check that `.env` was never committed with `git log --all -- .env`.
  2. Run a secret scanner such as gitleaks over the whole history.
  3. If a real key was ever pushed, cancel it at the provider first. Deleting the file isn't enough, because the history keeps it.
  4. The `whsec_...` values in the seed file are public demo data and can stay.

- [ ] **9.6** The video shows a trigger, AI branching, an approval, a crash and resume, an injection attempt and the step cap.

  1. Write a short script using "Recommended Demo Flow" in the starter pack's problem statement.
  2. Practise the crash and resume twice, because timing matters.
  3. Keep the console and the mock world's ledger visible side by side.
  4. Before showing each result, say what you expect to happen and why.
  5. Hide your API key and `.env` file.

**Think about:** what breaks first with ten workers, or a million runs? Put honest answers under known limitations.

**Done when:** someone else has followed your README successfully.

**If you want more afterwards:** the starter pack rates the plain-English workflow compiler as the most valuable extra. Start it only once everything above is ticked.

---

## Working with Claude Code

Put `CLAUDE.md` in the root of your repository. It tells Claude Code to review and guide without writing code unless you ask.

1. Answer the "Think about" questions first.
2. Build on a branch per milestone, in small commits.
3. Tick the objectives and run the "Done when" check yourself.
4. Ask for a review, fix what matters, then ask again before merging.

Prompts you can use:

- **Before coding:** "I'm starting milestone 5. Here is my plan. What have I missed?"
- **When stuck:** "Give me a hint about why this run resumes twice. No code."
- **For a review:** "Review milestone 4 against GUIDE.md. My branch is ready."
- **After a review:** "Quiz me on milestone 5 as an interviewer would."
- **When you do want code:** "Show me the code for this one part."
