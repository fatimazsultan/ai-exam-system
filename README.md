# AI Based Examination System

Java 17 + Maven. Manages exam sessions, accepts concurrent student submissions, evaluates answers
asynchronously and generates results.

## Run

```bash
mvn clean package                         # compile + test + package
java -cp target/classes com.examsystem.Main   # demo: 20 students, duplicate attempts
mvn checkstyle:check                      # code-style check (also runs in CI)
```

## Modules (packages) and responsibilities

| Package | Responsibility |
|---|---|
| `student`    | `Student`, `StudentService` - registration and lookup |
| `exam`       | `Exam`, `Question`, `ExamService` - exam sessions and deadline rule |
| `submission` | `SubmissionService` (producer), `Submission`, rejection exceptions |
| `pipeline`   | `SubmissionProcessor` (consumer worker pool) |
| `result`     | `EvaluationService` (CompletableFuture), `AnswerEvaluator`, `ResultService`, `GradeCalculator` |
| root         | `ExamSystem` facade (wiring, owns thread pools), `Main` demo |

Low coupling: `SubmissionService` knows only student/exam services and a queue. `result` never
depends on `submission` internals beyond the `Submission` record. `AnswerEvaluator` is a Strategy,
so a real AI model can replace `ExactMatchEvaluator` without touching other code.

## Concurrency design (maps to the question)

| Requirement | Where |
|---|---|
| ExecutorService / thread pools | `SubmissionProcessor` (worker pool), `ExamSystem` (evaluation pool) |
| Producer-Consumer | `SubmissionService.submit` puts on `ArrayBlockingQueue`; `SubmissionProcessor.consumeLoop` takes |
| CompletableFuture | `EvaluationService.evaluateAsync`: `supplyAsync` per answer -> `allOf` -> `thenApply` (sum) -> `Result` |
| Lock for duplicates | `SubmissionService.claim` - `ReentrantLock` around the accepted-keys set |
| Accurate results | Immutable records, `ConcurrentHashMap` in `ResultService`, graceful drain on `close()` |
| Deadline | `ExamService.isOpen`: open only strictly before the deadline (injected `Clock`) |

## TDD (Red-Green-Refactor) for `GradeCalculator`

1. RED: write `GradeCalculatorTest` with `gradeFor(95) == "A"`; it fails (class missing / returns nothing).
2. GREEN: minimum code - `return "A";`. Test passes.
3. Add test `gradeFor(85) == "B"` - RED. Add `if (p >= 80) return "B";` - GREEN.
4. Repeat for C, D, F and the boundaries 90/80/70/60 (`89.99`, `79.99`, ...).
5. Add tests for -0.1 and 100.1 - RED, then add validation - GREEN.
6. REFACTOR: replace magic numbers with named constants, extract `validate()`; all tests stay green.

## Git workflow (run from the project folder)

```bash
git init
git branch -M main
git add .gitignore pom.xml README.md
git commit -m "chore: initialize Maven project with JUnit 5 and Mockito"
git remote add origin <YOUR_REPO_URL>
git push -u origin main
git checkout -b develop && git push -u origin develop

# feature 1: student + exam modules
git checkout -b feature/student-exam-modules
git add src/main/java/com/examsystem/common src/main/java/com/examsystem/student src/main/java/com/examsystem/exam \
        src/test/java/com/examsystem/TestFixtures.java src/test/java/com/examsystem/student src/test/java/com/examsystem/exam
git commit -m "feat: add student and exam modules with deadline rule and tests"
git checkout develop && git merge --no-ff feature/student-exam-modules -m "Merge feature/student-exam-modules"

# feature 2: TDD grading (commit the three phases separately if you re-do them by hand)
git checkout -b feature/grade-calculator
git add src/main/java/com/examsystem/result/GradeCalculator.java src/test/java/com/examsystem/result/GradeCalculatorTest.java
git commit -m "feat: add GradeCalculator developed with red-green-refactor"
git checkout develop && git merge --no-ff feature/grade-calculator -m "Merge feature/grade-calculator"

# feature 3: concurrent submission pipeline
git checkout -b feature/submission-pipeline
git add src/main/java/com/examsystem/submission src/main/java/com/examsystem/pipeline src/test/java/com/examsystem/submission
git commit -m "feat: add producer-consumer submission pipeline with lock-based duplicate prevention"
git checkout develop && git merge --no-ff feature/submission-pipeline -m "Merge feature/submission-pipeline"

# feature 4: async evaluation, results, facade, demo
git checkout -b feature/async-evaluation
git add src/main/java/com/examsystem/result src/main/java/com/examsystem/ExamSystem.java src/main/java/com/examsystem/Main.java \
        src/test/java/com/examsystem/result src/test/java/com/examsystem/ExamSystemIntegrationTest.java
git commit -m "feat: add CompletableFuture evaluation, result reporting and system facade"
git checkout develop && git merge --no-ff feature/async-evaluation -m "Merge feature/async-evaluation"

# feature 5: CI
git checkout -b feature/ci-pipeline
git add .github
git commit -m "ci: add GitHub Actions workflow to build, test, checkstyle and package"
git push -u origin feature/ci-pipeline     # triggers the workflow
git checkout develop && git merge --no-ff feature/ci-pipeline -m "Merge feature/ci-pipeline"
git push origin develop

git checkout main && git merge --no-ff develop -m "Release 1.0" && git push
```

Take screenshots of the Actions tab (green run), and of a deliberately failing run if the question asks.

## SonarQube for IDE

Install the plugin, open each class, then Problems panel -> note findings (for example magic numbers,
`System.out` in `Main`, cognitive complexity) -> fix -> re-run tests -> analyze again. Record
before/after in your report.
