# EX3 – Spring Evolution: work plan

The guide (`docs/EX3 - Spring Evolution.docx`) is the source of truth; this plan only orders the work.

## Workflow per stage

1. Present every architecture decision of the stage and wait for approval.
2. Implement. The build (`mvnw clean install`, which runs the tester in `verify`) must pass at every commit. A tester flow that already passed must never fail again. `RESULT: ALL OK` with tester 3.0 is required from stage 3 on.
3. One commit per stage, pushed to `origin main` right away. README and CLAUDE.md are updated in the stage that changes what they describe.

The submission tag `EX3-Spring-Evolution` is placed only when we decide to submit (see the end).

## Why this order

- Tester 2.0 finds the system by scanning for a public class with a public no-arg constructor. Tester 3.0 only calls the bridge, and its flows 16–18 check the new rules. The tester runs in `verify`, so every commit must pass the tester that the build uses at that point.
- Therefore: refactor and add the rules while tester 2.0 is still in the build (stages 1–2), switch to tester 3.0 together with a plain-Java bridge (stage 3), and only then move to Spring (stages 4–5). From then on the facade has no no-arg constructor, and nothing needs one.

## Decisions (proposed)

### Build
- **Spring Framework 6.2.19** (latest 6.x, June 2026). The guide asks for a recent 6.x even though 7.1.1 is current. `spring-framework-bom` is imported (`type pom`, `scope import`) into the root `dependencyManagement`, with `spring.version` as a property. The guide requires the BOM, so this is the one place where a BOM is used (JUnit stays listed directly, as in EX2).
- **spring-context** in `logic-impl` (compile) and in `app` (compile: `Main` uses `AnnotationConfigApplicationContext` directly). No version in either child pom.
- **jakarta.annotation-api 2.1.1** (Jakarta EE 10, the level Spring 6 is built on; 3.0.0 is Jakarta EE 11). In the root `dependencyManagement` with a property, used in `logic-impl` for `@PostConstruct` and `@PreDestroy`.
- **Tester 3.0**: `patmal.workshops:workshop-tester:3.0`, `workshops.tester.version` = 3.0 in the root, installed from `lib/workshop-tester-3.0.jar` with `-DgeneratePom=true`. `lib/workshop-tester-2.0.jar` is removed from `main` (the EX2 tag keeps it).
- **Tester in `verify`**: kept as in EX2 (exec-maven-plugin, separate JVM, tester jar + `workshop-cli.jar`). The guide says "give it the classpath of the module". The uber jar holds exactly the module's runtime classpath, and running against it also checks the packaging (Spring's `META-INF` files), the same way the grader and guide section 7.1 run it.
- No `spring-test`: the JUnit tests start the container through the bridge or with `AnnotationConfigApplicationContext`.

### Packages and classes (all in `logic-impl` unless stated)
| Package | Classes |
|---|---|
| `patmal.workshops.student.impl` | `WorkshopSystemFactory` (the bridge, fixed name) |
| `...impl.config` | `WorkshopSystemConfig`: `@Configuration`, `@ComponentScan` of `...impl.logic` and `...impl.repository` only, `@PropertySource("classpath:application.properties")` |
| `...impl.logic` | `WorkshopSystemImpl` (public facade, `@Component`); package-private `@Component` managers: `InstructorManager`, `WorkshopManager`, `StudentManager`, `TeamManager`, `ExportManager` (was `JsonExporter`), `ImportManager` (was `CsvImporter`); `Validation` |
| `...impl.repository` | `WorkshopRepository` (public interface); `InMemoryWorkshopRepository` (package-private, `@Repository`) |
| `model-impl` | unchanged: plain objects, not beans |
| `app` | `Main` starts the container itself (not the bridge) |

- `src/main/resources/application.properties` in `logic-impl` with exactly `team.min-students=1`, `team.max-students=3`, `instructor.max-students=5`.

### Repository
- The only class that stores data: four `LinkedHashMap`s (creation order) and the two id counters.
- Methods per area: `save…`, `find…(id)` (`null` if unknown), `findAll…()` (a copy, creation order); `nextWorkshopId()` and `nextTeamId()` hand out ids. They are called only after the whole request is valid, so a rejected call uses no id.
- It works with the model implementation types (`InstructorImpl`, ...), because the managers update both sides of the relations.
- The managers depend on the interface only and keep no fields except their collaborators (and `TeamManager`'s three settings).
- `ExportManager` reads from the repository. `ImportManager` goes through `StudentManager`, so every CSV line follows the rules of `createStudent`.

### The new rules (in `TeamManager.create`)
Checks in this order, all before any change: the workshop is known → it has an instructor → members not `null` → the number of members is between min and max → every member is listed once, exists and is free → the instructor's current distinct students plus the new members do not exceed the limit. Any failure is an `IllegalArgumentException`, logged at `warn`.

### Settings
- `TeamManager` receives them as constructor parameters: `@Value("${team.min-students:1}")`, `@Value("${team.max-students:3}")`, `@Value("${instructor.max-students:5}")` (defaults as in the guide's example). The numbers appear nowhere else in the code.
- A `@PostConstruct` method logs the three values at `info` and throws `IllegalStateException` if they make no sense: min < 1, max < min, or instructor limit < min (no team could ever register). The container then fails to start.

### Bridge and application
- `WorkshopSystemFactory`: final, private constructor. `create()` starts a new `AnnotationConfigApplicationContext(WorkshopSystemConfig.class)`, calls `registerShutdownHook()` (the caller holds no Spring type and cannot close it; this way `@PreDestroy` still runs when the JVM exits), and returns `getBean(WorkshopSystem.class)`. No static state.
- `Main`: the context in try-with-resources, `getBean(WorkshopSystem.class)`, the rest as in EX2.
- Logging the bean creation: Spring logs each bean it creates at `debug` (`DefaultListableBeanFactory`). In `app`'s `log4j2.xml` that logger gets `${sys:workshop.log.level:-debug}`, so `java -jar` shows the beans being created and the tester run (`error`) stays quiet. Spring 6 logs through `spring-jcl`, which finds the Log4j 2 API by itself.

### Tests
- The JUnit tests create the system with `WorkshopSystemFactory.create()`, so they test the real wiring.
- EX2 tests that build teams in workshops without an instructor, or larger than the limits, are adapted.
- New tests for the three rules, the bridge (independent systems), and invalid settings (container fails to start, settings set through a `MapPropertySource`).

## Stages

| # | Stage | Tester in the build | Status |
|---|---|---|---|
| 0 | This plan; EX3 guide in `docs/`; CLAUDE.md gets the EX3 row | 2.0 | done (plus the skills `301-frameworks-spring-boot-core` and `architecture-review`) |
| 1 | Repository layer in plain Java: `WorkshopRepository` + in-memory implementation; managers keep no data; `JsonExporter` → `ExportManager`, `CsvImporter` → `ImportManager` | 2.0: ALL OK | done (in-memory repository public until stage 4; 50 tests unchanged and passing; tester 2.0 `RESULT: ALL OK`) |
| 2 | The new rules in `createTeam`. The limits are temporary constants in `TeamManager`, replaced by settings in stage 5. JUnit tests adapted and added. If a tester 2.0 flow conflicts with a new rule, stop and decide. | 2.0: ALL OK | done together with stage 3 in one commit: tester 2.0 flow 14 registers a team to a workshop without an instructor, which EX3 forbids (tester 3.0 was checked first through a scratch bridge: ALL OK). Limits passed to `TeamManager`'s constructor (1, 3, 5 from the facade until stage 5); 9 tests adapted, 4 rule tests added |
| 3 | Bridge and tester 3.0: `WorkshopSystemFactory` (returns `new WorkshopSystemImpl()` for now), tester 3.0 installed and run in `verify`, README install commands, tester 2.0 jar removed, CLAUDE.md tester rules | 3.0: ALL OK (19 flows) | done (with stage 2; 2 bridge tests added, 56 tests; tester 3.0 flows 1–19 OK, 238 checks, `RESULT: ALL OK`) |
| 4 | Spring container: BOM, `spring-context`, `@Component` / `@Repository` / `@Autowired` constructors, `WorkshopSystemConfig`, the bridge starts a container, `Main` uses the context, bean-creation logging, JUnit through the bridge. `dependency:tree` explained. Uber jar contents checked. Spring code checked with the `301-frameworks-spring-boot-core` skill. | 3.0: ALL OK | done (Spring 6.2.19 reads the Java 25 classes fine; `@Value` with the guide's defaults already in this stage; 56 tests through the bridge; tester 19/19 against the uber jar; `301` review: no changes needed; `dependency:analyze` flags `spring-beans` as used-undeclared, kept as the guide says to add only `spring-context`) |
| 5 | Settings: `application.properties`, `@Value` in `TeamManager`, `jakarta.annotation-api`, `@PostConstruct` check, tests for invalid settings. Deliberate break `team.max-students=4` fails `verify` (not committed). | 3.0: ALL OK | done (jakarta.annotation-api 2.1.1; `TeamManager.checkSettings()` logs the settings and stops the container on nonsense; `TeamSettingsTest` 4 tests, 60 in total; break: own test fails first, with `-Dmaven.test.failure.ignore=true` the tester's flow 16 fails `verify`; reverted) |
| 6 | Bonuses: 8.1 `-Dteam.max-students=2` demonstrated and explained in the README; 8.2 `@PreDestroy` in the repository logs the counts at `info` | 3.0: ALL OK | done (demo team Alpha now has 3 students; `Main` goes on without a rejected team; README EX3 section started with 8.1; one system-property test, 61 in total; 8.3 CSV import already done in EX2, flow 15 runs) |
| 7 | Cleanup: README EX3 section (structure, libraries with transitive deps, design notes), CLAUDE.md | 3.0: ALL OK | done (README: EX3 is the current-state section, EX2 shortened to a paragraph pointing to its tag; new parts on the Spring wiring and lifecycle and on the `dependency:analyze` warnings; log lines with counts as "label: count"; CLAUDE.md: EX3 tag name and conventions) |
| 8 | **Pre-submission testing** (below) | 3.0: ALL OK | done (2026-12-18 on `5818ddc`: all 10 steps pass; follow-up `8f3467b` notes in the README that `associateWorkshopWithInstructor` does not check the team rules, as guide 3.1 checks them in `createTeam`) |
| 9 | Cleanup before submission: stale pom comments (`app` no longer instantiates the facade; the tester in `verify` is required, not a bonus), javadoc wrapping, README `docs/` line, `.vscode/` ignored, this table | 3.0: ALL OK | done |

If time is short, stages 4 and 5 can be merged, and stage 6 is optional (the bonuses are not graded).

## Stage 8: pre-submission testing

Same procedure as EX2 stage 13, on the final state of `main`. Every problem found is fixed in its own commit and the whole phase is run again.

1. **Grader simulation.** Fresh clone into an empty folder, empty local Maven repository, README install commands exactly as written, then `mvnw clean install`. Expected: build success and `app/target/workshop-cli.jar`.
2. **Both wrapper scripts**, with JDK 25 and the default JDK.
3. **Tester.** `java -cp "lib/workshop-tester-3.0.jar;app/target/workshop-cli.jar" patmal.workshops.main.Main` reports `RESULT: ALL OK`, flows 1–19, 15 not `SKIPPED`.
4. **Application.** `java -jar workshop-cli.jar` and `java -jar workshop-cli.jar students.csv` run. The log shows the beans being created, the settings being read, and the container closing. The three JSON files are correct.
5. **Uber jar contents.** `Main-Class`, `application.properties`, `log4j2.xml`, the Spring classes, no tester or JUnit classes.
6. **Build rules.** No version in any child pom, every version a root property, Spring through the BOM. `dependency:tree` and `dependency:analyze` explained.
7. **Deliberate break.** `team.max-students=4` makes `verify` fail because of the tester (with `-Dmaven.test.failure.ignore=true` if the own tests catch it first). Reverted, never committed.
8. **Settings.** Nonsensical settings stop the container. `-Dteam.max-students=2` rejects a team of 3 (bonus 8.1).
9. **Code review.** `java-code-review` within the API contract, `301-frameworks-spring-boot-core` on the Spring code, and `architecture-review` on the layering (all with the overrides in CLAUDE.md).
10. **Guide checklist.** Walk through the guide section by section and note the evidence for every requirement.

## Submission

Only when we decide to submit: place the tag `EX3-Spring-Evolution` (exact name, case-sensitive) on the tested commit and push the tag. The grader checks out the tag and runs `mvn clean install` in the root, expecting the uber jar. In addition, a JSON file with the repository URL is submitted in MAMA (done by hand, outside the repository).
