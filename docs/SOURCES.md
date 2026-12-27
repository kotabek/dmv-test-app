# Sources & Provenance

How the question bank was built, what is quoted, what is original, and what I
could not confirm. Read this alongside §9 of
[`ANDROID_APP_SPEC.md`](ANDROID_APP_SPEC.md).

## Primary sources

| Source | Edition / retrieved | Used for |
|---|---|---|
| [California Motorcycle Handbook (DL 665)](https://www.dmv.ca.gov/portal/file/motorcycle-driver-handbook-pdf/) | **Rev. 2/2024**, retrieved 2026-11-29 | 480 questions |
| [California Driver's Handbook (DL 600)](https://www.dmv.ca.gov/portal/file/california-driver-handbook-pdf/) | **Rev. 6/2025**, retrieved 2026-11-29 | 541 questions |
| [Sample Motorcycle Drivers Written Test 1](https://www.dmv.ca.gov/portal/driver-education-and-safety/educational-materials/sample-driver-license-dl-knowledge-tests/sample-motorcycle-drivers-written-test-1/) | retrieved 2026-11-29 | 10 official questions |
| [Sample Motorcycle Drivers Written Test 2](https://www.dmv.ca.gov/portal/driver-education-and-safety/educational-materials/sample-driver-license-dl-knowledge-tests/sample-motorcycle-drivers-written-test-2/) | retrieved 2026-11-29 | 10 official questions |
| [DMV Learner's Permits page](https://www.dmv.ca.gov/portal/driver-licenses-identification-cards/learners-permits/) | retrieved 2026-11-29 | The 80% passing score |

No third-party practice-test site was used. Nothing in the bank was written from
memory.

## There is no pool of 1,000 official DMV questions

This matters, because sites advertise one. DMV publishes exactly **two**
motorcycle sample tests, of 10 questions each. Verified:

- The sample-test index page links only to motorcycle tests 1 and 2. Tests 3 and
  4 return HTTP 404.
- The pages are **not** randomized. Four separate loads returned the identical
  10 questions in the same order, so there is no larger hidden pool to harvest.
- The two tests share one question ("Grabbing the front brake or jamming down on
  the rear brake…", test 1 Q2 and test 2 Q6), so the official set is
  **19 unique questions**, not 20.
- The same 20 items appear in the 2021 edition of the handbook as "Knowledge Test
  Sample 1 / 2".

That is the entire public official question set. Any product claiming hundreds or
thousands of "real DMV questions" is selling authored questions too.

### Answer keys were verified twice

The sample-test pages grade server-side and ship no answer key in the HTML. The
keys were obtained by submitting the forms and reading DMV's own
"Correct answer:" response, then cross-checked against the keys printed in the
2021 handbook. Both agree exactly:

```
Test 1: 1b 2a 3c 4b 5c 6b 7c 8c 9a 10b
Test 2: 1a 2b 3a 4c 5a 6a 7a 8b 9b 10a
```

A script re-checks all 20 official slots — question text, option set and correct
answer — against the scraped DMV data on every rebuild of the bank.

## Why both handbooks

DMV states that motorcycle knowledge test questions are based on the Motorcycle
Handbook **and** the California Driver's Handbook. Separately, an applicant who
does not already hold a California license must pass the driver's knowledge test
as well as the motorcycle one. So DL 600 is squarely in scope, and it is the
larger document: it supplies signs, signals, right-of-way, speed law, parking,
DUI law and collision reporting, none of which DL 665 covers in depth.

The motorcycle handbook's own fact base supports roughly 450–500 genuinely
distinct questions. Past that point, more motorcycle questions would mean
rephrasing the same facts without adding knowledge. Reaching 1,000 with real
coverage required the second source rather than padding the first.

## The 1,002 authored questions

Written for this bank from the facts, figures and rules stated in the two
handbooks. Each carries `handbookRef.section` and usually a page number, so any
answer can be checked against the official document, and a `handbook` field
(`DL665` / `DL600`) so the app can scope an exam to the right test.

They are original wording, not handbook prose — see the licensing section below
for why that distinction is load-bearing.

Numbers, thresholds and legal limits were transcribed directly from the
handbooks and spot-checked: the three-quarters front-brake share, the two-second
and three-second following distances, 45° track crossings, the 100-foot signal
distance and 500/300-foot high-beam dimming distances, BAC limits of
0.08/0.04/0.01, the $30,000/$60,000/$15,000 insurance minimums, the
$1,000/10-day SR 1 reporting rule, the 4/6/8-point suspension thresholds, child
restraint heights and weights, and VC section numbers.

### Question styles

Each question carries a `style`, so the app can serve plain recall or the nasty
ones deliberately:

| Style | Count | What it is |
|---|---|---|
| `direct` | 860 | Plain recall of a stated fact |
| `tricky` | 130 | Every option plausible, separated by one number, direction or condition |
| `negative` | 22 | "Which is NOT", "never", "except" |
| `scenario` | 9 | A situation you must reason about rather than recall |

The `tricky` items are modelled on how DMV writes distractors: 300 feet versus
500 feet, wheels into the curb versus away from it, which brake to use in a
U-turn, 0.01% versus 0.04% versus 0.08%, 5 days to notify a sale versus 10 days
to transfer a purchase.

## Licensing — the two handbooks differ, and it matters

- **DL 600 (Driver's Handbook) is licensed CC BY-NC 4.0.** DMV's own copyright
  page states you are free to copy, distribute and adapt the material for
  **non-commercial educational purposes** with attribution to the California
  DMV. **Commercial use is prohibited without prior written permission.** If you
  monetize the app — paid download, subscription, or ads — the non-commercial
  term is a live problem for DL 600-derived content, and you would need DMV's
  written permission. DMV's required attribution string is:

  > "California Driver's Handbook, California Department of Motor Vehicles,
  > licensed under CC BY-NC 4.0."

- **DL 665 (Motorcycle Handbook) is all rights reserved.** Its copyright page
  states plainly that copying any part of it, printing and distributing copies,
  or writing your own version of it is not permitted. There is no CC license on
  it.

Because of that asymmetry, the bank contains **no handbook prose from either
document**. Facts and legal rules are not themselves copyrightable; only their
expression is. Every authored question is original wording that tests the
handbooks' substance and points back to the official section rather than
replacing it. That keeps the bank clear of DL 665's reservation of rights, and
makes the DL 600 question one of attribution rather than reproduction.

The 19 DMV-authored sample questions are reproduced verbatim, since DMV publishes
them for exactly this study purpose. They are tagged
`source.type = "dmv_sample_test"` so they can be filtered or removed in one query
if you ever want a bank with no DMV-authored text at all.

I am not a lawyer and this is not legal advice. If the app will be commercial,
get the licensing reviewed before launch.

## Known gaps and cautions

- **Exam length is not an official number.** DMV publishes the 80% passing score
  but does not publish how many questions the motorcycle knowledge test
  contains. The app defaults to 25 and must not claim that figure comes from
  DMV. See `ANDROID_APP_SPEC.md` §6.
- **Lane splitting: the two handbooks read differently.** DL 665's Lane
  Splitting section is written purely as a caution and never states the legal
  status. DL 600 says outright that "it is legal to share lanes with
  motorcycles, this is known as lane splitting." The bank reflects each source
  where it is cited, so the DL 665 questions stay within the caution and the
  DL 600 question states the legality. That is deliberate, not an inconsistency.
- **Road sign images are not included.** DL 600's sign section is largely
  pictorial. The bank covers sign shapes, colors and meanings in words, but a
  complete app would want the actual sign graphics, which are Caltrans material
  from dot.ca.gov and would need their own sourcing and licensing check.
- **The handbooks change.** DL 665 was last revised 2/2024 and DL 600 6/2025, and
  DMV says it adds sample questions periodically. Re-check both sample-test pages
  and both handbook revision dates before each release; see
  `ANDROID_APP_SPEC.md` §10.
- **Not legal advice.** Both handbooks note they are summaries, and that DMV,
  law enforcement and the courts follow the exact language of the Vehicle Code.
