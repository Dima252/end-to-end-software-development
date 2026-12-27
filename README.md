# End to End Software Development

## EX3 – Spring Evolution

The workshop registration system as a Maven multi-module project whose system is built by the Spring container. This section describes the current state of the repository; EX2 and EX1 follow below. **EX4 Part I is in progress** (`docs/EX4-plan.md`): the system already implements API 3.0 (see "What EX4 has added so far"), and the move to a Spring Boot server comes next.

### What changed from EX2

- **Repository layer.** All data lives in one repository (`WorkshopRepository`, implemented in memory). The managers keep no data. The EX2 helpers `JsonExporter` and `CsvImporter` became the managers `ExportManager` and `ImportManager`.
- **Team rules.** A team registers only to a workshop that has an instructor, has 1 to 3 students, and an instructor has at most 5 students over all workshops. The three limits are settings.
- **Spring Framework 6.2.** The container creates the facade, the managers and the repository and wires them through their constructors. The settings come from `application.properties` through `@Value` and are checked at startup.
- **Bridge and tester 3.0.** The tester gets its systems from `patmal.workshops.student.impl.WorkshopSystemFactory` instead of scanning for a class with a no-arg constructor (tester 2.0).
- **Bonuses.** Settings can be overridden with `-D` (8.1, below), and the repository logs its contents when the container closes (8.2). The CSV import (8.3) was already done in EX2.

### What EX4 has added so far

- **API 3.0.** Workshop preferences of a student (stored in the student only; the interested students of a workshop are found through them), and deleting teams and workshops with everything that depends on them. Ids of deleted objects are not used again.
- **The kind of a failure.** `NotFoundException`, `ConflictException` and `RuleViolationException` (package `...impl.exception`) are subclasses of `IllegalArgumentException`; wrong input stays a plain `IllegalArgumentException`. `createTeam` checks in this order: wrong input, unknown ids, conflicts, rules.
- **An instructor cannot be replaced.** A workshop that already has an instructor rejects another association (`ConflictException`). In EX3 this was allowed.
- **Limits for persons.** An id has 1 to 50 letters, digits, `-` or `_`; a name is not blank and has at most 100 characters; an e-mail has at most 254. Every line of a CSV import follows them too.
- **Threads.** The operations of `WorkshopSystemImpl` are `synchronized`, because a server handles several requests at once.

### Requirements

- JDK 25 or newer (`java` on the `PATH`, or `JAVA_HOME` set).
- No Maven installation needed: the Maven Wrapper (`mvnw` / `mvnw.cmd`) downloads Maven 3.9.16 on its first run.

### One-time setup: install the given API jars

The course API jars and the tester are not on Maven Central. They are in `lib/` and have to be installed into the local Maven repository (`~/.m2`) once on every computer, from the repository root. The `-D` arguments are quoted so that the same lines also work in PowerShell.

Windows (cmd or PowerShell):

```
.\mvnw.cmd install:install-file "-Dfile=lib/model-3.0.jar" "-DgroupId=patmal.workshops" "-DartifactId=model" "-Dversion=3.0" "-Dpackaging=jar" "-DgeneratePom=true"
.\mvnw.cmd install:install-file "-Dfile=lib/logic-3.0.jar" "-DgroupId=patmal.workshops" "-DartifactId=logic" "-Dversion=3.0" "-Dpackaging=jar" "-DgeneratePom=true"
.\mvnw.cmd install:install-file "-Dfile=lib/workshop-tester-3.0.jar" "-DgroupId=patmal.workshops" "-DartifactId=workshop-tester" "-Dversion=3.0" "-Dpackaging=jar" "-DgeneratePom=true"
```

Linux / macOS:

```
./mvnw install:install-file "-Dfile=lib/model-3.0.jar" "-DgroupId=patmal.workshops" "-DartifactId=model" "-Dversion=3.0" "-Dpackaging=jar" "-DgeneratePom=true"
./mvnw install:install-file "-Dfile=lib/logic-3.0.jar" "-DgroupId=patmal.workshops" "-DartifactId=logic" "-Dversion=3.0" "-Dpackaging=jar" "-DgeneratePom=true"
./mvnw install:install-file "-Dfile=lib/workshop-tester-3.0.jar" "-DgroupId=patmal.workshops" "-DartifactId=workshop-tester" "-Dversion=3.0" "-Dpackaging=jar" "-DgeneratePom=true"
```

`-DgeneratePom=true` matters: each jar carries its own `pom.xml` inside `META-INF/maven/`, and that pom refers to a parent (`patmal.workshops:workshops-aggregator:1.0-SNAPSHOT`) that is not available. Without the flag, `install:install-file` installs that embedded pom and the build fails with "Failed to read artifact descriptor for patmal.workshops:model:jar:3.0". With the flag, a minimal pom (coordinates only) is generated instead.

The installed jars therefore have no dependencies, so Maven knows nothing about what they use: a module that uses `logic` must also declare `model`.

### Build and run

From the repository root (`./mvnw` on Linux / macOS):

```
.\mvnw.cmd clean install
```

This builds every module, runs the own JUnit tests and produces the uber jar `app/target/workshop-cli.jar` (the application with all its runtime dependencies). In the `verify` phase the build then runs the course tester against that jar (exec-maven-plugin, in a separate JVM), and a tester failure fails the build. `-DskipTests` skips both the own tests and the tester.

Run the application with:

```
java -jar app/target/workshop-cli.jar [students.csv]
```

It fills a workshop system with demo data and writes `instructors.json`, `students.json` and `teams.json` to the current folder. The students are imported from the CSV file given as the argument; without an argument, the `students.csv` packed in the jar (`app/src/main/resources/students.csv`) is used. The file is UTF-8 with the header `id,name,email`; values may be quoted, e.g. `s2,"Friedman, Bob",bob@students.edu`. It must list at least 5 students: the first three form team Alpha, the fourth team Beta, and the rest stay free.

Run the course tester by hand against the uber jar (on Linux / macOS use `:` instead of `;`):

```
java -cp "lib/workshop-tester-3.0.jar;app/target/workshop-cli.jar" patmal.workshops.main.Main
```

The log level of the own code is `info` by default and can be changed with `-Dworkshop.log.level=...` (for example `warn` or `error`); the build's tester run uses `error`, so that only the tester's report is shown.

Show the dependencies of every module:

```
.\mvnw.cmd dependency:tree
```

### Overriding a setting from the command line

The team limits are read from `application.properties` (`team.min-students`, `team.max-students`, `instructor.max-students`). Any of them can be changed for one run without touching a file:

```
java -Dteam.max-students=2 -jar app/target/workshop-cli.jar
```

The `-D` has to come before `-jar`; anything after the jar name is an argument for the application. The log then shows `Team settings: 1 to 2 students per team`, the demo team Alpha (3 students) is rejected with a warning, and `teams.json` holds only team Beta.

Why this works: `@Value("${team.max-students:3}")` does not read the file itself, it asks the container's `Environment`. The environment is an ordered list of property sources, and the first one that has the key wins. The JVM system properties (`-D...`) come first, then the operating system's environment variables, and the file loaded by `@PropertySource` is added last. So a `-D` value hides the one in the file. The `@PostConstruct` check in `TeamManager` still runs on the value that wins, so `-Dteam.max-students=0` stops the container just like a wrong value in the file would.

### Project structure

```
pom.xml                    root: aggregator of core and app, parent of every module;
                           all versions (properties), dependencyManagement, pluginManagement
core/pom.xml               aggregator and parent of model-impl and logic-impl
  model-impl/              patmal.workshops.student.impl.model
                             PersonImpl, InstructorImpl, StudentImpl, WorkshopImpl, TeamImpl
  logic-impl/              patmal.workshops.student.impl.WorkshopSystemFactory (the bridge for the tester)
                           patmal.workshops.student.impl.config
                             WorkshopSystemConfig (the Spring configuration class)
                           src/main/resources: application.properties (the team settings)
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
app/                       patmal.workshops.student.impl.app.Main
                           src/main/resources: log4j2.xml, students.csv
                           builds workshop-cli.jar and runs the tester in verify
lib/                       given API jars and testers (installed into ~/.m2, see above);
                           tester 4.0 is for the EX4 server and not used by the build yet
.mvn/wrapper/, mvnw, mvnw.cmd   Maven Wrapper
Ex1/                       EX1, kept unchanged (see below)
docs/                      exercise guides, the EX2, EX3 and EX4 work plans, the EX1 submission link,
                           the EX4 REST contract (workshop-server-openapi.yaml)
```

Every module has the groupId `patmal.workshops.student.impl` and inherits the version `1.0-SNAPSHOT` from the root. The modules refer to each other with `${project.version}`, managed in the root.

### How Spring builds the system

- **Configuration.** `WorkshopSystemConfig` (`@Configuration`) scans exactly two packages, `...impl.logic` and `...impl.repository`, and loads `application.properties` with `@PropertySource`.
- **Beans.** The facade `WorkshopSystemImpl` (public, `@Component`), the seven package-private managers (`@Component`) and `InMemoryWorkshopRepository` (package-private, `@Repository`). Every bean has one constructor, marked `@Autowired`, and keeps its collaborators in `final` fields.
- **Wiring.** facade → managers → `WorkshopRepository` (the interface). Between managers: `WorkshopManager` uses `InstructorManager`, `TeamManager` uses `WorkshopManager`, and `ImportManager` uses `StudentManager`. The in-memory repository is package-private in another package, so no manager can depend on it. The model classes are plain objects that the managers create with `new`; they are not beans and have no Spring annotations.
- **Who starts a container.** The bridge starts a new container on every `create()` and returns the `WorkshopSystem` bean from it, so every system is new, empty and independent (nothing is kept in a static field). `Main` starts its own container in try-with-resources and does not use the bridge. The JUnit tests create their systems through the bridge, so they test the real wiring; the settings tests start their own container with a `MapPropertySource` in front of the file.
- **Startup.** `TeamManager`'s `@PostConstruct` method logs the three settings and throws `IllegalStateException` when they make no sense (minimum below 1, maximum below minimum, instructor limit below the team minimum). The container then fails to start, and `Main` exits with code 1.
- **Shutdown.** The repository's `@PreDestroy` method logs what the system held, e.g. `System closing with students: 5, teams: 2, workshops: 3`. `Main` closes its container at the end of the try block, so the line is always in its log. A container started by the bridge cannot be closed by its caller (it gets no Spring type); it is closed by the shutdown hook the bridge registers, when the JVM exits. Log4j may already have stopped by then, so that line can be missing; the tester run logs only errors anyway.
- **Bean logging.** `java -jar` logs every bean Spring creates and wires (`DefaultListableBeanFactory` at `debug`: "Creating shared instance of singleton bean ...", "Autowiring by type ..."). The level follows `-Dworkshop.log.level`.

### Libraries

All versions are properties in the root pom, and every library is declared in the root `dependencyManagement`. The child poms list dependencies without versions.

| Library | Version | Used in (scope) | Why | Brings with it |
|---|---|---|---|---|
| Spring Framework (`spring-context`), through `spring-framework-bom` | 6.2.19 | logic-impl, app (compile) | The container: beans, constructor injection, component scanning, `@Value`. The guide asks for a recent 6.x. The BOM (imported in the root) gives every Spring module the same version. | spring-aop, spring-beans (`@Autowired`, `@Value`), spring-core (with spring-jcl, Spring's logging bridge, which finds the Log4j 2 API by itself), spring-expression (`${...}` and SpEL), all 6.2.19; micrometer-observation 1.15.12 with micrometer-commons (observation hooks of the container, unused here) |
| Jakarta Annotations (`jakarta.annotation-api`) | 2.1.1 | logic-impl (compile) | `@PostConstruct` for the settings check and `@PreDestroy` for the shutdown log. Spring calls them only when this jar is on the class path, so it is packed into the uber jar. 2.1 is Jakarta EE 10, the level Spring 6 is built on. | nothing |
| Log4j 2 (`log4j-api`, `log4j-core`) | 2.26.1 | `log4j-api`: logic-impl, app (compile). `log4j-core`: app (runtime), logic-impl (test) | Self-contained logging, no extra facade. The code uses only the API; the backend is chosen by the application. | nothing |
| Apache Commons Validator | 1.11.0 | logic-impl (compile) | E-mail validation (`EmailValidator`), widely used and maintained by Apache | commons-beanutils 1.11.0, commons-digester 2.1 (read the validator's XML rule files), commons-logging 1.4.0 (its logging), commons-collections 3.2.2 (used by beanutils) |
| Jackson (`tools.jackson.core:jackson-databind`) | 3.2.4 | logic-impl (compile) | The standard Java JSON library. Version 3 is the line Spring Boot 4 uses, which the next exercises need. | jackson-core 3.2.4 (streaming parser and writer), jackson-annotations 2.22 (the annotations are shared by Jackson 2 and 3, so they stay on the 2.x line) |
| Apache Commons CSV | 1.14.1 | logic-impl (compile) | CSV import (bonus): quoted values, commas inside values, header check | commons-io 2.20.0, commons-codec 1.19.0 (internal helpers of commons-csv) |
| JUnit Jupiter (`junit-jupiter`) | 6.1.3 | logic-impl (test) | Own unit tests | the JUnit API, params and engine, junit-platform, opentest4j, apiguardian-api, jspecify (all test scope) |
| Course tester (`workshop-tester`) | 3.0 | app (test) | Runs in `verify`. Test scope keeps it out of the uber jar. | nothing (generated pom) |

Build plugins (versions in the root `pluginManagement`): maven-assembly-plugin 3.8.0 (uber jar, `jar-with-dependencies`), exec-maven-plugin 3.6.4 (tester in `verify`), maven-dependency-plugin 3.11.0 (finds the tester jar for the class path; Maven's default 3.7.0 cannot read Java 25 class files, so `dependency:analyze` failed), plus the default lifecycle plugins (clean, resources, compiler, surefire, jar, install) pinned to current releases.

`.\mvnw.cmd dependency:analyze` reports a few warnings, all expected:

- logic-impl, *used undeclared* `spring-beans` and `spring-core`: the code uses `@Autowired` and `@Value` (spring-beans), and the tests use `MapPropertySource` and `NestedExceptionUtils` (spring-core). Both come with `spring-context` at the BOM's version. The guide says to add only `spring-context`, so they are not declared. That `spring-core` is used only by tests is reported as *non-test scoped test only*, for the same reason.
- logic-impl, *used undeclared* `junit-jupiter-api` and `junit-jupiter-params`, *unused declared* `junit-jupiter`: `junit-jupiter` is JUnit's aggregator artifact (API, params and engine in one dependency), the way JUnit recommends.
- logic-impl and app, *unused declared* `log4j-core`: the code uses only the Log4j API. The backend is found at runtime and is never referenced in the code, which is exactly why it is `runtime` (app) and `test` (logic-impl).
- app, *unused declared* `workshop-tester`: it is used by the build, not by the code. exec-maven-plugin runs it in `verify`.

### Design notes

- `WorkshopSystemImpl` is a thin class that delegates to seven package-private managers: instructors, workshops, students, teams, deleting, JSON export and CSV import. `ImportManager` creates every student through `StudentManager`, so every CSV line follows the rules of `createStudent`.
- `WorkshopRepository` is the only place that stores data: insertion-ordered maps (every list comes back in creation order) and the workshop and team id counters. The managers ask it for an id only after the whole request is valid, so a rejected call changes no data and uses no id.
- Team rules: a team registers only to a workshop with an instructor, has between `team.min-students` and `team.max-students` students, and an instructor has at most `instructor.max-students` distinct students over all workshops. The numbers (1, 3, 5) are in `core/logic-impl/src/main/resources/application.properties` and nowhere in the code; `TeamManager` receives them through `@Value`. They are checked in `createTeam`, which is enough: a workshop with teams always has an instructor, and the instructor cannot be replaced.
- Every creation is logged at `info`, and every rejected operation at `warn` before the exception is rethrown.
- E-mails are checked with Commons Validator. An invalid or `null` e-mail throws `IllegalArgumentException`.
- JSON exports (Jackson): arrays in creation order, a missing relation is written as `null`, the nested objects never point back to an ancestor, files are UTF-8 and overwritten, and a missing folder throws `UncheckedIOException`.
- CSV import (Commons CSV): UTF-8 (a BOM is skipped), the header must be exactly `id,name,email`, and values are not trimmed. The import stops at the first rejected line with `IllegalArgumentException` ("Line N: ..."), keeping the students added before it. A file that cannot be read throws `UncheckedIOException`.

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
