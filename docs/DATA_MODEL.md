# Data Model & Algorithms

Companion to [`ANDROID_APP_SPEC.md`](ANDROID_APP_SPEC.md). Read this before
writing the data layer.

---

## 1. The bundled asset

`data/questions.json` is the source of truth for content. Copy it to
`app/src/main/assets/questions.json` at build time (a Gradle `Copy` task is
preferred over a committed duplicate, so the two cannot drift).

Its shape is formally described by
[`data/questions.schema.json`](../data/questions.schema.json). Summary:

```json
{
  "schemaVersion": 2,
  "bankVersion": "2026.11.29",
  "jurisdiction": "US-CA",
  "license": "M1/M2 (motorcycle)",
  "passingScorePercent": 80,
  "handbooks": [
    { "id": "DL665", "title": "California Motorcycle Handbook",
      "edition": "Rev. 2/2024", "url": "...", "licensing": "All rights reserved..." },
    { "id": "DL600", "title": "California Driver's Handbook",
      "edition": "Rev. 6/2025", "url": "...", "licensing": "CC BY-NC 4.0..." }
  ],
  "sources": [ { "title": "...", "url": "..." } ],
  "categories": [
    { "id": "gear", "name": "Protective Gear", "handbook": "DL665", "description": "..." }
  ],
  "questions": [
    {
      "id": "CA-MC-0043",
      "category": "gear",
      "handbook": "DL665",
      "difficulty": "easy",
      "style": "direct",
      "question": "Eye protection:",
      "options": ["...", "...", "..."],
      "correctIndex": 2,
      "explanation": "...",
      "handbookRef": { "section": "Face, Eye, and Ear Protection", "page": 9 },
      "tags": ["eye-protection"],
      "source": { "type": "dmv_sample_test", "ref": "Sample Test 1, Q5" }
    }
  ]
}
```

### Invariants the app may rely on

- `id` matches `^CA-MC-[0-9]{4}$`, is unique, and is **stable across bank
  versions**. Use it as the primary key; never key on list position.
- `options` has 3 or 4 entries, all distinct.
- `correctIndex` is 0-based and always a valid index into that question's own
  `options`. **Store the correct *option text* alongside the index** when you
  shuffle, so a shuffled presentation can be graded without unshuffling.
- `category` always resolves to an entry in `categories`.
- `difficulty` ∈ `easy | medium | hard`.
- `source.type` ∈ `dmv_sample_test | handbook_derived`.
- `handbookRef.section` is present on every question (`page` usually is).
- `handbook` ∈ `DL665 | DL600`, and **always equals the `handbook` of the
  question's category**. The validator enforces this, so you may rely on it:
  scoping by category and scoping by handbook can never disagree.
- `style` ∈ `direct | negative | scenario | tricky`. `direct` is plain recall;
  the other three are the ones that separate a 78% from an 84%.

Current contents: **1,021 questions**, 19 `dmv_sample_test` and 1,002
`handbook_derived`, across 33 categories — **480 `DL665`** and **541 `DL600`**.

---

## 2. Room schema

Four tables. Content is read-only at runtime; progress is the only mutable data.

### 2.1 `questions` (content, replaced on re-seed)

| Column | Type | Notes |
|---|---|---|
| `id` | TEXT | **PK**, e.g. `CA-MC-0043` |
| `category_id` | TEXT | FK → `categories.id` |
| `handbook` | TEXT | `DL665` / `DL600` — **index this; every scoped query uses it** |
| `difficulty` | TEXT | enum stored as text |
| `style` | TEXT | `direct` / `negative` / `scenario` / `tricky` |
| `question` | TEXT | |
| `options_json` | TEXT | JSON array of strings, in bank order |
| `correct_index` | INTEGER | index into `options_json` |
| `explanation` | TEXT | |
| `handbook_section` | TEXT | nullable |
| `handbook_page` | INTEGER | nullable |
| `tags_json` | TEXT | JSON array of strings |
| `source_type` | TEXT | `dmv_sample_test` / `handbook_derived` |
| `source_ref` | TEXT | nullable |

Indices: `handbook`, `category_id`, `difficulty`, `style`, `source_type`, plus a
composite `(handbook, category_id)` because that is the exam builder's hot path.

For search, add an FTS4 external-content table `questions_fts` over
`question`, `options_json`, `tags_json`. If FTS proves awkward, a `LIKE` query
over 229 rows is acceptable — but keep it off the main thread.

### 2.2 `categories` (content, replaced on re-seed)

| Column | Type | Notes |
|---|---|---|
| `id` | TEXT | **PK** |
| `name` | TEXT | |
| `handbook` | TEXT | `DL665` / `DL600` |
| `description` | TEXT | nullable |
| `sort_order` | INTEGER | position in the bank's `categories` array |

### 2.3 `question_stats` (progress, **never** cleared by re-seed)

One row per question, created lazily on first answer.

| Column | Type | Notes |
|---|---|---|
| `question_id` | TEXT | **PK**, FK → `questions.id` |
| `times_seen` | INTEGER | |
| `times_correct` | INTEGER | |
| `times_wrong` | INTEGER | |
| `consecutive_correct` | INTEGER | reset to 0 on a wrong answer |
| `last_seen_at` | INTEGER | epoch millis |
| `last_correct_at` | INTEGER | nullable |
| `mastered` | INTEGER | 0/1, derived — see §6 |

### 2.4 `exam_attempts` (progress) and `exam_answers`

| `exam_attempts` | Type | Notes |
|---|---|---|
| `id` | TEXT | **PK**, UUID; also the shuffle seed |
| `started_at` | INTEGER | epoch millis |
| `submitted_at` | INTEGER | nullable — **null means in progress** |
| `exam_type` | TEXT | `MOTORCYCLE` / `CAR` / `COMBINED` — snapshot at start |
| `question_count` | INTEGER | config snapshot at start |
| `pass_mark_percent` | INTEGER | config snapshot at start |
| `correct_count` | INTEGER | 0 until submitted |
| `passed` | INTEGER | 0/1, null until submitted |
| `elapsed_ms` | INTEGER | nullable |

| `exam_answers` | Type | Notes |
|---|---|---|
| `exam_id` | TEXT | FK → `exam_attempts.id`, `ON DELETE CASCADE` |
| `question_id` | TEXT | FK → `questions.id` |
| `position` | INTEGER | 0-based order within the exam |
| `shuffled_options_json` | TEXT | the exact order shown to the user |
| `selected_option_text` | TEXT | nullable until answered — **store text, not index** |
| `is_correct` | INTEGER | 0/1, nullable until answered |
| `flagged` | INTEGER | 0/1 |
| `answered_at` | INTEGER | nullable |

PK: (`exam_id`, `question_id`). Index on `exam_id`.

Storing `selected_option_text` rather than an index means a future re-shuffle,
option reword, or re-seed cannot silently change what the user appears to have
answered.

Config snapshots (`question_count`, `pass_mark_percent`) are copied onto the
attempt so that changing settings later does not retroactively change whether a
past exam passed.

---

## 3. Domain models

Keep Room entities out of the UI. Expose:

```kotlin
data class Question(
    val id: String,
    val category: Category,
    val handbook: Handbook,          // DL665 | DL600
    val difficulty: Difficulty,
    val style: QuestionStyle,        // DIRECT | NEGATIVE | SCENARIO | TRICKY
    val text: String,
    val options: List<String>,      // bank order
    val correctIndex: Int,
    val explanation: String,
    val handbookSection: String?,
    val handbookPage: Int?,
    val tags: List<String>,
    val isOfficialDmvSample: Boolean,
) {
    val correctOption: String get() = options[correctIndex]
    val isTricky: Boolean get() = style != QuestionStyle.DIRECT
}

data class PresentedQuestion(          // what the exam/practice UI renders
    val question: Question,
    val shownOptions: List<String>,    // possibly shuffled
    val selected: String? = null,
) {
    val isAnswered get() = selected != null
    val isCorrect get() = selected == question.correctOption
}
```

Grade by **comparing option text**, never by comparing indices across a shuffle.

---

## 4. Seeding

### 4.1 First run

1. Read `assets/questions.json` on `Dispatchers.IO`.
2. Parse with `kotlinx.serialization` (`ignoreUnknownKeys = true`, so a future
   bank with extra fields does not crash an older app).
3. Insert categories then questions in **one** Room transaction.
4. Record the seeded `bankVersion` in DataStore under `seeded_bank_version`.

Seeding MUST be idempotent: running it twice leaves the database identical.
Use `@Insert(onConflict = REPLACE)`.

### 4.2 Re-seed on update

On every app start, compare the asset's `bankVersion` with
`seeded_bank_version`:

- Equal → do nothing.
- Different → in one transaction, `REPLACE` all `categories` and `questions`
  rows, then **delete `question_stats` rows whose `question_id` no longer
  exists**. Leave every other progress row untouched.
- `exam_attempts` and `exam_answers` are never touched by a re-seed. An old
  attempt may reference a question that is gone; the results screen MUST handle a
  missing question by showing the stored answer text with a "question withdrawn"
  note rather than crashing.

If `schemaVersion` in the asset is greater than the app's supported version, log
and skip the re-seed rather than crash — the user keeps a working older bank.

---

## 5. Exam assembly

`BuildExamUseCase(config: ExamConfig, type: ExamType): List<Question>`

0. **Scope first.** Filter to the handbooks the exam type covers:
   `MOTORCYCLE` → `DL665`; `CAR` → `DL600`; `COMBINED` → both. Every later step
   operates only on that subset, and its size is the `N` used for quotas below
   (480, 541, or 1,021). Getting this wrong is the single most likely bug in the
   whole app, so make it the first thing the builder does and assert it in a test.
1. Start from the scoped question set.
2. **Category-proportional quota.** For each category in scope, target
   `round(config.questionCount * categorySize / N)`. Fix rounding drift by
   adding or removing from the largest categories until the total matches
   exactly. With a 25-question exam over 15 or 18 categories, most categories
   round to 1 or 2 — that is expected, and the drift fix is what makes the total
   land on 25.
3. **Within a category**, pick at random, but weight selection so the user sees
   material they are weak on without the exam becoming a review session. Weight
   each question:

   ```
   weight = 1.0
         + 2.0 * (timesWrong > 0 ? 1 : 0)      // ever missed
         + 1.0 * (timesSeen == 0 ? 1 : 0)      // never seen
         - 0.5 * (mastered ? 1 : 0)            // floor at 0.25
   ```

   This is a mock exam, not a drill: a mastered question must still be reachable.
4. No repeats within one exam.
5. Shuffle the final list order.
6. Per question, if `config.shuffleOptions`, shuffle `options` with
   `Random(seedOf(examId, questionId))` so the order is stable across rotation
   and process death. Persist the result in
   `exam_answers.shuffled_options_json` at exam creation, and **render from that
   column** rather than re-deriving.

Edge case: if `config.questionCount` exceeds the scoped set size, clamp to it and
surface a one-line notice. With 480 and 541 questions per scope this will not
happen at the offered exam lengths, but clamp anyway rather than crash.

**Practice set assembly** takes the same scope filter plus an optional category
and an optional style filter (`direct` only, or the non-`direct` styles) — see
spec §3.4. It uses the same weighting but does not create an `ExamAttempt`.

---

## 6. Mastery and the review queue

Definitions, to be implemented exactly as written so the UI numbers agree:

- **Seen** — `times_seen > 0`.
- **Mastered** — `consecutive_correct >= 3`. Any wrong answer sets
  `consecutive_correct = 0` and `mastered = 0`.
- **Needs review** — `times_wrong > 0 AND mastered = 0`.
- **Category mastery %** — `mastered_in_category / total_in_category * 100`.
- **Scope coverage** — computed only over questions in the active scope, so the
  denominator is 480, 541 or 1,021. Progress rows for out-of-scope questions are
  kept, never deleted, and simply excluded from the current numbers.
- **Weak categories** — the three categories with the lowest mastery %, counting
  only categories where at least one question has been seen; if fewer than three
  qualify, return what qualifies.

Review queue ordering: `times_wrong DESC, last_seen_at ASC`.

`mastered` is denormalized for cheap queries. Recompute it in the same
transaction that writes the answer; never let the two disagree.

### Streak

Consecutive calendar days, in the device's local time zone, on which at least one
question was answered. Derive from `max(last_seen_at)` per day rather than storing
a counter, so a time-zone change or clock adjustment cannot corrupt it. A day with
no activity breaks the streak; the current day does not break it until it ends.

---

## 7. Readiness

```
readiness = average(score% of the last 5 submitted exam_attempts)
```

Ordered by `submitted_at DESC`, in-progress attempts excluded. With zero
submitted attempts, readiness is undefined — render the zero state, do not
display 0%.

---

## 8. Things that have bitten this kind of app before

- Grading by index after shuffling options. Grade on text (§3).
- Re-shuffling on recomposition or rotation, so the user's selection appears to
  jump to a different answer. Persist the shown order (§5.6).
- Wiping progress on a content update. Re-seed replaces content tables only (§4.2).
- Letting a settings change rewrite history. Snapshot config onto the attempt (§2.4).
- Signalling correctness with color alone (spec §4.3).
- Leaking `DL600` questions into a motorcycle exam by filtering in the UI instead
  of the query (§5.0).
- Loading all 1,021 rows into one list state on the Browse screen. Page it.
- Computing a streak from a stored counter and corrupting it across midnight,
  DST, or travel. Derive it (§6).
