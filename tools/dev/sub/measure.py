#!/usr/bin/env python3
"""Measuring only (not for master), on a runner: measure.py <version>... : downloads manifest/<version>.json's jars, says what the loader makes of each
(Gradle task recognise) and link-checks them in the lane that would host them (probe.py, dry run). Results in build/sub/; jars stay in RUNNER_TEMP."""
import hashlib, json, os, pathlib, subprocess, sys, urllib.request

ROOT = pathlib.Path(__file__).resolve().parents[3]
HERE = pathlib.Path(__file__).parent
OUT = ROOT / "build" / "sub"
TMP = pathlib.Path(os.environ.get("RUNNER_TEMP") or "/tmp") / "sub"
UA = {"User-Agent": "mod-version-survey/1.0"}
LANE = {"1.2": "1.2.5", "1.3": "1.3.2", "1.4": "1.4.7", "1.5": "1.5.2", "1.6": "1.6.4", "1.7": "1.7.10", "1.8": "1.8.9", "1.9": "1.9.4", "1.10": "1.10.2",
        "1.11": "1.11.2", "1.12": "1.12.2", "1.13": "1.13.2", "1.14": "1.14.4", "1.15": "1.15.2", "1.16": "1.16.5", "1.17": "1.17.1", "1.18": "1.18.2",
        "1.19": "1.19.2", "1.20": "1.20.1", "1.0": "1.0", "1.1": "1.1"}
OBFUSCATED = ("1.0", "1.1", "1.2.5", "1.3.2", "1.4.7", "1.5.2", "1.6.4")


def lane(v):
    if v in ("1.7.2",):
        return v
    if v in ("1.19.3", "1.19.4"):
        return "1.20.1"
    return LANE[".".join(v.split(".")[:2])]


def download(v):
    doc = json.loads((HERE / "manifest" / (v + ".json")).read_text(encoding="utf-8"))
    dest = TMP / ("v-" + v)   # (no folder name a detector takes as a hint)
    dest.mkdir(parents=True, exist_ok=True)
    for e in doc["sample"]:
        f = dest / pathlib.PurePath(e["file"].replace("\\", "/")).name
        if f.exists():
            continue
        try:
            with urllib.request.urlopen(urllib.request.Request(e["url"].replace(" ", "%20"), headers=UA), timeout=120) as r:
                data = r.read()
        except Exception as x:
            print("download failed", e["file"], x, flush=True)
            continue
        algo = "sha1" if e.get("sha1") else "sha256"
        if hashlib.new(algo, data).hexdigest() != e[algo]:
            print("hash mismatch", e["file"], flush=True)
            continue
        f.write_bytes(data)
    return dest


def gradle(*args, **env):
    return subprocess.run([str(ROOT / "gradlew"), "-q", *args], cwd=ROOT, env={**os.environ, **env}, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)


def recognise(v, dest, force):
    listing = TMP / ("list-" + v + ".txt")
    listing.write_text("\n".join(str(p) for p in sorted(dest.iterdir())), encoding="utf-8")
    env = {"LC_SUB_FORCE": "1" if force else "0"}
    if lane(v) in OBFUSCATED:
        env["ORG_GRADLE_PROJECT_mappings125"] = "1"
    r = gradle("recognise", "-PjarList=" + str(listing), **env)
    rows = [l for l in r.stdout.splitlines() if l.startswith("R\t")]
    (OUT / (v + (".forced" if force else "") + ".recognised.tsv")).write_text("\n".join(rows) + "\n", encoding="utf-8")
    if r.returncode or not rows:
        print(r.stdout[-4000:], flush=True)
    print(v, "forced" if force else "as released", "taken", sum(l.split("\t")[2] == "taken" for l in rows), "of", len(rows), flush=True)


def probe(v, dest, variant=""):
    force = v in ("1.20", "1.19.4", "1.19.3")
    env = {**os.environ, "LC_SUB_FORCE": "2" if variant else "1" if force else "0"}
    mc = lane(v)
    if mc in OBFUSCATED:
        env["ORG_GRADLE_PROJECT_mappings125"] = "1"
    cmd = [sys.executable, str(ROOT / "tools/compat/probe.py"), str(dest), "--mc", mc, "--version", "sub", "--source", "sub", "--dry-run", "--no-history",
           "--no-native", "--json", str(OUT / (v + variant + ".json"))]
    if mc.split(".")[1] >= "13" and len(mc.split(".")[1]) == 2:
        cmd += ["--detail", str(OUT / (v + variant + ".detail.tsv"))]
    r = subprocess.run(cmd, cwd=ROOT, env=env, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
    print(v + variant, mc, "probe exit", r.returncode, flush=True)
    print(r.stdout[-3000:], flush=True)


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    build = gradle("createMinecraftArtifacts", "compileJava")
    if build.returncode:
        sys.exit(build.stdout[-6000:])
    for v in sys.argv[1:]:
        try:
            d = download(v)
            recognise(v, d, False)
            if v in ("1.20", "1.19.4", "1.19.3"):
                recognise(v, d, True)
            probe(v, d)
            if v in ("1.19.4", "1.19.3"):
                probe(v, d, ".as1192")
        except Exception as x:
            print(v, "FAILED", x, flush=True)
