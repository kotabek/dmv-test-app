#!/usr/bin/env python3
"""Validate data/questions.json. Exit code 0 = clean, 1 = problems found.

Checks the things a JSON Schema cannot: correctIndex within bounds of this
question's own options, unique ids, unique question text, categories that
actually exist, and that every question carries a usable explanation.

Usage:  python3 tools/validate_questions.py [path/to/questions.json]
"""
import json
import os
import re
import sys

DEFAULT = os.path.join(os.path.dirname(os.path.abspath(__file__)),
                       os.pardir, "data", "questions.json")


def normalise(text):
    return re.sub(r"[^a-z0-9]+", "", text.lower())


def main(path):
    with open(path, encoding="utf-8") as handle:
        bank = json.load(handle)

    errors = []
    warnings = []

    category_ids = {c["id"] for c in bank.get("categories", [])}
    category_handbook = {c["id"]: c.get("handbook") for c in bank.get("categories", [])}
    if not category_ids:
        errors.append("no categories defined")

    seen_ids = {}
    seen_text = {}
    for question in bank.get("questions", []):
        qid = question.get("id", "<missing id>")

        if qid in seen_ids:
            errors.append("%s: duplicate id" % qid)
        seen_ids[qid] = True

        options = question.get("options") or []
        if len(options) < 3:
            errors.append("%s: needs at least 3 options, has %d" % (qid, len(options)))
        if len(set(options)) != len(options):
            errors.append("%s: two options have identical text" % qid)

        index = question.get("correctIndex")
        if not isinstance(index, int) or not 0 <= index < len(options):
            errors.append("%s: correctIndex %r is not a valid index into %d options"
                          % (qid, index, len(options)))

        if question.get("category") not in category_ids:
            errors.append("%s: category %r is not declared in categories[]"
                          % (qid, question.get("category")))
        elif question.get("handbook") != category_handbook[question["category"]]:
            errors.append("%s: handbook %r does not match its category's %r"
                          % (qid, question.get("handbook"),
                             category_handbook[question["category"]]))

        if question.get("style") not in ("direct", "negative", "scenario", "tricky"):
            errors.append("%s: style must be direct, negative, scenario or tricky"
                          % qid)

        if len(question.get("explanation", "")) < 10:
            errors.append("%s: explanation missing or too short" % qid)

        key = normalise(question.get("question", ""))
        if key and key in seen_text:
            errors.append("%s: question text duplicates %s" % (qid, seen_text[key]))
        seen_text[key] = qid

        if question.get("difficulty") not in ("easy", "medium", "hard"):
            errors.append("%s: difficulty must be easy, medium or hard" % qid)

        if question.get("source", {}).get("type") not in ("dmv_sample_test",
                                                          "handbook_derived"):
            errors.append("%s: unknown source.type" % qid)

        if not question.get("handbookRef", {}).get("section"):
            warnings.append("%s: no handbookRef.section, so the app cannot "
                            "link this question back to the handbook" % qid)

    for category in bank.get("categories", []):
        count = sum(1 for q in bank.get("questions", [])
                    if q.get("category") == category["id"])
        if count == 0:
            warnings.append("category %r has no questions" % category["id"])

    for warning in warnings:
        print("WARN  %s" % warning)
    for error in errors:
        print("ERROR %s" % error)

    questions = bank.get("questions", [])
    print("\n%d questions, %d categories, %d error(s), %d warning(s)"
          % (len(questions), len(category_ids), len(errors), len(warnings)))
    for book in ("DL665", "DL600"):
        print("  %s: %d" % (book, sum(1 for q in questions
                                      if q.get("handbook") == book)))
    for style in ("direct", "negative", "scenario", "tricky"):
        print("  style %-9s %4d" % (style, sum(1 for q in questions
                                               if q.get("style") == style)))
    return 1 if errors else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1] if len(sys.argv) > 1 else DEFAULT))
