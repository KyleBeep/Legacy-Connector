#!/usr/bin/env python3
"""Measuring only (not for master), on a runner: alone.py <version>:<shard>/<shards>: every mod of manifest/<version>.json is link-checked ALONE with the
dependencies it really requires (what Modrinth declares, what its mods.toml names, then probe.py --resolve-deps). Results in build/sub/; jars stay in
RUNNER_TEMP."""
import json, pathlib, re, shutil, subprocess, sys, urllib.parse, urllib.request, zipfile

import measure

API = "https://api.modrinth.com/v2"
GAMES = ["1.18.1", "1.18", "1.18.2"]
BUILT_IN = {"forge", "minecraft", "fml", "java"}
# mod ids whose Modrinth project is named otherwise
SLUGS = {"selene": "moonlight", "alexsmobs": "alexs-mobs", "biomesoplenty": "biomes-o-plenty", "no_null_processors": "no-null-processors", "cloth_config": "cloth-config"}


def get(url):
    try:
        with urllib.request.urlopen(urllib.request.Request(url, headers=measure.UA), timeout=90) as r:
            return json.load(r)
    except Exception as x:
        print("request failed", url, x, flush=True)
        return None


def newest(project, game):
    order = [game] + [g for g in GAMES if g != game]
    q = urllib.parse.urlencode({"loaders": '["forge"]', "include_changelog": "false"})
    versions = get(API + "/project/%s/version?%s" % (urllib.parse.quote(project), q)) or []
    for g in order:
        for v in versions:
            if g in v["game_versions"] and v["files"]:
                return v
    return None


def fetch(version, dest):
    file = next((f for f in version["files"] if f.get("primary")), version["files"][0])
    target = dest / pathlib.PurePath(file["filename"].replace("\\", "/")).name
    if target.suffix.lower() == ".jar" and not target.exists():
        with urllib.request.urlopen(urllib.request.Request(file["url"].replace(" ", "%20"), headers=measure.UA), timeout=120) as r:
            target.write_bytes(r.read())
    return target.name


def toml(jar):
    """(mod ids the jar holds, ids its mods.toml requires), nested jars included in the first."""
    have, need = set(), set()
    try:
        with zipfile.ZipFile(jar) as z:
            text = z.read("META-INF/mods.toml").decode("utf-8", "replace") if "META-INF/mods.toml" in z.namelist() else ""
    except Exception:
        return have, need
    for block in re.split(r"(?m)^\s*(?=\[\[)", text):
        mid = re.search(r"(?m)^\s*modId\s*=\s*[\"']([^\"']+)", block)
        if not mid:
            continue
        if block.startswith("[[mods]]"):
            have.add(mid.group(1).lower())
        elif block.startswith("[[dependencies") and re.search(r"(?m)^\s*mandatory\s*=\s*true", block):
            need.add(mid.group(1).lower())
    return have, need


def dependencies(entry, game, dest):
    """Fills dest with what the mod requires; returns (files added, ids or projects nothing was found for)."""
    added, unmet, seen = [], [], set()
    first = get(API + "/version/" + entry["version"])
    queue = [(first, 0)] if first else []
    while queue:
        version, depth = queue.pop(0)
        for d in version.get("dependencies", []):
            if d.get("dependency_type") != "required" or depth > 2:
                continue
            key = d.get("project_id") or d.get("version_id")
            if not key or key in seen:
                continue
            seen.add(key)
            found = get(API + "/version/" + d["version_id"]) if d.get("version_id") else newest(d["project_id"], game)
            if not found or "forge" not in found["loaders"]:
                found = newest(d["project_id"], game) if d.get("project_id") else None
            if found:
                added.append(fetch(found, dest))
                queue.append((found, depth + 1))
            else:
                unmet.append(key)
    for round_no in range(3):
        have, need = set(BUILT_IN), set()
        for jar in dest.glob("*.jar"):
            h, n = toml(jar)
            have |= h
            need |= n
        missing = sorted(need - have - set(unmet))
        if not missing:
            break
        for mid in missing:
            for slug in dict.fromkeys((SLUGS.get(mid, mid), mid, mid.replace("_", "-"), mid.replace("_", ""))):
                version = newest(slug, game)
                if version:
                    name = fetch(version, dest)
                    if mid in set().union(*[toml(j)[0] for j in dest.glob("*.jar")]):
                        added.append(name)
                        break
            else:
                unmet.append(mid)
    return added, unmet


def main():
    game, shard = sys.argv[1].split(":")
    part, parts = (int(x) for x in shard.split("/"))
    measure.OUT.mkdir(parents=True, exist_ok=True)
    build = measure.gradle("createMinecraftArtifacts", "compileJava")
    if build.returncode:
        sys.exit(build.stdout[-6000:])
    sample = [e for e in json.loads((measure.HERE / "manifest" / (game + ".json")).read_text(encoding="utf-8"))["sample"] if e["kind"] != "dependency" and e["file"].lower().endswith(".jar")]
    source = measure.download(game)
    results = []
    for n, entry in enumerate(sample):
        if n % parts != part:
            continue
        name = pathlib.PurePath(entry["file"].replace("\\", "/")).name
        row = {"jar": name, "slug": entry["slug"], "game": game}
        try:
            dest = measure.TMP / "alone" / ("m%d" % n)
            dest.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(source / name, dest / name)
            row["added"], row["unmet"] = dependencies(entry, game, dest)
            tag = "%s.%d" % (game, n)
            out, detail = measure.TMP / (tag + ".json"), measure.TMP / (tag + ".detail.tsv")
            r = subprocess.run([sys.executable, str(measure.ROOT / "tools/compat/probe.py"), str(dest), "--mc", "1.18.2", "--version", "sub", "--source", "sub",
                                "--dry-run", "--no-history", "--no-native", "--resolve-deps", "2", "--json", str(out), "--detail", str(detail)],
                               cwd=measure.ROOT, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
            if r.returncode:
                row["error"] = r.stdout[-2000:]
            else:
                records = json.loads(out.read_text(encoding="utf-8"))
                row["record"] = next((x for x in records if x["jar"] == name), None)
                if row["record"]:
                    row["record"].pop("audit", None)
                row["set"] = [(x["jar"], x["result"]) for x in records if x["jar"] != name]
                lines = detail.read_text(encoding="utf-8").splitlines()
                row["symbols"] = [l.split("\t", 1)[1] for l in lines if l.startswith(name + "\t") and "\trefs\t" not in l]
                soft = pathlib.Path(str(detail) + ".soft.tsv")
                if soft.exists():
                    row["holders"] = [l.split("\t")[1:] for l in soft.read_text(encoding="utf-8").splitlines()[1:] if l.startswith(name + "\t")]
        except Exception as x:
            row["error"] = repr(x)
        results.append(row)
        print(name, (row.get("record") or {}).get("result"), len(row.get("symbols", [])), "added", row.get("added"), "unmet", row.get("unmet"), flush=True)
        (measure.OUT / ("alone-%s-%d.json" % (game, part))).write_text(json.dumps(results, indent=1), encoding="utf-8")


if __name__ == "__main__":
    main()
