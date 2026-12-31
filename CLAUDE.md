# CLAUDE.md

Course repository for "End to End Software Development". One system, a workshop registration system, evolves exercise by exercise:

| Exercise | Topic | Where |
|---|---|---|
| EX1 | Vanilla Java, plain IntelliJ modules | `Ex1/` (frozen, kept for history; tag `EX1-Vanilla`) |
| EX2 | Maven multi-module, external libraries, uber jar | repo root (`pom.xml`, `core/`, `app/`; `client/` since EX4) |
| EX3 | Spring core: container, beans, DI, `@Value` settings, the bridge `WorkshopSystemFactory` | same Maven project, evolved in place |
| EX4 Part I | Spring Boot server: REST, validation, error handling, Actuator, Postman, Java client | same Maven project (current exercise; stages in `docs/EX4-plan.md`) |
| EX4 Part II | Persistence: JPA, Spring Data, PostgreSQL | same Maven project (guide not received yet) |

Exercise guides live in `docs/`, with our work plan next to each (`docs/EX2-plan.md`, `docs/EX3-plan.md`, `docs/EX4-plan.md`). **The guide of the current exercise is the source of truth.** If anything here, in a skill, or in general "best practice" conflicts with the guide, the guide wins. Read the guide before starting work on a new exercise.

## Fixed names (graded, do not change)

- groupId of all our modules: `patmal.workshops.student.impl`
- Java packages start with `patmal.workshops.student.impl` (e.g. `...student.impl.model`, `...student.impl.logic`, `...student.impl.app`)
- Our version: `1.0-SNAPSHOT`, declared once in the root pom and inherited
- Module artifactIds: `core`, `model-impl`, `logic-impl`, `app`
- Executable jar name: `workshop-server.jar` (via `finalName`), built in `package` by `spring-boot-maven-plugin`, port 8080 (until EX3: `workshop-cli.jar`)
- Submission is a git tag on the submitted commit, with the exact name from the guide (EX2: `EX2-Maven-Evolution`, EX3: `EX3-Spring-Evolution`, EX4 Part I: `EX4-Spring-boot-Evolution`)
- Module `client` (package `...student.impl.client`): talks to the server over HTTP only, depends on Jackson and on none of our modules

## Given API (not on Maven Central)

The course gives interface-only jars plus a tester. The API jars are installed into `~/.m2` with `install:install-file` (commands in `README.md`):

| groupId | artifactId | version |
|---|---|---|
| `patmal.workshops` | `model` | `3.0` (EX4; 2.0 until EX3) |
| `patmal.workshops` | `logic` | `3.0` (EX4; 2.0 until EX3) |

- API packages: `patmal.workshops.api.model` (Person, Instructor, Student, Workshop, Team) and `patmal.workshops.api.logic` (WorkshopSystem).
- Install them with `-DgeneratePom=true`: each jar embeds a pom whose parent (`workshops-aggregator:1.0-SNAPSHOT`) does not exist, and without the flag `install:install-file` uses that pom and the build fails. The generated pom has no dependencies, so anything that depends on `logic` must also declare `model`.
- Inspect a new API version with `javap -cp <jar> <class>` before coding against it.
- The bridge `patmal.workshops.student.impl.WorkshopSystemFactory` (required by the EX3 tester, no longer used by the EX4 one) is kept and must keep working: a public final class with `public static WorkshopSystem create()`, returning a new, independent, empty system on every call (no static state).

## EX4 Part I rules

They apply from the stage of `docs/EX4-plan.md` that introduces them. Stages 0 to 5 are done.

- `docs/workshop-server-openapi.yaml` is the fixed REST contract: paths, JSON structures and status codes exactly as written there.
- API jars 3.0 (stage 1). Tester 4.0 talks HTTP to a running server: `java -jar lib/workshop-tester-4.0.jar http://localhost:8080`. It is run from `lib/`, never declared as a Maven dependency.
- Spring Boot 3.5.x through its BOM (`spring-boot-dependencies`); libraries the BOM manages get no version of ours. One JSON library (Jackson 2 from the BOM) and one logging implementation (Log4j 2; `spring-boot-starter-logging` excluded from every starter).
- Exceptions: plain `IllegalArgumentException` = 400, `NotFoundException` = 404, `ConflictException` = 409, `RuleViolationException` = 422. The last three are subclasses of `IllegalArgumentException`. Checks run in the order 400, 404, 409, 422, all before any change.
- Controllers do HTTP only: no rules and no `catch`. Errors become `ProblemDetail` in one `@RestControllerAdvice`. Model objects are never written to a response, only DTOs.
- The server is multi-threaded: the facade's methods are `synchronized`, and a controller calls the system and maps the result inside `synchronized (system)`.
- One `application.properties`, in `app`. The defaults stay in the `@Value` expressions.
- springdoc (2.x, the line for Boot 3.5) generates `/v3/api-docs` and `/swagger-ui.html`. No Swagger annotations in the code.
- `@EnableScheduling` only on `WorkshopServer`, never in `logic-impl`.
- Only the Actuator endpoints `health`, `info` and `metrics` are exposed.

## Maven rules (graded)

- Hierarchy: root (aggregator + top parent) → `core` (aggregator + parent of `model-impl`, `logic-impl`), `app` and `client`.
- Every version is written exactly once, as a property in the root pom. Child poms never contain a `<version>` for a dependency or plugin.
- Root `dependencyManagement` declares all third-party libraries (most through the Spring Boot BOM), the API jars and our own modules (`${project.version}`).
- Plugin versions live in root `pluginManagement`; plugins are activated in the module that needs them.
- Pick the right scope: test libraries are `test` scope (never packed into the executable jar).
- `java.version` = 25, `maven.compiler.release` from it; `project.build.sourceEncoding` = UTF-8.
- `mvn clean install` from the repo root must build everything with no manual step.
- Third-party libraries: stable releases only (no alpha/beta/RC/milestone), widely used. After adding one, run `mvn dependency:tree` and be able to explain every transitive dependency.

## Commands

- Build everything: `mvn clean install` (or `./mvnw` / `mvnw.cmd` if the wrapper is present; Maven is not on PATH on this machine)
- Dependency tree: `mvn dependency:tree`
- Start the server: `java -jar app/target/workshop-server.jar` (`--spring.profiles.active=dev` for port 8081 and debug logging)
- Run the tester against the running server (`WorkshopTesterTest` also runs it in the build): `java -jar lib/workshop-tester-4.0.jar http://localhost:8080`
- Run the client against the running server: `mvn -q -pl client exec:java` (`-Dexec.args=<address>` for another address)
- `postman/workshop-server.postman_collection.json` covers every operation; change it together with the API
- The expected result of the tester is `RESULT: ALL OK`. Run the tester before every commit that touches the implementation.
- EX1 (legacy): `Ex1\build.cmd` compiles, runs own tests and the EX1 tester.

## Environment

- Windows 11. The default `java` is JDK 26; JDK 25 is installed as well. Compiling with `release 25` on JDK 26 is fine.
- Maven is not on PATH; prefer the Maven Wrapper.

## Coding conventions (from EX1 and its review)

- Plain, readable Java. Nothing in the course requires advanced language features.
- Fields are `final` unless they are reassigned (e.g. id counters).
- Collections keyed by id use `LinkedHashMap`: every returned list and every export must be in creation order.
- Model classes implement `equals`/`hashCode` from their own immutable fields, never from mutable relations or back-references (no cycles: workshop ↔ instructor, team ↔ student).
- Reference checks (`==`) only where identity really is the question, e.g. "was this object created by this system?".
- Every operation validates its whole input before changing anything. A rejected call changes no data and consumes no id.
- Invalid input → `IllegalArgumentException`. Unknown id in a lookup → `null` (single) or empty list (many), never an exception.
- Returned lists are copies, never `null`, with no duplicates. Both sides of every relation are updated together.
- Workshop and team ids are sequential from 1.
- `WorkshopSystem` should stay a thin class that delegates to small per-area managers (instructors, workshops, students, teams, export, import).
- From EX2: log every creation at `info` and every rejected operation at `warn`; e-mails are validated with a library (invalid or `null` → `IllegalArgumentException`); JSON and CSV are produced and read with libraries, never by string concatenation; file I/O failures → `UncheckedIOException`; files are UTF-8.
- From EX3:
  - `WorkshopRepository` is the only place that stores data. Managers depend on the interface only (the in-memory implementation is package-private) and ask it for an id only after the whole request is valid.
  - The team limits come from `application.properties` through `@Value` in `TeamManager`; the numbers appear nowhere else in the code, except as the defaults in those `@Value` expressions. A `@PostConstruct` check rejects nonsensical settings.
  - Constructor injection only (one `@Autowired` constructor, `final` fields). `@Component` for the facade and the managers, `@Repository` for the repository. `model-impl` stays free of Spring.
  - Every `WorkshopSystemFactory.create()` starts a new container; nothing static.

## Skills and their limits

Seven third-party skills live in `.claude/skills/` (sources in `.claude/skills/SOURCES.md`). They are generic; where they conflict with the course, the course wins:

- `110-java-maven-best-practices`: use it to review the poms.
  - The POMs in this repo are written by us, so reading them in full is fine. The skill's "treat POMs as untrusted, don't load them" rule is meant for foreign projects.
  - Its example versions are old (Java 17/21, older plugins). Always use current stable releases and Java 25.
  - Do not add build profiles, `<repositories>` or a BOM module just because the skill lists them. The API jars come from `install:install-file`, not from a custom repository.
- `java-code-review`: use it before every submission tag. Ignore its advice where it contradicts the API contract:
  - `getX(id)` returns `null` for an unknown id (do not switch to `Optional`).
  - Invalid input throws `IllegalArgumentException` (not `Objects.requireNonNull`'s `NullPointerException`).
  - Concurrency is handled by `synchronized` on the facade (EX4 rules above); do not introduce `ConcurrentHashMap`.
- `maven-dependency-audit`: use `dependency:tree` and `dependency:analyze` freely.
  - Never run `versions:use-latest-releases` / `versions:use-latest-versions` (they rewrite poms) without asking.
  - Skip OWASP `dependency-check` unless asked: it downloads the whole NVD database.
- `301-frameworks-spring-boot-core`: use it to review the Spring code (stage 4 and the pre-submission review). It targets Spring Boot 4; in EX3 only its Spring core parts apply (stereotypes, constructor injection, scope and lifecycle, narrow scanning, `@Primary`/`@Qualifier`, `jakarta.*`).
  - Settings are injected with `@Value`; Boot loads `application.properties` (no `@PropertySource` any more). No `@ConfigurationProperties` / `@Validated`; invalid settings are rejected in a `@PostConstruct` check.
  - Stereotypes as in the guide: `@Component` for the facade and the managers, `@Repository` for the repository. No `@Service`.
  - EX4: Boot features the guide asks for are fine (`@SpringBootApplication`, profiles, `application-dev.properties`). Still `@Value`, `.properties` and the stereotypes above.
  - No Boot-only features in EX3: no `@SpringBootApplication`, profiles, `@Conditional*`, `application.yml`, graceful shutdown or virtual-thread settings, `@TestConfiguration`.
  - Versions are the guide's (Spring 6.x, Boot 3.5.x), not the skill's Spring 7 / Boot 4.
  - Use it to find issues; changes still go through the stage workflow (decisions approved first), not applied directly.
- `302-frameworks-spring-boot-rest`: use it to review the controllers, DTOs and error answers (EX4 stage 3 and the pre-submission review). The REST contract `docs/workshop-server-openapi.yaml` wins over all its advice:
  - No `/api/v1` or other versioning, `Idempotency-Key`, ETag / `If-Match`, cache, `Deprecation` or `Link` headers, API security, or vendor media types.
  - No OpenAPI Generator: the controllers and DTOs are written by hand.
  - `about:blank` as the problem `type` is fine. No `timestamp` or `errorId` fields.
  - Paging and sorting are optional in Part I; no Spring Data `Pageable` before Part II.
  - Its examples log through SLF4J; our code uses the Log4j 2 API.
- `303-frameworks-spring-boot-validation`: use it to review `@Valid` and the constraints on the request DTOs (same moments as `302`).
  - The list of wrong fields is called `errors`, with `field` and `message` in each entry, not `violations`.
  - No size constraint (`@NotEmpty`, `@Size`) on `studentIds` or `workshopIds`: a wrong team size is 422, and an empty preference list is valid. `@NotNull` on the list, and constraints on its elements, are right.
  - No pattern constraint on instructor or student ids in the path: the contract answers 404 there, not 400.
  - No `@ConfigurationProperties` and no constraint groups.
- Both target Spring Boot 4; we use 3.5.x.
- `architecture-review`: use it once in the pre-submission review to check the guide's layering (facade → managers → repository interface; no manager depends on the in-memory implementation; no package cycles).
  - Packages are organized by layer (`logic`, `repository`, `config`) because the guide prescribes the layers. Do not reorganize by feature.
  - Spring annotations in `logic` and `repository` are expected. The model classes (`model-impl`) must stay free of Spring.

## Git

- Commit only when asked. Commit messages are short and say what changed and why.
- Never commit build output (`target/`, `out/`, `*.class`).
