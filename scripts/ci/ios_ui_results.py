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


def summarize(nodes, github_output=None):
    cases = list(test_cases(nodes))
    if not cases:
        raise ValueError("No iOS UI tests ran")

    retries = recovered = failed = 0
    seconds = retry_seconds = 0.0
    details = []
    for case in cases:
        # Xcode reports the average duration on repeated cases.
        runs = [
            child for child in case.get("children", []) if child["nodeType"] in ("Repetition", "Test Case Run")
        ] or [case]
        retries += len(runs) - 1
        retry_seconds += sum(run["durationInSeconds"] for run in runs[1:])
        seconds += sum(run["durationInSeconds"] for run in runs)
        if case["result"] == "Failed":
            failed += 1
            details.append(f"- Failed `{case['nodeIdentifier']}`")
        elif case["result"] == "Passed" and any(run["result"] == "Failed" for run in runs):
            recovered += 1
            details.append(f"- Recovered `{case['nodeIdentifier']}`")

    if github_output:
        with open(github_output, "a") as output:
            print(f"retries={retries}", file=output)

    return "\n".join([
        f"### {os.environ.get('GITHUB_JOB', 'iOS UI tests')}",
        "",
        "| Tests | Retries | Recovered | Failed | Time in retries | Test time including retries |",
        "| ---: | ---: | ---: | ---: | ---: | ---: |",
        f"| {len(cases)} | {retries} | {recovered} | {failed} | {retry_seconds:.1f} s | {seconds:.1f} s |",
        "",
        *details,
    ])


if __name__ == "__main__":
    print(summarize(json.load(sys.stdin)["testNodes"], os.environ.get("GITHUB_OUTPUT")))
