"""Summarize xcresulttool test nodes for one iOS UI test destination."""

import json
import os
import sys


def test_cases(nodes):
    for node in nodes:
        if node["nodeType"] == "Test Case":
            yield node
        else:
            yield from test_cases(node.get("children", []))


def summarize(nodes):
    cases = list(test_cases(nodes))
    if not cases:
        raise ValueError("No iOS UI tests ran")

    retries = recovered = failed = 0
    seconds = 0.0
    details = []
    for case in cases:
        # Xcode reports the average duration on repeated cases.
        runs = [
            child for child in case.get("children", []) if child["nodeType"] in ("Repetition", "Test Case Run")
        ] or [case]
        retries += len(runs) - 1
        seconds += sum(run["durationInSeconds"] for run in runs)
        if case["result"] == "Failed":
            failed += 1
            details.append(f"- Failed `{case['nodeIdentifier']}`")
        elif case["result"] == "Passed" and any(run["result"] == "Failed" for run in runs):
            recovered += 1
            details.append(f"- Recovered `{case['nodeIdentifier']}`")

    return "\n".join([
        f"### {os.environ.get('GITHUB_JOB', 'iOS UI tests')}",
        "",
        "| Tests | Retries | Recovered | Failed | Test time including retries |",
        "| ---: | ---: | ---: | ---: | ---: |",
        f"| {len(cases)} | {retries} | {recovered} | {failed} | {seconds:.1f} s |",
        "",
        *details,
    ])


if __name__ == "__main__":
    print(summarize(json.load(sys.stdin)["testNodes"]))
