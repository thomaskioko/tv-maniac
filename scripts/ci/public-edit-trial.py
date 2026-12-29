import collections, gzip, json, os, statistics, subprocess, sys, time

FILE = "data/shows/api/src/commonMain/kotlin/com/thomaskioko/tvmaniac/shows/api/ShowReconciler.kt"
TARGET = "//ios-framework:TvManiac_ios_simulator_arm64"
source = open(FILE).read()
out = sys.argv[1]
os.makedirs(out, exist_ok=True)
flags = {
    "off": ["--@rules_kmp//config:native_caches=false", "--strategy=KotlinNativeLink=worker"],
    "on": ["--@rules_kmp//config:native_caches=true", "--strategy=KotlinNativeLink=worker"],
}
edit = 0


def build(mode, label, edits=True):
    global edit
    if edits:
        edit += 1
        open(FILE, "w").write(f"{source}\npublic fun trialEdit{edit}(): Int = {edit}\n")
    profile = f"{out}/{mode}-{label}.gz"
    start = time.monotonic()
    subprocess.run(["bazel", "build", "--config=ci", *flags[mode], f"--profile={profile}", "--noslim_profile",
                    "--experimental_profile_include_target_label", TARGET], check=True)
    seconds = time.monotonic() - start
    work = collections.defaultdict(lambda: [0, 0.0, 1e18, 0.0])
    for e in json.load(gzip.open(profile))["traceEvents"]:
        if e.get("cat") == "action processing":
            w = work[e.get("args", {}).get("mnemonic", "?")]
            w[0] += 1
            w[1] += e["dur"] / 1e6
            w[2] = min(w[2], e["ts"] / 1e6)
            w[3] = max(w[3], (e["ts"] + e["dur"]) / 1e6)
    print(f"RESULT {mode} {label} {seconds:.0f}s", flush=True)
    for name, (n, total, first, last) in sorted(work.items(), key=lambda i: -i[1][1])[:6]:
        print(f"RESULT    {name}: {n} actions, {total:.0f}s of work, from {first:.0f}s to {last:.0f}s", flush=True)
    return seconds


for mode in sys.argv[2].split(","):
    build(mode, "first", edits=False)
    build(mode, "warmup")
    times = [build(mode, f"edit{i}") for i in range(1, 4)]
    print(f"RESULT MEDIAN {mode} {statistics.median(times):.0f}s {[round(t) for t in times]}", flush=True)
