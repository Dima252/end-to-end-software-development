# EX4 Part I – Spring Boot Evolution: work plan

The guide (`docs/EX4 - Part I - Spring Boot Evolution.docx`) and the REST contract (`docs/workshop-server-openapi.yaml`) are the source of truth; this plan only orders the work. Submission date: 16.1.2027. Part II (JPA, PostgreSQL) is a separate document and is not planned here.

## Workflow per stage

1. Present every architecture decision of the stage and wait for approval.
2. Implement. `mvnw clean install` must pass at every commit.
3. One commit per stage, pushed to `origin main` right away. README and CLAUDE.md are updated in the stage that changes what they describe.

The submission tag `EX4-Spring-boot-Evolution` is placed only when we decide to submit.

## Why this order

- The logic comes first (stage 1), while the EX3 command line program and tester 3.0 are still in the build. Tester 3.0 then shows that the new operations broke nothing old.
- The move to Spring Boot (stage 2) replaces the program, the uber jar and the logging setup at once. It has no REST API yet, so problems with the build or the libraries are not mixed with problems in the controllers.
- The REST layer (stage 3) ends with tester 4.0 in the build. From then on every commit needs `RESULT: ALL OK`.

## Decisions (approved 2026-12-27)

### Build
- **Spring Boot 3.5.16** (latest 3.5.x; the guide asks for 3.5.x although 4.x exists). `spring-boot-dependencies` is imported into the root `dependencyManagement`, with `spring-boot.version` as a property. It manages Spring 6.2.19, the version we already use.
- Our own versions of Spring, Log4j, JUnit and jakarta.annotation are removed, and the BOM decides. Log4j goes from 2.26.1 to 2.24.3 and JUnit from 6.1.3 to 5.12.2. Commons Validator and Commons CSV are not in the BOM and keep their properties.
- **One JSON library: Jackson 2.21** (`com.fasterxml.jackson`), from the BOM. `ExportManager` and `JsonExportTest` move from Jackson 3 to 2. Keeping both is risky: Jackson 3.2.4 is built for `jackson-annotations` 2.22, and the Boot 3.5 BOM manages the 2.21 line.
- **Logging: keep Log4j 2.** `spring-boot-starter-logging` is excluded from every starter, including the test starter, and `spring-boot-starter-log4j2` is added. The code does not change. `log4j2.xml` is removed: Boot's default format is used, with levels set by `logging.level.*`.
- `commons-logging` is excluded from Commons Validator, because Spring's own `spring-jcl` has the same classes.
- `maven.compiler.parameters=true` in the root.
- `app` gets the starters `web`, `validation`, `actuator` and `log4j2`, plus `spring-boot-starter-test` (test scope).
- `spring-boot-maven-plugin` (`repackage`) builds `app/target/workshop-server.jar`. It replaces the assembly plugin. We import the BOM and have no Boot parent, so the plugin's version and its execution are written explicitly.

### Tester 4.0 in the build
- A JUnit test in `app` starts the server on a random free port (`@SpringBootTest`, `RANDOM_PORT`), runs `java -jar lib/workshop-tester-4.0.jar http://localhost:<port>` as a separate process and expects exit code 0. A random port means a busy 8080 cannot fail the build.
- The tester is started from `lib/`, not as a Maven dependency. The guide asks to install only the API jars, so a dependency on the tester could break the build on the grader's machine.
- This test runs the compiled classes. The packaged jar is tested by hand on port 8080 in stages 3 and 7.

### Packages and classes
| Module / package | Classes |
|---|---|
| `model-impl` | `StudentImpl` gets its preferences (a set of workshop ids); `TeamImpl` can release its students |
| `logic-impl` `...impl.exception` (new, public) | `NotFoundException`, `ConflictException`, `RuleViolationException`, all subclasses of `IllegalArgumentException` |
| `logic-impl` `...impl.logic` | the EX3 managers, plus `DeleteManager` for both delete operations |
| `logic-impl` `...impl.repository` | the interface gets `deleteWorkshop` and `deleteTeam` |
| `app` `...impl.app` | `WorkshopServer` (`@SpringBootApplication`), replaces `Main` |
| `app` `...impl.app.controller` | `InstructorController`, `WorkshopController`, `StudentController`, `TeamController`, `ExportController` |
| `app` `...impl.app.dto` | request and response records, `PageResponse<T>`, `DtoMapper` |
| `app` `...impl.app.error` | `ApiExceptionHandler` (`@RestControllerAdvice`) |
| `client` (new module) `...impl.client` | `Main` |

- `WorkshopServer` scans `patmal.workshops.student.impl` through `scanBasePackages`, because it is itself in the `app` sub-package.
- **`DeleteManager`**: deleting a workshop needs the workshop, team and student rules together. `TeamManager` already depends on `WorkshopManager`, so putting the cascade in `WorkshopManager` would make a circular dependency, which constructor injection refuses.

### Logic
- **Which exception means what:**

| Failure | Exception | Status |
|---|---|---|
| wrong input: null, invalid e-mail, the same id twice | plain `IllegalArgumentException` | 400 |
| unknown id, or an object of another system | `NotFoundException` | 404 |
| id taken, workshop already has an instructor, student already in a team | `ConflictException` | 409 |
| team size, instructor limit, workshop without an instructor | `RuleViolationException` | 422 |

- **`createTeam` checks in the order 400 → 404 → 409 → 422**, all before any change. Today it checks the rules first, so a team with too many students and an unknown id would answer 422 instead of 404.
- **Behaviour change:** a workshop's instructor can no longer be replaced (409), also not by the same instructor. Three EX3 tests (`reassociateWorkshop`, `associateTwice`, `instructorDerivedLive`) expect the opposite and are replaced by one. This also closes the EX3 gap where moving a workshop could take an instructor over the limit.
- **Preferences** are stored once, in the student. `getStudentsInterestedInWorkshop` is computed from them, so the two sides can never disagree.
- **Lookups** keep their contract (`null` or an empty list for an unknown id). The controller turns `null` into 404, and checks that the instructor or workshop exists before it lists the students.
- **The limits for persons** (id pattern, name not blank and at most 100, e-mail at most 254) are checked in the managers as well as on the DTOs. CSV lines never pass through a DTO, and the contract says each line is treated as if sent to `POST /api/students`.
- **`ImportManager` must keep the exception type.** Today it wraps every failure in a new `IllegalArgumentException`, so a taken id in a CSV line would be 400 instead of 409.

### Concurrency
- All methods of `WorkshopSystemImpl` are `synchronized`.
- That alone is not enough: the facade returns live objects, and the mapper would read them after the lock is released, while another request changes them. So each controller method does the call **and** the mapping inside `synchronized (system)`, which is the same lock.
- Part II replaces this with database transactions.

### REST layer
- DTOs are records with exactly the fields of the contract. `DtoMapper` reads `teamId` from `StudentImpl.getTeam()`, because the `Student` interface has only the team's name.
- Strict JSON: unknown fields are refused, and so are `1.7` or `"4"` where the contract has an integer, a number where it has a text, and anything after the document. By default Jackson would accept all of these silently. A number for a text has no property, so `JsonConfig` (`...impl.app.config`) sets it.
- The same id twice in a list is also checked on the DTO (`@UniqueElements`): the controller looks up the workshop before it calls `createTeam`, so otherwise an unknown workshop (404) would hide the wrong request (400).
- Lists: everything in one page, `page`, `size` and `sort` ignored (allowed in Part I).
- Export and import go through the file operations of the Java API with a temporary file that is always deleted.
- `ApiExceptionHandler` extends `ResponseEntityExceptionHandler`. Validation failures get an `errors` array. An unexpected exception is a 500 with a general text, and the details go only to the log.

### Configuration and Actuator
- One `application.properties`, in `app`. The file in `logic-impl` and the `@PropertySource` are removed. The bridge keeps working with the defaults in `@Value`.
- Profile `dev`: port 8081, and `debug` for our packages and Spring's web layer.
- `info.app.name=workshop-server`; `info.app.version` is filled in from the Maven version by resource filtering (`@project.version@`). Without the Boot parent, the `@` delimiter has to be configured. `management.info.env.enabled=true` is needed for `info.app.*` to appear.
- Only `health`, `info` and `metrics` are exposed, and the discovery page `/actuator` is switched off.

### Client and Postman
- `client` uses `java.net.http.HttpClient` and Jackson, and does not depend on our other modules. It is run with `mvnw -pl client exec:java`.
- Its instructor and student ids get a suffix per run. The server keeps its data, so fixed ids would give 409 on the second run.
- `postman/`: a collection with the full walk-through and at least one request for each of 400, 404, 409 and 422.

### Tests
- `logic-impl`: the existing tests adapted, new ones for preferences, both cascades, ids not reused, and the exception type of every rejection.
- `app`: tester 4.0, plus tests for what it does not check: the `errors` array, wrong method (405), wrong content type (415), strict numbers, only three actuator endpoints, and parallel requests.

### Bonuses (approved 2026-12-31)
- **CSV import:** the upload goes to a temporary file, and only the import and the mapping hold the lock. A broken multipart body is 400. A file that is not UTF-8 is now `IllegalArgumentException` (400) instead of `UncheckedIOException`. The upload limit stays at Spring's 1 MB (413).
- **Scheduled report:** `StatusReport` in `...impl.app.report`, `@EnableScheduling` on `WorkshopServer` (not in `logic-impl`, where the bridge would start it too), the setting `report.interval=30s`, all counts read under one lock.
- **API documentation:** springdoc **2.10.3** (the plan said 2.9.1): the newest 2.x, built on Boot 3.5.16, with security fixes for the bundled Swagger UI. Default addresses, and no Swagger annotations, so the comparison with the contract is honest.

## Stages

| # | Stage | Tester in the build | Status |
|---|---|---|---|
| 0 | This plan; CLAUDE.md gets the EX4 rules (fixed names, Boot, `synchronized` now allowed, which parts of the `301` skill apply) | 3.0 | done |
| 1 | API 3.0 and the logic: exception types, order of checks, preferences, deletes, no replacing of an instructor, person limits, `synchronized` facade. README install commands. 2.0 API jars removed from `lib/`. | 3.0: ALL OK | done (80 JUnit tests; tester 3.0 runs unchanged with API 3.0, flows 1–19 OK) |
| 2 | Spring Boot: BOM, starters, Log4j 2 through Boot, Jackson 2, `WorkshopServer`, `workshop-server.jar`, `application.properties`, `dev` profile, Actuator. `Main`, `students.csv`, the assembly plugin and tester 3.0 removed. `dependency:tree` shows one logging implementation and one Jackson. | none (own test for Actuator) | done (87 JUnit tests; the jar starts on JDK 25 and 26) |
| 3 | REST: DTOs, mapper, controllers, validation, error handling, exports; the import answers 501. Tester 4.0 in the build, and by hand against the packaged jar. Reviewed with the skills `302` and `303`. | 4.0: ALL OK (14, 15 skipped) | done (118 JUnit tests; tester 148/148 checks, also twice against the packaged jar) |
| 4 | `client` module and Postman collection | 4.0: ALL OK | done (client and collection each run twice on the same packaged server; collection 52 requests, 97 checks) |
| 5 | Bonuses, one commit each: 8.3 CSV import, 8.1 scheduled report, 8.2 springdoc 2.10.3 with two differences in the README | 4.0: ALL OK (only 14 skipped) | 8.3 done (122 JUnit tests; tester 159/159 checks); 8.1 done (123 JUnit tests); 8.2 done (125 JUnit tests) |
| 6 | Cleanup: README EX4 section (EX3 shortened to a paragraph), CLAUDE.md, `.gitignore` (nothing left to remove), stale comments | 4.0: ALL OK | done |
| 7 | **Pre-submission testing** (below) | 4.0: ALL OK | done (one bug found and fixed, then everything run again) |

Stages 0–4 and 6–7 are required. Stage 5 is optional: 8.3 is nearly done since EX2, so it comes first.

## Risks to check early

- **Java 25 classes with Boot 3.5.16**: repackaging and starting the jar, on JDK 25 and 26 (stage 2, first thing).
- **Tester 3.0 with API 3.0** in stage 1: it was compiled against API 2.0. The old methods are unchanged, so it should run. If a flow contradicts an EX4 rule, stop and decide.
- **`http.server.requests` in the JUnit run**: Boot limits metrics in tests. If flow 13 fails only there, enable them for that test.

## Stage 7: pre-submission testing

On the final state of `main`. Every problem found is fixed in its own commit and the whole phase is run again.

1. **Grader simulation.** Fresh clone, empty local Maven repository, only the README install commands, `mvnw clean install`, then `java -jar app/target/workshop-server.jar` answers on `localhost:8080`.
2. **Both wrapper scripts**, with JDK 25 and JDK 26.
3. **Tester 4.0** against the packaged jar, twice on the same running server: `RESULT: ALL OK` both times.
4. **Contract walk-through.** Every path and status code of the OpenAPI file compared with real answers.
5. **Postman collection and client** against the packaged jar, the client twice.
6. **Settings.** `--team.max-students=2` beats the file, `--spring.profiles.active=dev` shows its difference, nonsensical settings stop the server.
7. **Actuator.** The three entry points answer; `/actuator`, `/actuator/env` and `/actuator/beans` are 404.
8. **Bridge.** `WorkshopSystemFactory.create()` still returns independent, empty systems.
9. **Build rules.** No version in a child pom, one logging implementation, one Jackson, no test libraries in the jar.
10. **Code review.** `java-code-review`, `301-frameworks-spring-boot-core`, `302-frameworks-spring-boot-rest`, `303-frameworks-spring-boot-validation` and `architecture-review`, with the overrides in CLAUDE.md.
11. **Guide checklist.** Section by section, with the evidence for every requirement.

### Results (2027-01-01, commit `152553c`)

- **Found and fixed:** the 400 for a CSV file with an unclosed quote named a Java class (`org.apache.commons.csv.CSVException`) in its `detail`. The numbers below are from the run after the fix.
- **Builds:** fresh clones, `mvnw.cmd` on JDK 25 with an empty Maven repository and `mvnw` on JDK 26: 125 JUnit tests each.
- **Tester 4.0** twice on one packaged server: 159/159 checks, only flow 14 skipped.
- **Contract:** a script compared the answers with the schemas and status codes of the OpenAPI file, 1272 checks. Not reachable in our server: 400 for `page`, `size` and `sort` (ignored in Part I), 501 (the import exists) and 503 of health (Part II).
- **Client and Postman collection** twice each: no failures (52 requests, 97 checks in the collection).
- **Known and left as it is:** without an `Accept` header Actuator answers with its own JSON type (`application/vnd.spring-boot.actuator.v3+json`), and with `Accept: application/json` with that one. This is Spring Boot's default and the tester accepts it.

## Submission

Only when we decide to submit: the tag `EX4-Spring-boot-Evolution` (exact name, case-sensitive) on the tested commit, and push the tag. The grader checks out the tag, runs `mvn clean install` in the root, starts the jar and expects the server on `localhost:8080`.
