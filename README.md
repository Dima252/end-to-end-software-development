# End to End Software Development

## EX4 Part I – Spring Boot Evolution (in progress)

The workshop registration system as a Spring Boot server, in the same Maven multi-module project. This section describes the current state of the repository; EX2 and EX1 follow below. The server answers the REST API of the contract (`docs/workshop-server-openapi.yaml`) and the three Actuator endpoints. A small Java client and a Postman collection show how to use it.

### What EX3 added to EX2

- **Repository layer.** All data lives in one repository (`WorkshopRepository`, implemented in memory). The managers keep no data.
- **Team rules.** A team registers only to a workshop that has an instructor, has 1 to 3 students, and an instructor has at most 5 students over all workshops. The three limits are settings.
- **Spring.** The container creates the facade, the managers and the repository and wires them through their constructors.
- **Bridge.** `patmal.workshops.student.impl.WorkshopSystemFactory` hands out a system to code that knows nothing about Spring.

The submitted version is the tag `EX3-Spring-Evolution`. It also holds the command line program `workshop-cli.jar` and tester 3.0, which the server replaced.

### What EX4 has added so far

- **Spring Boot server.** `WorkshopServer` replaces the command line program, and `workshop-server.jar` replaces the uber jar. Boot's BOM decides the versions of Spring, Jackson, Log4j and JUnit.
- **REST API.** Every path of the contract under `/api`, with DTOs, Bean Validation, and one class that turns every exception into a `problem+json` answer. See "The REST layer" below.
- **CSV import (bonus 8.3).** `POST /api/students/import` takes a multipart upload with the file in the part `file`.
- **Scheduled report (bonus 8.1).** When it starts and then every 30 seconds, the server logs how many instructors, workshops, teams, students and free students it has.
- **Generated API documentation (bonus 8.2).** The server describes its own API at `/v3/api-docs`, with an interactive page at `/swagger-ui.html`. See "The generated API description" below.
- **Actuator.** `/actuator/health`, `/actuator/info` and `/actuator/metrics`, and no other endpoint.
- **Client and Postman.** The module `client` calls the server from Java code, and `postman/` holds a collection with every request. See "Trying the server" below.
- **API 3.0.** Workshop preferences of a student (stored in the student only; the interested students of a workshop are found through them), and deleting teams and workshops with everything that depends on them. Ids of deleted objects are not used again.
- **The kind of a failure.** `NotFoundException`, `ConflictException` and `RuleViolationException` (package `...impl.exception`) are subclasses of `IllegalArgumentException`; wrong input stays a plain `IllegalArgumentException`. `createTeam` checks in this order: wrong input, unknown ids, conflicts, rules.
- **An instructor cannot be replaced.** A workshop that already has an instructor rejects another association (`ConflictException`). In EX3 this was allowed.
- **Limits for persons.** An id has 1 to 50 letters, digits, `-` or `_`; a name is not blank and has at most 100 characters; an e-mail has at most 254. Every line of a CSV import follows them too.
- **Threads.** The operations of `WorkshopSystemImpl` are `synchronized`, because a server handles several requests at once.

### Requirements

- JDK 25 or newer (`java` on the `PATH`, or `JAVA_HOME` set).
- No Maven installation needed: the Maven Wrapper (`mvnw` / `mvnw.cmd`) downloads Maven 3.9.16 on its first run.

### One-time setup: install the given API jars

The course API jars are not on Maven Central. They are in `lib/` and have to be installed into the local Maven repository (`~/.m2`) once on every computer, from the repository root. The `-D` arguments are quoted so that the same lines also work in PowerShell.

Windows (cmd or PowerShell):

```
.\mvnw.cmd install:install-file "-Dfile=lib/model-3.0.jar" "-DgroupId=patmal.workshops" "-DartifactId=model" "-Dversion=3.0" "-Dpackaging=jar" "-DgeneratePom=true"
.\mvnw.cmd install:install-file "-Dfile=lib/logic-3.0.jar" "-DgroupId=patmal.workshops" "-DartifactId=logic" "-Dversion=3.0" "-Dpackaging=jar" "-DgeneratePom=true"
```

Linux / macOS:

```
./mvnw install:install-file "-Dfile=lib/model-3.0.jar" "-DgroupId=patmal.workshops" "-DartifactId=model" "-Dversion=3.0" "-Dpackaging=jar" "-DgeneratePom=true"
./mvnw install:install-file "-Dfile=lib/logic-3.0.jar" "-DgroupId=patmal.workshops" "-DartifactId=logic" "-Dversion=3.0" "-Dpackaging=jar" "-DgeneratePom=true"
```

`-DgeneratePom=true` matters: each jar carries its own `pom.xml` inside `META-INF/maven/`, and that pom refers to a parent (`patmal.workshops:workshops-aggregator:1.0-SNAPSHOT`) that is not available. Without the flag, `install:install-file` installs that embedded pom and the build fails with "Failed to read artifact descriptor for patmal.workshops:model:jar:3.0". With the flag, a minimal pom (coordinates only) is generated instead.

The installed jars therefore have no dependencies, so Maven knows nothing about what they use: a module that uses `logic` must also declare `model`.

### Build and run

From the repository root (`./mvnw` on Linux / macOS):

```
.\mvnw.cmd clean install
```

This builds every module, runs the own JUnit tests (the ones in `app` start the server on a random free port, and one of them runs the course tester against it) and produces the executable jar `app/target/workshop-server.jar`. `-DskipTests` skips the tests.

Start the server, which listens on port 8080 until it is stopped with Ctrl+C:

```
java -jar app/target/workshop-server.jar
```

| Address | Answer |
|---|---|
| `http://localhost:8080/actuator/health` | `{"status":"UP"}` |
| `http://localhost:8080/actuator/info` | the name of the server and the version of the Maven project |
| `http://localhost:8080/actuator/metrics/http.server.requests` | how many requests were handled (`COUNT`) |
| `http://localhost:8080/swagger-ui.html` | an interactive page of the API |
| `http://localhost:8080/v3/api-docs` | the generated OpenAPI description (JSON) |

Create a workshop and read it back (in cmd or a Linux / macOS shell; PowerShell 5 loses the inner quotes):

```
curl -i -H "Content-Type: application/json" -d "{\"name\": \"Java\"}" http://localhost:8080/api/workshops
curl http://localhost:8080/api/workshops/1
```

Import students from a CSV file (`curl.exe` in PowerShell):

```
curl -F "file=@students.csv" http://localhost:8080/api/students/import
```

Run the course tester against the running server. It can be run again and again on the same server:

```
java -jar lib/workshop-tester-4.0.jar http://localhost:8080
```

The result is `RESULT: ALL OK` (159 checks). Only flow 14 (paging, Part II) is skipped.

### Trying the server

Both need a running server, and both can run again and again on the same one: the instructor and student ids get a new suffix in every run.

**Java client** (module `client`, after a build). It creates people, workshops and a team, sets preferences, provokes a 409, deletes the team, and prints every request and answer. Every step checks the status it gets; the exit code is 1 if one is unexpected or no server answers.

```
.\mvnw.cmd -q -pl client exec:java
.\mvnw.cmd -q -pl client exec:java "-Dexec.args=http://localhost:8081"
```

**Postman.** Import `postman/workshop-server.postman_collection.json` and choose *Run collection*. The folders run in order, because the requests save the ids that later requests use. It covers every operation of the contract and the errors 400, 404, 409 and 422, and every request checks its answer. The collection variable `baseUrl` is the address of the server.

### Dependencies of the modules

Show the dependencies of every module:

```
.\mvnw.cmd dependency:tree
```

### Settings and profiles

The settings are in `app/src/main/resources/application.properties`: the port, the team limits (`team.min-students`, `team.max-students`, `instructor.max-students`), the interval of the report (`report.interval`), the log levels and Actuator. Any of them can be changed for one run without touching the file:

```
java -jar app/target/workshop-server.jar --team.max-students=2
```

The log then shows `Team settings: 1 to 2 students per team`.

Why this works: `@Value("${team.max-students:3}")` does not read the file itself, it asks the container's `Environment`. The environment is an ordered list of property sources, and the first one that has the key wins. Boot puts the command line first, then the JVM system properties (`-D...`), the environment variables, the file of the active profile, and `application.properties`. The number in the `@Value` expression is used only when no source has the key. The `@PostConstruct` check in `TeamManager` runs on the value that wins, so nonsensical settings (`--team.min-students=4`) stop the server with exit code 1.

The profile `dev` (`application-dev.properties`) uses port 8081 and logs every HTTP request at `debug`:

```
java -jar app/target/workshop-server.jar --spring.profiles.active=dev
```

### Project structure

```
pom.xml                    root: aggregator of core, app and client, parent of every module;
                           all versions (properties), dependencyManagement, pluginManagement
core/pom.xml               aggregator and parent of model-impl and logic-impl
  model-impl/              patmal.workshops.student.impl.model
                             PersonImpl, InstructorImpl, StudentImpl, WorkshopImpl, TeamImpl
  logic-impl/              patmal.workshops.student.impl.WorkshopSystemFactory (the bridge)
                           patmal.workshops.student.impl.config
                             WorkshopSystemConfig (the Spring configuration class)
                           patmal.workshops.student.impl.logic
                             WorkshopSystemImpl (the only WorkshopSystem implementation, a facade)
                             InstructorManager, WorkshopManager, StudentManager, TeamManager,
                             DeleteManager, ExportManager, ImportManager (the rules), Validation
                           patmal.workshops.student.impl.exception
                             NotFoundException, ConflictException, RuleViolationException
                           patmal.workshops.student.impl.repository
                             WorkshopRepository (the only place that stores data),
                             InMemoryWorkshopRepository
                           src/test: JUnit tests, log4j2-test.xml
app/                       patmal.workshops.student.impl.app.WorkshopServer (the main class)
                           patmal.workshops.student.impl.app.controller
                             InstructorController, WorkshopController, StudentController,
                             TeamController, ExportController (HTTP only), Locations
                           patmal.workshops.student.impl.app.dto
                             the request and response records, PageResponse, Limits, DtoMapper
                           patmal.workshops.student.impl.app.error
                             ApiExceptionHandler (exception -> status and problem+json)
                           patmal.workshops.student.impl.app.config
                             JsonConfig (part of the strict JSON settings)
                           patmal.workshops.student.impl.app.report
                             StatusReport (the scheduled line in the log)
                           src/main/resources: application.properties, application-dev.properties
                           src/test: WorkshopTesterTest (runs tester 4.0), RestApiTest,
                             ApiExceptionHandlerTest, ActuatorTest, StatusReportTest,
                             ApiDocsTest
                           builds workshop-server.jar
client/                    patmal.workshops.student.impl.client
                             Main (the scenario), ApiClient (sends and prints one request);
                           uses none of the other modules
postman/                   the Postman collection
lib/                       given API jars (installed into ~/.m2, see above) and tester 4.0,
                           which tests the REST API of a running server
.mvn/wrapper/, mvnw, mvnw.cmd   Maven Wrapper
Ex1/                       EX1, kept unchanged (see below)
docs/                      exercise guides, the EX2, EX3 and EX4 work plans, the EX1 submission link,
                           the EX4 REST contract (workshop-server-openapi.yaml)
```

Every module has the groupId `patmal.workshops.student.impl` and inherits the version `1.0-SNAPSHOT` from the root. The modules refer to each other with `${project.version}`, managed in the root.

### How Spring builds the system

- **Configuration.** `WorkshopServer` (`@SpringBootApplication`) switches on auto-configuration and scans the base package `patmal.workshops.student.impl`, so it finds the beans of `logic-impl`. `WorkshopSystemConfig` (`@Configuration`) scans only `...impl.logic` and `...impl.repository`; the bridge uses it to build a system without a server.
- **Beans.** The facade `WorkshopSystemImpl` (public, `@Component`), the seven package-private managers (`@Component`) and `InMemoryWorkshopRepository` (package-private, `@Repository`). Every bean has one constructor, marked `@Autowired`, and keeps its collaborators in `final` fields.
- **Wiring.** facade → managers → `WorkshopRepository` (the interface). Between managers: `WorkshopManager` uses `InstructorManager`, `TeamManager` uses `WorkshopManager`, and `ImportManager` uses `StudentManager`. The in-memory repository is package-private in another package, so no manager can depend on it. The model classes are plain objects that the managers create with `new`; they are not beans and have no Spring annotations.
- **Who starts a container.** `WorkshopServer` starts one container with one system, shared by all requests. The bridge starts a new container on every `create()` and returns the `WorkshopSystem` bean from it, so every system is new, empty and independent (nothing is kept in a static field). It reads no settings file and uses the defaults of the `@Value` expressions. The JUnit tests of `logic-impl` create their systems through the bridge, so they test the real wiring.
- **Startup.** `TeamManager`'s `@PostConstruct` method logs the three settings and throws `IllegalStateException` when they make no sense (minimum below 1, maximum below minimum, instructor limit below the team minimum). The container then fails to start, and the server exits with code 1.
- **Scheduling.** `@EnableScheduling` on `WorkshopServer` makes Spring look for `@Scheduled` methods and call them from a thread of its own. `StatusReport` reads all its numbers inside one `synchronized (system)`, so they belong to the same moment. The bridge does not switch scheduling on.
- **Shutdown.** The repository's `@PreDestroy` method logs what the system held, e.g. `System closing with students: 5, teams: 2, workshops: 3`. The shutdown hook of the container calls it when the JVM exits.

### The REST layer

- **Controllers** only do HTTP: read the request, call the `WorkshopSystem` interface, map the result to a DTO. They have no rules and no `catch`. When a lookup returns `null`, they throw `NotFoundException`.
- **DTOs** are records with the fields of the contract. Objects refer to each other by id, so no answer has a cycle. `DtoMapper` does the conversion.
- **Threads.** The model objects are live, so a controller calls the system and maps the result inside `synchronized (system)`, the same lock that the facade uses.
- **Validation.** The limits of the contract are Bean Validation constraints on the request records. The wrong fields are listed in `errors`. The size of a team is not checked there, because it is a rule (422) and not a wrong request (400). The same id twice is checked there as well as in the managers, so that it is 400 even when the workshop is unknown. The managers have the last word on e-mails.
- **Strict JSON.** Unknown fields, `1.7` or `"4"` for an integer, a number for a text, and anything after the document are 400. Four properties do this, and `JsonConfig` adds the case that has no property.
- **Errors.** `ApiExceptionHandler` chooses the status:

| Exception | Status |
|---|---|
| `NotFoundException` | 404 |
| `ConflictException` | 409 |
| `RuleViolationException` | 422 |
| any other `IllegalArgumentException`, failed validation, unreadable JSON, a broken upload, wrong type in the path | 400 |
| what Spring MVC raises (unknown path, wrong method, wrong content type, too large an upload) | 404, 405, 415, 413 |
| anything else | 500 with a general text; the details are only in the log |

- **Log.** Every failed request is one `warn` line with its method, path, status and detail. A request that a manager rejects also has the line of the manager.
- **Lists** are one page with all the elements; `page`, `size` and `sort` are ignored, as the contract allows in Part I.
- **Exports** go through the file operations of the Java API, with a temporary file that is deleted before the answer is sent.
- **The CSV import** does the same with the uploaded file. It answers with the new students, or with the error of the first rejected line (the lines before it stay registered). A missing part `file`, a broken multipart body and a file that is not UTF-8 are 400, another content type is 415, and a file over 1 MB (Spring's default) is 413.

### The generated API description

springdoc reads the controllers and the DTOs of the running server and writes an OpenAPI description from them. The code has no Swagger annotations, so the description contains only what springdoc can find by itself. Compared with the contract (`docs/workshop-server-openapi.yaml`), two differences are:

1. **The status codes.** For `POST /api/teams` the contract lists 201, 400, 404, 409 and 422, and the generated description lists only 200. The controller sets 201 (and `Location`) while it runs, through `ResponseEntity.created(...)`, and `ApiExceptionHandler` chooses the error status in the same way. springdoc sees only the declared types, so it assumes 200. The same holds for every other operation: no error answer is described. Only the 204 of the two delete operations is right, because it is declared with an annotation.
2. **Fields that may be `null`.** In the contract every field of a student is `required`, and `teamId`, `teamName` and `instructorId` are `nullable`: they are always present, and `null` for a free student. In the generated `StudentResponse` no field is required and none may be `null`, because nothing in the Java record says so. The request records are described better: their Bean Validation constraints become `required`, `maxLength` and `pattern`.

So the generated description is good for trying the server, and the contract stays the document to program against.

### Libraries

The root imports the BOM of Spring Boot (`spring-boot-dependencies`, property `spring-boot.version`), which manages most versions. Libraries it does not know have their own property in the root pom. The child poms list dependencies without versions.

| Library | Version | Used in (scope) | Why | Brings with it |
|---|---|---|---|---|
| `spring-boot-starter-web` | 3.5.16 | app (compile) | The web server and REST | Spring MVC 6.2.19, embedded Tomcat 10.1.55, Jackson 2.21.4, Boot's auto-configuration, snakeyaml |
| `spring-boot-starter-validation` | 3.5.16 | app (compile) | Bean Validation of the requests | Hibernate Validator 8.0.3 with jakarta.validation-api, jboss-logging (its logging facade, which finds Log4j 2) and classmate; tomcat-embed-el |
| `spring-boot-starter-actuator` | 3.5.16 | app (compile) | The operational endpoints | Micrometer 1.15.12 (the metrics) with HdrHistogram and LatencyUtils |
| `spring-boot-starter-log4j2` | 3.5.16 | app (compile) | Log4j 2 as the only logging implementation. Every other starter excludes `spring-boot-starter-logging` (Logback). | log4j-api, log4j-core, log4j-slf4j2-impl and log4j-jul 2.24.3 (the last two pass SLF4J and java.util.logging messages to Log4j), slf4j-api |
| `springdoc-openapi-starter-webmvc-ui` | 2.10.3 | app (compile) | The generated API description and its page (bonus). 2.x is the line for Boot 3.5. | swagger-core 2.2.56 with its models and annotations, swagger-ui 5.36.0 (the page) and webjars-locator-lite (finds its files), jackson-dataformat-yaml 2.21.4 (the description as YAML), commons-lang3 3.17.0, jakarta.xml.bind-api, jspecify |
| `spring-boot-starter-test` | 3.5.16 | app (test) | Tests against a running server | JUnit 5.12.2, Spring Test, Awaitility, and libraries we do not use (Mockito, AssertJ, JSONassert, ...) |
| `spring-context` | 6.2.19 (BOM) | logic-impl (compile) | The container: beans, constructor injection, component scanning, `@Value` | spring-aop, spring-beans, spring-core (with spring-jcl), spring-expression, micrometer-observation |
| `jakarta.annotation-api` | 2.1.1 (BOM) | logic-impl (compile) | `@PostConstruct` and `@PreDestroy` | nothing |
| `log4j-api`, `log4j-core` | 2.24.3 (BOM) | logic-impl (`log4j-api`: compile, `log4j-core`: test) | The code logs through the API only; the application chooses the backend | nothing |
| Jackson (`jackson-databind`) | 2.21.4 (BOM) | logic-impl, client (compile) | The JSON exports, and the bodies of the client. Jackson 2 is the line of Boot 3.5, so the server has one JSON library. | jackson-core, jackson-annotations |
| Apache Commons Validator | 1.11.0 | logic-impl (compile) | E-mail validation (`EmailValidator`) | commons-beanutils 1.11.0, commons-digester 2.1, commons-collections 3.2.2. commons-logging is excluded: Spring's spring-jcl has the same classes. |
| Apache Commons CSV | 1.14.1 | logic-impl (compile) | CSV import (bonus): quoted values, commas inside values, header check | commons-io 2.20.0, commons-codec 1.18.0 (the version of the BOM; Commons CSV itself asks for 1.19.0) |
| `junit-jupiter` | 5.12.2 (BOM) | logic-impl (test) | Own unit tests | the JUnit API, params and engine |

Build plugins (versions in the root `pluginManagement`): spring-boot-maven-plugin 3.5.16 (`repackage` builds the executable jar), maven-dependency-plugin 3.11.0 (command line only; Maven's default 3.7.0 cannot read Java 25 class files), exec-maven-plugin 3.8.0 (`exec:java` starts the client), plus the default lifecycle plugins (clean, resources, compiler, surefire, jar, install) pinned to current releases.

`.\mvnw.cmd dependency:analyze` reports a few warnings, all expected:

- logic-impl, *used undeclared* `spring-beans` and `spring-core`: the code uses `@Autowired` and `@Value` (spring-beans), and the tests use `MapPropertySource` and `NestedExceptionUtils` (spring-core). Both come with `spring-context` at the BOM's version. The guide says to add only `spring-context`, so they are not declared. That `spring-core` is used only by tests is reported as *non-test scoped test only*, for the same reason.
- logic-impl, *used undeclared* `junit-jupiter-api` and `junit-jupiter-params`, *unused declared* `junit-jupiter`: `junit-jupiter` is JUnit's aggregator artifact (API, params and engine in one dependency), the way JUnit recommends.
- logic-impl, *unused declared* `log4j-core`: the code uses only the Log4j API. The backend is found at runtime and is never referenced in the code.
- app, the starters as *unused declared* and the libraries behind them as *used undeclared*: a starter has no classes of its own, it only brings a group of libraries.

### Design notes

- `WorkshopSystemImpl` is a thin class that delegates to seven package-private managers: instructors, workshops, students, teams, deleting, JSON export and CSV import. `ImportManager` creates every student through `StudentManager`, so every CSV line follows the rules of `createStudent`.
- `WorkshopRepository` is the only place that stores data: insertion-ordered maps (every list comes back in creation order) and the workshop and team id counters. The managers ask it for an id only after the whole request is valid, so a rejected call changes no data and uses no id.
- Team rules: a team registers only to a workshop with an instructor, has between `team.min-students` and `team.max-students` students, and an instructor has at most `instructor.max-students` distinct students over all workshops. The numbers (1, 3, 5) are in `application.properties` of `app`, and as the defaults in the `@Value` expressions of `TeamManager`, nowhere else. They are checked in `createTeam`, which is enough: a workshop with teams always has an instructor, and the instructor cannot be replaced.
- Every creation is logged at `info`, and every rejected operation at `warn` before the exception is rethrown.
- E-mails are checked with Commons Validator. An invalid or `null` e-mail throws `IllegalArgumentException`.
- JSON exports (Jackson): arrays in creation order, a missing relation is written as `null`, the nested objects never point back to an ancestor, files are UTF-8 and overwritten, and a missing folder throws `UncheckedIOException`.
- CSV import (Commons CSV): UTF-8 (a BOM is skipped), the header must be exactly `id,name,email`, and values are not trimmed. The import stops at the first rejected line with `IllegalArgumentException` ("Line N: ..."), keeping the students added before it. A file that is not UTF-8 is wrong input too (`IllegalArgumentException`); a file that cannot be read throws `UncheckedIOException`.

## EX2 – Maven Evolution

EX2 turned the EX1 system into the Maven multi-module project above: the root as aggregator and parent of `core` (with `model-impl` and `logic-impl`) and `app`, every version once as a root property, the external libraries (Log4j 2, Commons Validator, Jackson, Commons CSV), the uber jar `workshop-cli.jar`, and the course tester (then 2.0) run in `verify`. EX3 evolved the same project in place. The submitted version is the tag `EX2-Maven-Evolution`; the README at that tag describes it as it was.

## EX1 – Workshop Registration (Vanilla Java)

An in-memory system that manages instructors, workshops, students and teams. It implements the given `model` and `logic` API interfaces in plain Java 25, with no Maven and no frameworks. The submitted version is the tag `EX1-Vanilla`, including the submitted jars in `artifacts/`. That folder is no longer part of `main` since EX2 builds with Maven.

### Structure

```
Ex1/
  model/src/               patmal.workshops.model.impl  – Instructor, Student, Workshop, Team
  logic/src/               patmal.workshops.logic.impl  – WorkshopSystemImpl
  logic/test/              own tests (not packaged)
  build.cmd                build + test script
  *.jar                    given API jars and tester
```

`Ex1` opens in IntelliJ as a project with two modules, `model` and `logic`.

### Build and test

```
Ex1\build.cmd           compile, write jars to artifacts\, run own tests, run the tester
Ex1\build.cmd notest    compile and write jars only
```

`build.cmd` creates `artifacts\` in the repository root, which git ignores.

Run manually against the tester:

```
cd Ex1
java -cp "workshop-tester.jar;logic-1.0.jar;model-1.0.jar;..\artifacts\workshops-model-impl.jar;..\artifacts\workshops-logic-impl.jar" patmal.workshops.main.Main
```

Result at submission: **RESULT: ALL OK** (105/105 tester checks, 12/12 own tests).

### Design notes

- Data is kept in insertion-ordered maps keyed by id (`LinkedHashMap`), so every list comes back in creation order, as EX2 requires. Workshop and team ids are sequential from 1.
- A student stores only its team. Team name, instructor and team mates are derived from it, so they stay consistent.
- Both sides of every relation are updated together (workshop ↔ instructor, team ↔ student).
- `createTeam` validates all members before changing anything, so a rejected call changes no data and uses no id.
- Invalid operations throw `IllegalArgumentException`.
- Unknown ids: `getX(id)` returns `null` and `getStudentsOfX(id)` returns an empty list.
- All returned lists are copies, never `null`, and contain no duplicates.
- Model objects implement `equals`/`hashCode` by their own fields (not by reference). Relations that change or would form a cycle (a workshop's instructor, a team's students) are left out.
