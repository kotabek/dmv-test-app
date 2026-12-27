# dmv-test-app

A **1,021-question bank** and a complete **Android app specification** for an
offline California DMV knowledge test trainer.

Covers the **motorcycle (M1/M2)** knowledge test and the **Class C driver's**
knowledge test you sit alongside it if you do not already hold a California
license.

## Scope: Android only

This project targets **Android, and only Android**. The specification names a
concrete stack — Kotlin, Jetpack Compose, Material 3, Room, Hilt, `minSdk` 26 —
and the screens, acceptance criteria and data model are written against it.

There is no iOS, web or desktop version, and none is planned here. The question
bank itself (`data/questions.json`) is plain JSON with a published schema, so
nothing stops another platform consuming it — but the specs in `docs/` are
Android specs, not cross-platform ones, and should not be read as a general
design.

## Status

The Android app is **partly built**: milestones M1-M3 of
[`docs/ANDROID_APP_SPEC.md`](docs/ANDROID_APP_SPEC.md) §7 are implemented and the
debug APK builds green.

| Milestone | What it covers | Status |
|---|---|---|
| M1 Skeleton | Project, Hilt, Material 3 theme, navigation | Done |
| M2 Data | Room schema, asset seeding, scope-aware queries | Done |
| M3 Practice loop | Practice by topic, immediate feedback, review queue | Done |
| M4 Exam loop | Mock exam, resume, results, attempt persistence | Not started |
| M5 Progress | Readiness, mastery dashboard, statistics | Partial (mastery and review done; stats screen not) |
| M6 Polish | Browse/flashcards, accessibility pass, release config | Not started |

Mock exams, Browse and Statistics are reachable in the app but show a
"not built yet" screen.

## Building

```sh
./gradlew assembleDebug          # APK at app/build/outputs/apk/debug/
./gradlew testDebugUnitTest      # 27 JVM tests
./gradlew lintDebug              # 0 errors
./gradlew installDebug           # to a connected device
python3 tools/validate_questions.py
```

Requires JDK 17+ and an Android SDK with platform 36. `app/build.gradle.kts`
copies `data/questions.json` into the app's assets at build time, so the bundled
bank and the repository bank cannot drift — there is no committed duplicate.

The instrumented test `app/src/androidTest/.../BankSeedingTest.kt` proves the
milestone-2 exit criteria on a real device (1,021 questions seed; a `DL665`
query returns exactly 480; a motorcycle set contains no `DL600` question). Run it
with `./gradlew connectedDebugAndroidTest`.

## What's here

| File | What it is |
|---|---|
| [`data/questions.json`](data/questions.json) | **Source of truth.** 1,021 questions with options, correct answers, explanations and handbook references |
| [`data/questions.schema.json`](data/questions.schema.json) | JSON Schema (v2) for the above |
| [`docs/QUESTIONS.md`](docs/QUESTIONS.md) | All 1,021 questions as a readable list, answers marked — *generated, do not edit by hand* |
| [`docs/ANDROID_APP_SPEC.md`](docs/ANDROID_APP_SPEC.md) | The app spec: stack, screens, acceptance criteria, milestones, licensing constraints |
| [`docs/DATA_MODEL.md`](docs/DATA_MODEL.md) | Room schema, seeding, exam assembly, mastery algorithm |
| [`docs/SOURCES.md`](docs/SOURCES.md) | Provenance, how answer keys were verified, known gaps |
| [`tools/validate_questions.py`](tools/validate_questions.py) | Checks the bank (bad answer indices, duplicates, orphan categories, handbook/style mismatches) |
| [`tools/render_questions_md.py`](tools/render_questions_md.py) | Regenerates `docs/QUESTIONS.md` from the JSON |
| `app/`, `gradle/`, `settings.gradle.kts` | The Android app itself (Kotlin, Compose, Room, Hilt) |

## The question bank

**1,021 questions across 33 categories**, drawn from two official handbooks:

| Source | Edition | Questions |
|---|---|---|
| California **Motorcycle** Handbook (DL 665) | Rev. 2/2024 | **480** |
| California **Driver's** Handbook (DL 600) | Rev. 6/2025 | **541** |

Of these, **19 are DMV's own published sample questions**, reproduced as
published, with answer keys verified against both DMV's live grader and the key
printed in the handbook. Those 19 are the *only* motorcycle questions DMV
publishes anywhere — there is no larger public pool, and no amount of searching
produces one (see [`docs/SOURCES.md`](docs/SOURCES.md)). The remaining 1,002 were
written for this bank from the facts and rules those two handbooks state, each
citing the section it tests.

Both handbooks are in scope because DMV states that motorcycle knowledge test
questions are based on the Motorcycle Handbook **and** the California Driver's
Handbook, and because an applicant without a California license sits the
driver's knowledge test as well.

### Question mix

Every question has 3 options (DMV's own format), exactly one correct answer, a
plain-language explanation, a difficulty, a style, tags, and a handbook reference.

| Difficulty | Count | | Style | Count |
|---|---|---|---|---|
| easy | 212 | | direct — plain recall | 860 |
| medium | 606 | | tricky — near-miss distractors | 130 |
| hard | 203 | | negative — "which is NOT" | 22 |
| | | | scenario — reason about a situation | 9 |

`style` is the field to filter on when you want the easy ones or the nasty ones.
`tricky` items are built the way DMV builds them: every option is plausible and
only one is right, usually separated by a number (300 vs 500 feet), a direction
(into the curb vs away from it), or a condition (which brake, which age).

### Categories — Motorcycle Handbook (DL 665)

| Category | Questions |
|---|---|
| Keeping Your Distance | 42 |
| Basic Vehicle Control | 41 |
| Protective Gear | 39 |
| Increasing Visibility | 38 |
| Carrying Passengers & Cargo | 37 |
| Licensing, Permits & Tests | 36 |
| Mechanical Problems | 36 |
| SEE Strategy & Intersections | 35 |
| Dangerous Surfaces | 33 |
| Collision Avoidance | 28 |
| Know Your Motorcycle | 27 |
| Vehicle Types & License Classes | 25 |
| Group Riding | 23 |
| Being in Shape to Ride | 23 |
| Insurance & the Law | 17 |

### Categories — Driver's Handbook (DL 600)

| Category | Questions |
|---|---|
| Safe Driving & Hazards | 58 |
| Sharing the Road | 46 |
| Right-of-Way | 38 |
| Lanes & Road Markings | 37 |
| Turns & U-Turns | 36 |
| Traffic Signals & Signs | 35 |
| Speed Laws | 33 |
| Vehicle Control & Communication | 32 |
| Alcohol & Drugs | 32 |
| Other Roadway Rules & Enforcement Stops | 30 |
| Insurance, Collisions & Your Record | 29 |
| Parking | 26 |
| Licenses, Permits & Renewals | 25 |
| Occupant Safety | 20 |
| Merging, Exiting & Passing | 19 |
| The Testing Process | 17 |
| Registration, Driver Safety & Seniors | 16 |
| Distraction & Technology | 12 |

## Using it

```bash
# check the bank is internally consistent
python3 tools/validate_questions.py

# regenerate the readable question list after editing the JSON
python3 tools/render_questions_md.py
```

Edit `data/questions.json`, never `docs/QUESTIONS.md`. Bump `bankVersion` when
content changes — the app uses it to decide whether to re-seed.

## For the implementing agent

Read in this order:

1. [`docs/ANDROID_APP_SPEC.md`](docs/ANDROID_APP_SPEC.md) — what to build
2. [`docs/DATA_MODEL.md`](docs/DATA_MODEL.md) — how the data and algorithms work
3. [`docs/SOURCES.md`](docs/SOURCES.md) §"Known gaps" — what not to claim

Four constraints that are easy to miss and matter:

- **No `INTERNET` permission.** Offline is enforced by omitting it from the
  manifest, not by convention.
- **Filter exams by `handbook`.** A motorcycle mock exam should draw from
  `DL665`; the combined mode adds `DL600`. Mixing car-only questions into a
  motorcycle exam by default would misrepresent the test.
- **The two handbooks have different licenses.** DL 600 is CC BY-NC 4.0, so it
  needs attribution and is **non-commercial only**. DL 665 is all rights
  reserved. Neither one's prose is reproduced here. See the spec, §9.
- **Do not bundle either handbook PDF.** Link to DMV's URLs instead.

## Disclaimer

Unofficial study aid. Not affiliated with, endorsed by, or produced by the
California Department of Motor Vehicles. Questions are based on the California
Motorcycle Handbook (DL 665, Rev. 2/2024) and the California Driver's Handbook
(DL 600, Rev. 6/2025), licensed under CC BY-NC 4.0, and on DMV's published
sample tests. Always check [dmv.ca.gov](https://www.dmv.ca.gov/) for current
requirements.
