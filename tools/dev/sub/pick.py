#!/usr/bin/env python3
"""Measuring only (not for master): which Forge mods exist for a release the layer does not name, and a sample of them.

usage: pick.py <cache-dir> <version>...     writes manifest/<version>.json beside this file (URLs and hashes, never a jar)

Per version: projects = Modrinth mod projects with the "forge" category that list the version; only = those with a Forge file for it and no Forge
file for any supported release (only121: nor for 1.21.1). The sample (at most 60, most downloaded first) is the "only" projects, then projects whose
Forge build for the version does not also list the supported release of its line. A supported release as argument gives its top 60 (the comparison)."""
import json, pathlib, sys, time, urllib.parse, urllib.request

API = "https://api.modrinth.com/v2"
UA = {"User-Agent": "mod-version-survey/1.0"}
SUPPORTED = "1.0 1.1 1.2.5 1.3.2 1.4.7 1.5.2 1.6.4 1.7.2 1.7.10 1.8.9 1.9.4 1.10.2 1.11.2 1.12.2 1.13.2 1.14.4 1.15.2 1.16.5 1.17.1 1.18.2 1.19.2 1.20.1".split()
LINE = {"1.0": "1.0", "1.1": "1.1", "1.2": "1.2.5", "1.3": "1.3.2", "1.4": "1.4.7", "1.5": "1.5.2", "1.6": "1.6.4", "1.7": "1.7.10", "1.8": "1.8.9",
        "1.9": "1.9.4", "1.10": "1.10.2", "1.11": "1.11.2", "1.12": "1.12.2", "1.13": "1.13.2", "1.14": "1.14.4", "1.15": "1.15.2", "1.16": "1.16.5",
        "1.17": "1.17.1", "1.18": "1.18.2", "1.19": "1.19.2", "1.20": "1.20.1"}
SIZE, LOOK = 60, 500   # sample size; how many projects, by downloads, are looked at to fill it


def get(url):
    for attempt in range(6):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=90) as r:
                left = r.headers.get("X-Ratelimit-Remaining")
                if left is not None and int(left) < 10:
                    time.sleep(int(r.headers.get("X-Ratelimit-Reset") or 30) + 1)
                return json.load(r)
        except Exception:
            if attempt == 5:
                raise
            time.sleep(5 * (attempt + 1))


def search(v):
    f = json.dumps([["versions:%s" % json.dumps(v)], ["categories:forge"], ["project_type:mod"]])   # quoted: "1.20" and "1.10" else read as numbers
    hits, offset = [], 0
    while True:
        page = get(API + "/search?" + urllib.parse.urlencode({"facets": f, "index": "downloads", "limit": 100, "offset": offset}))
        hits += page["hits"]
        offset += 100
        if offset >= page["total_hits"] or not page["hits"]:
            return hits


class Projects:
    def __init__(self, cache):
        self.dir = cache
        cache.mkdir(parents=True, exist_ok=True)

    def forge(self, pid):
        """The project's Forge versions, newest first."""
        f = self.dir / (pid + ".json")
        if f.exists():
            return json.loads(f.read_text(encoding="utf-8"))
        out = []
        for v in get(API + "/project/%s/version?%s" % (pid, urllib.parse.urlencode({"loaders": '["forge"]', "include_changelog": "false"}))):
            file = next((x for x in v["files"] if x.get("primary")), v["files"][0] if v["files"] else None)
            if file:
                out.append({"id": v["id"], "game": v["game_versions"], "file": file["filename"], "url": file["url"], "sha1": file["hashes"]["sha1"],
                            "sha512": file["hashes"]["sha512"], "size": file["size"],
                            "deps": [d["project_id"] for d in v.get("dependencies", []) if d.get("dependency_type") == "required" and d.get("project_id")]})
        f.write_text(json.dumps(out), encoding="utf-8")
        return out


def pick(v, projects):
    line = ".".join(v.split(".")[:2])
    base, supported = LINE[line], v in SUPPORTED
    hits = search(v)
    result = {"version": v, "lineRelease": base, "projects": len(hits), "only": None, "only121": None, "sample": []}
    newest = lambda pid: next((x for x in projects.forge(pid) if v in x["game"]), None)
    chosen = []
    if not supported:
        only = []
        for h in hits:
            # (a project whose list holds a supported version may have it for another loader only; it is not looked at: the count is a lower bound)
            if set(h["versions"]) & set(SUPPORTED):
                continue
            files = projects.forge(h["project_id"])
            if newest(h["project_id"]) and not any(set(x["game"]) & set(SUPPORTED) for x in files):
                only.append(h)
        result["only"] = len(only)
        result["only121"] = sum(1 for h in only if not any("1.21.1" in x["game"] for x in projects.forge(h["project_id"])))
        chosen = [(h, newest(h["project_id"]), "only") for h in only[:SIZE]]
    have = {h["project_id"] for h, _, _ in chosen}
    for h in hits[:LOOK]:
        if len(chosen) >= SIZE:
            break
        x = None if h["project_id"] in have else newest(h["project_id"])
        if not x or not supported and base in x["game"]:
            continue
        chosen.append((h, x, "base" if supported else "own-build"))
    seen, files = {h["project_id"] for h, _, _ in chosen}, set()

    def add(slug, x, kind):
        if x["file"] not in files:
            files.add(x["file"])
            result["sample"].append({"slug": slug, "kind": kind, "file": x["file"], "url": x["url"], "sha1": x["sha1"], "sha512": x["sha512"],
                                     "size": x["size"], "version": x["id"], "game": x["game"]})

    def deps(x, depth):
        for pid in x["deps"]:
            if depth < 3 and pid not in seen:
                seen.add(pid)
                d = newest(pid)
                if d:
                    add(pid, d, "dependency")
                    deps(d, depth + 1)

    for h, x, kind in chosen:
        add(h["slug"], x, kind)
        deps(x, 0)
    return result


if __name__ == "__main__":
    projects = Projects(pathlib.Path(sys.argv[1]))
    out = pathlib.Path(__file__).parent / "manifest"
    out.mkdir(exist_ok=True)
    for v in sys.argv[2:]:
        r = pick(v, projects)
        (out / (v + ".json")).write_text(json.dumps(r, indent=1) + "\n", encoding="utf-8")
        kinds = {k: sum(1 for s in r["sample"] if s["kind"] == k) for k in ("only", "own-build", "base", "dependency")}
        print(v, "projects", r["projects"], "only", r["only"], "only121", r["only121"], kinds, flush=True)
