# Android App Specification — California Motorcycle (M1/M2) Test Prep

**Status:** ready to implement · **Spec version:** 2.0 · **Date:** 2026-11-29

This document is written for an implementing agent. It is prescriptive: where it
says MUST, treat it as a requirement; where it says SHOULD, deviate only with a
note in the PR. The question bank it consumes already exists at
[`data/questions.json`](../data/questions.json) — do not rewrite or re-author
question content. Read [`DATA_MODEL.md`](DATA_MODEL.md) before writing the data
layer.

---

## 1. Product definition

### 1.1 Goal

A single-user Android app that lets one rider prepare, **entirely offline**, for
the California DMV motorcycle knowledge test (Class M1/M2) — and, if they do not
already hold a California license, for the Class C driver's knowledge test they
must pass alongside it — using the 1,021-question bank bundled with the app.

The bank is split by source handbook, and the app MUST respect that split:

| `handbook` | Source | Questions | Used for |
|---|---|---|---|
| `DL665` | California Motorcycle Handbook | 480 | The motorcycle knowledge test |
| `DL600` | California Driver's Handbook | 541 | The driver's knowledge test, and the road rules the motorcycle test also draws on |

### 1.2 The one thing it must do well

Get the user from "I have not read the handbook" to "I reliably score above 80%
on randomized 25-question mock exams" — and show them, at any moment, whether
they are there yet.

### 1.3 Non-goals (do NOT build these)

- No account system, login, sync, or cloud backup.
- No network calls of any kind. The app MUST function with the network permission
  absent from the manifest (see §4.1).
- No ads, analytics, telemetry, crash reporting SDKs, or in-app purchases.
- No other states, and no commercial (CDL) test.
- No road sign **images**. The bank covers signs in words only; sourcing Caltrans
  sign graphics is out of scope (see `SOURCES.md`, "Known gaps").
- No social features, leaderboards, or sharing.
- No bundled copy of the handbook text (see §9 on licensing).

### 1.4 Study scope — the one setting that changes everything

The user picks a **study scope** on first launch, changeable later in settings:

| Scope | Draws from | For |
|---|---|---|
| **Motorcycle only** (default) | `DL665` | Someone who already holds a CA Class C license and needs only the M1/M2 test |
| **Motorcycle + car** | `DL665` + `DL600` | Someone with no CA license, who sits both knowledge tests |

This is not a cosmetic filter. A motorcycle mock exam that silently included
car-only questions would misrepresent the test the user is sitting, and a user
who needs both tests but only ever sees motorcycle questions would walk into the
driver's test unprepared. Scope MUST be applied in the repository query layer,
not in the UI, so no screen can accidentally bypass it.

Readiness, mastery, coverage and exam assembly are all computed **within the
active scope**. Switching scope changes the denominators; it MUST NOT delete
progress recorded under the other scope.

### 1.5 Target user

One person preparing for their own M1/M2 test, studying in short sessions on a
phone, often with no connectivity (garage, transit, DMV waiting room).

---

## 2. Platform and stack

| Concern | Decision |
|---|---|
| Language | Kotlin, JVM target 17 |
| UI | Jetpack Compose with Material 3 |
| `minSdk` | 26 |
| `targetSdk` / `compileSdk` | 36 |
| Architecture | MVVM, unidirectional data flow (immutable UI state + events) |
| DI | Hilt |
| Persistence | Room (SQLite) |
| Preferences | Jetpack DataStore (Preferences) |
| Async | Coroutines + `Flow` |
| Navigation | Navigation Compose, single `Activity` |
| Build | Gradle Kotlin DSL, version catalog (`gradle/libs.versions.toml`) |

Pin exact dependency versions in the version catalog. Do not use SNAPSHOT or
`+` versions.

### 2.1 Module layout

A single-module app (`:app`) is acceptable and preferred for this size. Inside it
use packages, not modules:

```
com.example.camototest
├── CaMotoApp.kt                 // @HiltAndroidApp
├── MainActivity.kt              // single activity, hosts NavHost
├── data
│   ├── local                    // Room: entities, DAOs, database, converters
│   ├── seed                     // asset parsing + seeding (see DATA_MODEL.md §4)
│   ├── prefs                    // DataStore settings
│   └── repository               // QuestionRepository, AttemptRepository, StatsRepository
├── domain
│   ├── model                    // pure Kotlin models used by UI (no Room annotations)
│   ├── scheduler                // weakness/leech selection (see DATA_MODEL.md §6)
│   └── usecase                  // BuildExamUseCase, BuildPracticeSetUseCase, GradeAnswerUseCase, …
└── ui
    ├── theme                    // Color.kt, Type.kt, Theme.kt
    ├── home · practice · exam · review · browse · stats · settings
    └── components               // shared composables (AnswerOption, ProgressRing, …)
```

Rule: `ui` never imports from `data`. Repositories expose `domain.model` types.

---

## 3. Screens

Each screen below lists its purpose, UI, behavior, and acceptance criteria (AC).
The AC lines are the definition of done and should map to tests.

### 3.1 Home / Dashboard — `HomeScreen`

**Purpose:** answer "am I ready?" in under two seconds.

**UI**

- **Readiness card** at the top: a large percentage plus a one-line verdict.
  - Readiness % = rolling average score of the **last 5 completed mock exams**.
  - Verdict copy: `< 70%` → "Keep studying"; `70–79%` → "Almost there";
    `>= 80%` → "You're testing at passing level".
  - If fewer than 5 exams exist, show the average of what exists and the label
    "based on N exam(s)". With zero exams show "Take a mock exam to see where
    you stand".
- **Primary action:** `Start mock exam` (filled button).
- **Secondary actions:** `Practice by topic`, `Review my mistakes`
  (shows a count badge; disabled when the count is 0), `Browse all questions`.
- **Coverage row:** "Seen 140 / 480 questions · 38 mastered", where the
  denominator is the question count **in the active scope**.
- **Scope chip:** shows the active study scope and opens the scope setting.
- **Streak chip:** consecutive calendar days (device local time) with at least
  one answered question.

**AC**

1. Opening the app on a cold start with an empty database renders the dashboard
   with zero-state copy and no crash, with the bank already seeded.
2. Readiness recomputes without an app restart after an exam is submitted.
3. `Review my mistakes` is disabled, not hidden, when there is nothing to review.
4. Changing study scope updates the coverage denominator without an app restart,
   and does not reduce the recorded mastery count of the other scope.

### 3.2 Mock exam — `ExamScreen`

**Purpose:** simulate the real test.

**Rules**

- Default **25 questions**, pass mark **80%** (20 of 25 correct). Both values MUST
  come from config, not literals in the UI — see §6.
- Question selection: see `DATA_MODEL.md` §5. In short: scoped by `handbook`,
  proportional to category weight, all 19 DMV-official questions eligible, no
  repeats within one exam.
- In **Motorcycle + car** scope, the app offers three exam types, and the chosen
  type is stored on the attempt: `Motorcycle` (DL665 only), `Car` (DL600 only),
  and `Combined`. In **Motorcycle only** scope, just `Motorcycle`.
- Option order MUST be shuffled per question per exam, with the shuffle seeded by
  `(examId, questionId)` so that rotating the device does not reshuffle.
- **No feedback during the exam.** Do not reveal correctness until submission.
- Free navigation: next, previous, and a question-grid jump sheet.
- Answers may be changed until submission.
- Timer: **off by default**. When enabled in settings, count *up* and display
  elapsed time only; never auto-submit.
- `Submit` is enabled only when every question is answered. Offer an explicit
  "You have N unanswered" dialog if the user tries to leave early.

**Persistence**

- The in-progress exam MUST survive process death and be resumable. Persist each
  answer as it is given.
- On re-entry, if an in-progress exam exists, show a `Resume or discard?` dialog.

**UI**

- Top bar: `Question 7 of 25`, linear progress, flag-for-review toggle, close (✕).
- Body: question text, then 3–4 option rows (radio semantics, single select).
- Bottom bar: `Previous`, grid-jump, `Next` / `Submit` on the last item.

**AC**

1. Correctness is never visible before submit (assert in a UI test).
2. Killing and relaunching the app mid-exam restores the same questions, the same
   option order, and all answers already given.
3. Submitting produces exactly one `ExamAttempt` row and navigates to results.
4. The same question never appears twice in one exam.
5. A `Motorcycle` exam contains **zero** `DL600` questions. Assert this in a test;
   it is the single easiest thing to get wrong.

### 3.3 Exam results — `ExamResultScreen`

- Pass/fail headline, score as `20/25 (80%)`, and `PASS` / `FAIL` against the
  configured mark.
- Per-category breakdown bar list, worst category first.
- A list of every missed question: question text, the user's answer, the correct
  answer, and the explanation.
- Actions: `Review missed questions`, `Retake`, `Done`.

**AC**

1. The breakdown sums to the total score.
2. A passed exam that scores exactly the pass mark displays `PASS`.

### 3.4 Practice by topic — `PracticeScreen`

- Topic picker listing all 15 categories with per-category mastery
  (`12 / 18 mastered`) and the category description from the bank.
- "All topics" and "My weak topics" pseudo-entries; the latter picks the three
  categories with the lowest mastery.
- Session length selectable: 10 / 20 / all.
- **Style filter**, because the bank tags how hard a question plays:
  `All` (default), `Just the basics` (`style = direct`), and
  `Tricky ones` (`style` in `tricky`, `negative`, `scenario`). The last is the
  one that actually moves a borderline score, so surface it rather than burying
  it in a menu.
- **Immediate feedback mode:** on selecting an option, lock the row, color
  correct green and the wrong choice red, reveal the explanation and the handbook
  reference, then show `Next`.
- No pass/fail. A practice session records answers but does NOT create an
  `ExamAttempt`.

**AC**

1. Feedback appears on the first tap and the selection cannot then be changed.
2. The explanation and handbook section are both shown for every answered item.
3. `Tricky ones` returns only questions whose style is not `direct`.

### 3.5 Review mistakes — `ReviewScreen`

- Queue of questions the user has answered incorrectly at least once and has not
  since mastered (definition in `DATA_MODEL.md` §6).
- Ordered worst-first: most wrong answers, then least recently seen.
- Same interaction as practice (immediate feedback).
- When the queue empties, show a congratulation state and route back to home.

**AC**

1. Answering a review question correctly enough times to reach mastery removes it
   from the queue without an app restart.

### 3.6 Browse / flashcards — `BrowseScreen`

- Searchable, filterable list of all 1,021 questions (the full bank here, not
  just the active scope, with the out-of-scope ones marked). Filters: handbook
  (`Motorcycle` / `Car`), category, difficulty, style, source
  (`DMV official` / `handbook`), and status (unseen / wrong / mastered).
- At this size the list MUST be paged or lazily loaded (`LazyColumn` with a
  `PagingSource` or a windowed query). Do not load 1,021 rows into a single list
  state.
- Search matches question text, option text, and tags.
- Tapping a row opens a detail sheet: question, options with the correct one
  marked, explanation, handbook section and page, source, tags.
- A `Flashcard` toggle hides the answer until tapped, for self-quizzing.
- `DMV official` questions MUST carry a visible badge in both list and detail, as
  must the question's handbook and, when it is not `direct`, its style.

**AC**

1. Filters compose (handbook AND category AND difficulty AND style AND status)
   rather than replacing each other.
2. Search is case- and diacritic-insensitive and runs on a background dispatcher.
3. Scrolling the unfiltered list of 1,021 questions does not drop frames.

### 3.7 Statistics — `StatsScreen`

- Exam history list: date, score, pass/fail; tap for that exam's result screen.
- A simple line or bar chart of the last 10 exam scores with the 80% line marked.
  Draw it with Compose `Canvas`; do not add a charting dependency.
- Per-category mastery list, grouped by handbook.
- Totals: questions answered, overall accuracy, study days, current streak.
- `Reset progress` lives here, behind a typed/explicit confirmation, and clears
  attempts and stats while leaving the bundled bank intact.

### 3.8 Settings — `SettingsScreen`

| Setting | Default | Notes |
|---|---|---|
| Study scope | Motorcycle only | Motorcycle only / Motorcycle + car (§1.4) |
| Exam length | 25 | 10 / 20 / 25 / 50 |
| Pass mark | 80% | 70–100, step 5 |
| Show timer in exams | off | count-up only |
| Shuffle answer options | on | off = bank order |
| Theme | System | Light / Dark / System |
| Dynamic color | on | Material You, API 31+ |
| Haptics on answer | on | |
| Reset progress | — | links to the same action as §3.7 |
| About | — | bank version, question count, both DMV source links, the CC BY-NC attribution for DL 600, and the §9 disclaimer |

---

## 4. Non-functional requirements

### 4.1 Offline and privacy

- `AndroidManifest.xml` MUST NOT declare `android.permission.INTERNET`. This is
  the enforcement mechanism for "no network", not a convention — a dependency
  that needs it will fail the build, which is the desired outcome.
- No permissions at all beyond what Compose requires (which is none).
- No data leaves the device. The About screen states this.
- Source links in About open in the browser via an `ACTION_VIEW` intent, which
  needs no INTERNET permission in this app's process.

### 4.2 Performance

- Cold start to interactive dashboard: **< 1.5 s** on a mid-range device
  (Pixel 6a class), including first-run seeding.
- First-run seeding of 1,021 questions: **< 1.2 s**, inside a single Room
  transaction, off the main thread, behind the dashboard's loading state. The
  asset is roughly 850 KB of JSON; parse it with a streaming decoder rather than
  materialising the whole tree twice.
- Question navigation within an exam: no visible frame drops. Never hold the
  whole bank in memory — query by id or by scope, and do not re-query on every
  recomposition.

### 4.3 Accessibility

- Every tappable target ≥ 48 dp.
- Answer rows MUST use `Modifier.selectable` with `Role.RadioButton` and a
  `selectableGroup` parent so TalkBack announces "1 of 3, selected".
- Correct/incorrect state MUST NOT be conveyed by color alone — pair each with an
  icon (✓ / ✕) and a content description.
- Support font scaling to 200% without clipping or truncation of question text;
  question bodies scroll rather than ellipsize.
- Minimum contrast 4.5:1 in both themes.

### 4.4 Theming

- Material 3 with dynamic color on API 31+, falling back to a defined brand
  palette below that.
- Full light and dark support; the app honors the system setting by default.
- Semantic colors for answer states defined once in the theme (`correct`,
  `incorrect`, `neutral`) and never hard-coded at call sites.

### 4.5 Configuration changes

Rotation and multi-window MUST preserve exam state, scroll position, and the
current question. Hold state in `ViewModel` + `SavedStateHandle`, not in
composable locals.

### 4.6 Localization

Ship `en` only, but extract **all** user-facing strings to `strings.xml`. No
hard-coded display strings in composables. Question content stays in the bank,
not in resources.

---

## 5. Testing requirements

| Layer | Tool | Must cover |
|---|---|---|
| Unit | JUnit4 + Turbine | Exam builder (count, no-repeat, weighting, **handbook scoping**), grading, mastery transitions, readiness calculation, streak rollover across midnight |
| DB | Room in-memory + `MigrationTestHelper` | Seeding is idempotent, re-seed on `bankVersion` bump preserves attempt history, every declared migration |
| UI | Compose UI test | No correctness leak during an exam, submit gating on unanswered, resume-after-process-death, filter composition in Browse |
| Validation | CI script | `python3 tools/validate_questions.py` exits 0 |

Minimum: the exam builder, the grader, the handbook scoping, and the mastery
rules each have tests.
Target ≥ 70% line coverage on `domain` and `data.repository`.

A CI job (GitHub Actions) SHOULD run `./gradlew lint testDebugUnitTest` plus the
question-bank validator on every push.

---

## 6. Configuration surface

Expose as a single injectable `ExamConfig` sourced from DataStore, with the
defaults in §3.8:

```kotlin
enum class StudyScope { MOTORCYCLE_ONLY, MOTORCYCLE_AND_CAR }

enum class ExamType { MOTORCYCLE, CAR, COMBINED }

data class ExamConfig(
    val scope: StudyScope = StudyScope.MOTORCYCLE_ONLY,
    val questionCount: Int = 25,
    val passMarkPercent: Int = 80,
    val shuffleOptions: Boolean = true,
    val showTimer: Boolean = false,
)
```

`ExamType` is chosen per exam, constrained by `scope`: in `MOTORCYCLE_ONLY`, the
only legal value is `MOTORCYCLE`.

> **Accuracy note for the implementer.** DMV publishes the passing score (80%)
> but does **not** publish how many questions the motorcycle knowledge test
> contains. 25 is a widely reported figure and a sensible default, but the app
> MUST NOT present it as an official DMV number. The About screen should say
> "mock exams use 25 questions and an 80% pass mark; DMV publishes the 80% score
> but not the question count."

---

## 7. Delivery milestones

Build in this order; each milestone should be independently runnable.

1. **M1 — Skeleton.** Project, Hilt, theme, navigation, empty screens.
2. **M2 — Data.** Room schema, asset seeding, repositories, scope-aware queries,
   `validate` in CI. Exit criteria: a test proves all 1,021 questions load and
   that a `DL665`-scoped query returns exactly 480.
3. **M3 — Practice loop.** Practice by topic with immediate feedback. This is the
   first genuinely useful build.
4. **M4 — Exam loop.** Exam, resume, results, attempt persistence.
5. **M5 — Progress.** Mastery tracking, review queue, dashboard readiness, stats.
6. **M6 — Polish.** Browse/flashcards, settings, accessibility pass, about,
   app icon, release build config.

---

## 8. Definition of done

- [ ] All 1,021 questions load from the bundled asset on a clean install.
- [ ] A `Motorcycle` exam contains no `DL600` questions.
- [ ] Switching study scope preserves progress recorded under the other scope.
- [ ] The Browse list of 1,021 questions scrolls and filters without jank.
- [ ] A mock exam can be taken, resumed after process death, submitted, and graded.
- [ ] Wrong answers feed a review queue that drains as they are learned.
- [ ] Per-category mastery and exam history are visible and survive app restart.
- [ ] `INTERNET` permission is absent from the merged manifest.
- [ ] Light and dark themes both pass a 4.5:1 contrast check.
- [ ] TalkBack can complete an exam start-to-submit.
- [ ] 200% font scale shows no clipped question text.
- [ ] `./gradlew lint testDebugUnitTest connectedDebugAndroidTest` is green.
- [ ] `python3 tools/validate_questions.py` exits 0.
- [ ] About screen carries the §9 disclaimer and DMV source links.

---

## 9. Content, licensing and disclaimer

Read this before shipping to any store. **The two source handbooks are licensed
differently, and the difference decides whether you can charge for the app.**

### 9.1 DL 600 — California Driver's Handbook: CC BY-NC 4.0

DMV's copyright page states the handbook is licensed under Creative Commons
Attribution-NonCommercial 4.0: you are free to copy, distribute and adapt the
material **for non-commercial educational purposes**, with attribution.
**Commercial use is prohibited without prior written permission from DMV.**

- If the app is free and carries no ads, this is satisfied by attribution.
- If the app is paid, subscription-based, or ad-supported, the non-commercial
  term is a live problem for the 541 DL 600-derived questions. Get DMV's written
  permission, or ship the motorcycle-only scope commercially and the combined
  scope not at all.
- The About screen MUST carry DMV's required attribution string verbatim:

  > California Driver's Handbook, California Department of Motor Vehicles,
  > licensed under CC BY-NC 4.0.

### 9.2 DL 665 — California Motorcycle Handbook: all rights reserved

DL 665 carries **no** CC license. Its copyright page states that copying any part
of it, printing and distributing copies, or writing your own version of it is not
permitted.

### 9.3 What this bank does about it

- The bank contains **no handbook prose from either document**. The 1,002
  authored questions are original wording that tests the facts and rules the
  handbooks state, each citing its section so a user can verify it in the
  official document. Facts and legal rules are not copyrightable; only their
  expression is.
- The **19 DMV-official questions** are reproduced from DMV's own public sample
  tests, which DMV publishes for exactly this study purpose. They are tagged
  `source.type = "dmv_sample_test"` so they can be filtered or removed in one
  query.
- Do **not** bundle, mirror, or extract either handbook PDF into the app. Link to
  DMV's own URLs instead.
- Road sign **images** are not in the bank and must not be scraped from
  dot.ca.gov without their own licensing check.

### 9.4 Required disclaimer

The app MUST NOT imply DMV endorsement. Put this on the About screen, verbatim:

> Unofficial study aid. Not affiliated with, endorsed by, or produced by the
> California Department of Motor Vehicles. Questions are based on the California
> Motorcycle Handbook (DL 665, Rev. 2/2024) and the California Driver's Handbook
> (DL 600, Rev. 6/2025), licensed under CC BY-NC 4.0, and on DMV's published
> sample tests. Always check dmv.ca.gov for current requirements.

Avoid "DMV" as the leading word in the app name or package id, to stay clear of
store naming objections.

I am not a lawyer and none of this is legal advice. If the app will be
commercial, have the licensing reviewed before launch.

## 10. Keeping the bank current

DMV revises both handbooks and adds sample questions periodically. The update
path is deliberately low-tech:

1. Re-download both handbooks and check their revision dates (currently DL 665
   Rev. 2/2024 and DL 600 Rev. 6/2025), then re-read both sample test pages.
2. Edit `data/questions.json`; bump `bankVersion` to the new date.
3. Run `python3 tools/validate_questions.py`, then
   `python3 tools/render_questions_md.py`.
4. Drop the JSON into `app/src/main/assets/questions.json` and ship. The app
   re-seeds on a `bankVersion` change while preserving the user's history
   (`DATA_MODEL.md` §4.2).
