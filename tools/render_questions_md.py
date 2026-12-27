#!/usr/bin/env python3
"""Regenerate docs/QUESTIONS.md from data/questions.json.

data/questions.json is the source of truth; the Markdown is a readable view of
it. Run this after editing the JSON so the two never drift apart.

Usage:  python3 tools/render_questions_md.py
"""
import json
import os
import sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), os.pardir)
SRC = os.path.join(ROOT, "data", "questions.json")
DEST = os.path.join(ROOT, "docs", "QUESTIONS.md")
LETTERS = "ABCD"


def main():
    with open(SRC, encoding="utf-8") as handle:
        bank = json.load(handle)

    questions = bank["questions"]
    official = [q for q in questions if q["source"]["type"] == "dmv_sample_test"]

    out = []
    w = out.append

    w("# California M1/M2 Motorcycle Knowledge Test — Question Bank\n")
    w("<!-- GENERATED FILE. Edit data/questions.json, then run "
      "tools/render_questions_md.py. -->\n")
    w("| | |")
    w("|---|---|")
    w("| Bank version | `%s` |" % bank["bankVersion"])
    w("| Questions | **%d** (%d published by DMV, %d written from the handbooks) |"
      % (len(questions), len(official), len(questions) - len(official)))
    for book in bank.get("handbooks", []):
        w("| %s | %s (%s) — %d questions |"
          % (book["id"], book["title"], book["edition"],
             sum(1 for q in questions if q["handbook"] == book["id"])))
    w("| Jurisdiction | California (%s) |" % bank["license"])
    w("| Passing score | %d%% |" % bank["passingScorePercent"])
    w("")
    w("Correct answers are marked **✓**. Every question cites the handbook "
      "section it comes from.\n")

    w("## Contents\n")
    last_book = None
    for category in bank["categories"]:
        if category.get("handbook") != last_book:
            last_book = category["handbook"]
            title = next((b["title"] for b in bank.get("handbooks", [])
                          if b["id"] == last_book), last_book)
            w("\n**%s (%s)**\n" % (title, last_book))
        count = sum(1 for q in questions if q["category"] == category["id"])
        anchor = category["name"].lower()
        for ch in "&,/()":
            anchor = anchor.replace(ch, "")
        anchor = anchor.replace(" ", "-").replace("--", "-")
        w("- [%s](#%s) — %d questions" % (category["name"], anchor, count))
    w("")

    last_book = None
    for category in bank["categories"]:
        rows = [q for q in questions if q["category"] == category["id"]]
        if not rows:
            continue
        if category.get("handbook") != last_book:
            last_book = category["handbook"]
            title = next((b["title"] for b in bank.get("handbooks", [])
                          if b["id"] == last_book), last_book)
            w("---\n")
            w("# %s (%s)\n" % (title, last_book))
        w("## %s\n" % category["name"])
        if category.get("description"):
            w("*%s*\n" % category["description"])
        for question in rows:
            tag = (" `DMV official`"
                   if question["source"]["type"] == "dmv_sample_test" else "")
            if question.get("style") and question["style"] != "direct":
                tag += " `%s`" % question["style"]
            w("### %s%s\n" % (question["id"], tag))
            w("**%s**\n" % question["question"])
            for i, option in enumerate(question["options"]):
                mark = " **✓**" if i == question["correctIndex"] else ""
                w("- %s. %s%s" % (LETTERS[i], option, mark))
            w("")
            w("> %s" % question["explanation"])
            ref = question.get("handbookRef", {})
            bits = []
            if ref.get("section"):
                page = ", p. %d" % ref["page"] if ref.get("page") else ""
                bits.append("Handbook: *%s*%s" % (ref["section"], page))
            if question["source"].get("ref"):
                bits.append("Source: %s" % question["source"]["ref"])
            bits.append("Difficulty: %s" % question["difficulty"])
            bits.append("Style: %s" % question.get("style", "direct"))
            w(">")
            w("> %s" % " · ".join(bits))
            w("")

    w("---\n")
    w("## Sources\n")
    for source in bank.get("sources", []):
        w("- [%s](%s)" % (source["title"], source["url"]))
    w("")

    with open(DEST, "w", encoding="utf-8") as handle:
        handle.write("\n".join(out))
    print("wrote %s (%d questions)" % (DEST, len(questions)))
    return 0


if __name__ == "__main__":
    sys.exit(main())
