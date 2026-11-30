#!/usr/bin/env python3
"""Summary of a known-issues run (-Dknown.issues=report).

Lists which registered bugs failed, what failed WITHOUT being a known bug, and which known bugs no
longer fail. Reads the Allure result files: in report mode KnownIssueExtension still marks every
affected test with a "known issue" parameter.

    python3 scripts/known_issues_summary.py target/allure-results

Writes a Markdown table to the GitHub job summary ($GITHUB_STEP_SUMMARY; stdout locally) and
annotations (warning = known bug, error = new failure, notice = known bug looks fixed).
Exit code: 0 when every failure is a known bug, 1 on a new failure or when no results were written.
So the weekly run is green while only known bugs fail, and red when something new breaks.
"""

import glob
import json
import os
import sys
from collections import defaultdict

results_dir = sys.argv[1] if len(sys.argv) > 1 else "target/allure-results"
summary_file = os.environ.get("GITHUB_STEP_SUMMARY")


def out(text=""):
    if summary_file:
        with open(summary_file, "a", encoding="utf-8") as f:
            f.write(text + "\n")
    else:
        print(text)


def annotate(level, title, message):
    print(f"::{level} title={title}::{message}".replace("\n", " "))


def bug_number(bug_id):
    return int(bug_id.split("-")[1])


results = [json.load(open(f, encoding="utf-8")) for f in glob.glob(os.path.join(results_dir, "*-result.json"))]

if not results:
    annotate("error", "Known issues run did not complete", f"no Allure results in {results_dir}")
    out("## Known issues run\n\n### ❌ The run did not complete: no test results were written")
    sys.exit(1)

known = defaultdict(lambda: {"description": "", "tests": defaultdict(set)})
fixed = defaultdict(set)
unknown = []
passed = 0

for r in results:
    params = {p["name"]: p.get("value", "") for p in r.get("parameters", [])}
    where = f"{params.get('market', '?')} · {params.get('browser', '?')}"
    issue = params.get("known issue")
    failed = r["status"] in ("failed", "broken")
    passed += r["status"] == "passed"

    if issue:
        bug_id, _, description = issue.partition(": ")

        if failed:
            known[bug_id]["description"] = description
            known[bug_id]["tests"][r["name"]].add(where)
        elif r["status"] == "passed":
            fixed[bug_id].add(f"{r['name']} [{where}]")
    elif failed:
        message = (r.get("statusDetails") or {}).get("message", "").split("\n")[0]
        unknown.append((r["name"], where, message))

total_known = sum(len(w) for k in known.values() for w in k["tests"].values())

out("## Known issues run\n")
out("| | |\n|---|---|")
out(f"| Passed | {passed} |\n| Failed: known bugs | {total_known} |")
out(f"| **Failed: NOT a known bug** | **{len(unknown)}** |\n| Known bugs that no longer fail | {len(fixed)} |\n")

if unknown:
    out("### ❌ Failures that are NOT a known bug\n")
    out("New bug or broken test: investigate, then fix it or register it in `KnownIssues.java`.\n")
    out("| Test | Where | Error |\n|---|---|---|")
    for name, where, message in unknown:
        out(f"| {name} | {where} | {message[:160].replace('|', '\\|')} |")
        annotate("error", f"New failure: {name}", f"[{where}] {message}")
    out()

if known:
    out("### Known bugs (still failing)\n\n| Bug | Description | Failing tests |\n|---|---|---|")
    for bug_id in sorted(known, key=bug_number):
        entry = known[bug_id]
        tests = [f"{name} ({', '.join(sorted(where))})" for name, where in entry["tests"].items()]
        out(f"| {bug_id} | {entry['description'].replace('|', '\\|')} | {'<br>'.join(tests)} |")
        annotate("warning", f"{bug_id} still open", f"{entry['description']} — {len(tests)} failing test(s)")
    out()

if fixed:
    out("### ✅ Known bugs that no longer fail — fixed? Remove them from the register\n")
    for bug_id in sorted(fixed, key=bug_number):
        out(f"- **{bug_id}**: {', '.join(sorted(fixed[bug_id]))}")
        annotate("notice", f"{bug_id} looks fixed", f"passed — remove {bug_id} from KnownIssues.java")

sys.exit(1 if unknown else 0)
