#!/usr/bin/env python3
"""One ranked list from the "DRIVE" lines of several runs of the automatic driver (docs/wiki/Diagnostics.md, "The driver").

    python tools/dev/drive_report.py [--limit N] [--expect "<name> ..."] [--state-in F] [--state-out F] <run> [<run> ...]
    python tools/dev/drive_report.py --faults [--known <folder> ...] [--limit N] <run folder> [...]

--faults reads downloaded run folders (legacyconnector-drive.txt, latest.log or log.txt, crash reports, a client run's report.md) and prints one
short list of distinct faults: crashes and mods that did not load first, then the driver's failures, then the logs' errors. A link or cast error
is one fault per message (a missing library one per package), anything else one per exception and top frame outside the game; over mods and
subjects. Each says whose it looks to be (layer, mod, a missing library; a guess from the frames) and whether --known's run of the same set had it.

A run is a log (latest.log, a suite's log.txt, logs/legacyconnector-drive.txt) or a folder that holds one; `name=path` names it, else the name is the
`drive-...` part of the path. Order of the list: runs that did not finish, failures (the same cause in one entry, most mods first), sure gaps, suspects
(the same method and occasion in one entry, most mods first). With the state an earlier report wrote (--state-in), failures that one did not have
come first of all. --expect names runs that must be there: a missing one is listed as unfinished. Standard library only; the logs are read as text, nothing of them is run.
"""
import argparse
import json
import os
import re
import sys

VERSIONS = {"mc125": "1.2.5", "mc1710": "1.7.10", "mc172": "1.7.2", "mc189": "1.8.9", "mc194": "1.9.4", "mc1102": "1.10.2", "mc1112": "1.11.2", "mc1122": "1.12.2", "mc1122b": "1.12.2",
            "mc1132": "1.13.2", "mc1144": "1.14.4", "mc1152": "1.15.2", "mc1165": "1.16.5", "mc1182": "1.18.2", "mc1192": "1.19.2", "mc120": "1.20",
            "mc1201": "1.20.1", "mc1201b": "1.20.1", "mc1204": "1.20.4", "mc1206": "1.20.6", "fabric1165": "Fabric 1.16.5", "fabric1182": "Fabric 1.18.2",
            "fabric1192": "Fabric 1.19.2", "fabric1201": "Fabric 1.20.1", "b173": "Beta 1.7.3",
            # the client scenes (scenarios/drive-client-*): what is only seen in a client
            "client-mc1710": "1.7.10 client", "client-mc1122": "1.12.2 client", "client-mc1122b": "1.12.2 client", "client-mc1165": "1.16.5 client", "client-mc1201": "1.20.1 client",
            "client-fabric1201": "Fabric 1.20.1 client"}
LOG_NAMES = ("legacyconnector-drive.txt", "latest.log", "log.txt")
PREFIX = re.compile(r"^\[[^\]]*\].*?\]: ")
FAILED = re.compile(r"^DRIVE FAILED (?!the )(?P<mod>\S+) (?P<object>tooltips \d+|\S+) (?P<step>.*?): (?P<type>[\w.$]+) \((?P<message>.*)\), at (?P<rest>.*?)"
                    r"(?: \(x(?P<count>\d+)\))?$")
DRIVER_FAILED = re.compile(r"^DRIVE FAILED: (?P<what>.*)$")
SUBJECT = re.compile(r"^DRIVE (?P<what>(?:block|item|entity|effect|enchantment|command|advancement|screen|feature|player) .*?)(?: \((?P<left>\d+) left\))?$")
GAP = re.compile(r"^(?:DRIVE GAPS )?\s*(?P<tier>GAP|suspect)\s+(?P<method>\S+): (?P<happened>.*?) x(?P<count>\d+), (?P<why>.*)$")
NOEFFECT = re.compile(r"^DRIVE NOEFFECT (?P<mod>\S+) (?P<object>\S+) (?P<check>\S+): (?P<what>.*)$")
CHECK = re.compile(r"^DRIVE CHECK (?P<check>\S+): (?P<flagged>\d+) of (?P<tried>\d+) flagged")
MOD = re.compile(r"^(?:DRIVE GAPS )?\s*== (?P<mod>\S+)$")


def messages(text):
    for line in text.splitlines():
        yield PREFIX.sub("", line, count=1).rstrip()


def parse(text):
    """{failures: {(mod, object, step): (type, message, frames, count)}, gaps: {(mod, method, occasion): (tier, count, why)}, unfinished: reason or None}"""
    failures, gaps = {}, {}
    noeffect, checks = {}, {}
    mod = None
    started = done = False
    last = driver = left = None
    for line in messages(text):
        if line.startswith(("DRIVE START:", "DRIVE CLIENT START")):
            started = True
        elif line.startswith(("DRIVE DONE:", "DRIVE CLIENT DONE")):
            done = True
        elif (m := DRIVER_FAILED.match(line)):
            driver = m["what"]
        elif (m := FAILED.match(line)):
            key = (m["mod"], m["object"], m["step"])
            count = int(m["count"] or 1)
            # the first sight of a failure has no count, the list at the end has it
            failures[key] = (m["type"], m["message"], m["rest"], max(count, failures.get(key, (0, 0, 0, 0))[3]))
        elif (m := NOEFFECT.match(line)):
            noeffect[(m["mod"], m["object"], m["check"])] = m["what"]
        elif (m := CHECK.match(line)):
            checks[m["check"]] = (int(m["flagged"]), int(m["tried"]))
        elif (m := MOD.match(line)):
            mod = m["mod"]
        elif (m := GAP.match(line)) and mod:
            occasion = re.sub(r" \([^()]*\)$", "", m["happened"])
            key = (mod, m["method"], occasion)
            count = int(m["count"])
            gaps[key] = (m["tier"], max(count, gaps.get(key, ("", 0, ""))[1]), m["why"])
        elif (m := SUBJECT.match(line)):
            last, left = m["what"], m["left"] or left
    unfinished = None
    if driver:
        unfinished = driver
    elif started and not done:
        unfinished = "no DRIVE DONE (crash, hang, time limit or a cut log); %sthe last subject named: %s" % (
            "%s subjects left, " % left if left else "", last or "none")
    return {"failures": failures, "gaps": gaps, "unfinished": unfinished, "noeffect": noeffect, "checks": checks}


def cause(kind, rest):
    """The same cause: the exception and the first frame of the layer, else of the mod, else the top one; without line numbers."""
    frames = dict(re.findall(r"(mod|layer) (\S+?)(?=,|$)", rest))
    top = rest.split(",")[0]
    frame = frames.get("layer") or frames.get("mod") or top
    return kind, re.sub(r":-?\d+$", "", frame)


def no_effect(runs):
    """(entries, left out): what ran without effect, one entry per kind of check over all mods; a kind that flags most of all is left out."""
    totals, found = {}, {}
    for name, r in runs:
        for check, (flagged, tried) in r.get("checks", {}).items():
            before = totals.get(check, (0, 0))
            totals[check] = (before[0] + flagged, before[1] + tried)
        for (mod, obj, check), what in r.get("noeffect", {}).items():
            entry = found.setdefault(check, {"mods": {}, "count": 0, "why": what, "key": (check, "")})
            entry["mods"].setdefault((mod, name), []).append(obj)
            entry["count"] += 1
    wrong = sorted(c for c, (flagged, tried) in totals.items() if tried >= 4 and flagged * 2 > tried)
    for entry in found.values():
        entry["tried"] = totals.get(entry["key"][0], (0, 0))[1]
    return [found[c] for c in sorted(found) if c not in wrong], wrong


def simple(method):
    return method.rsplit(".", 1)[-1]


def rank(runs):
    """runs: [(name, parsed)]. Returns (unfinished, failures, sure, suspect), each a ranked list of dicts."""
    unfinished = [{"run": name, "why": r["unfinished"]} for name, r in runs if r["unfinished"]]
    failures = {}
    for name, r in runs:
        for (mod, obj, step), (kind, message, rest, count) in r["failures"].items():
            entry = failures.setdefault(cause(kind, rest), {"mods": {}, "count": 0, "example": None})
            entry["mods"].setdefault((mod, name), []).append("%s %s" % (obj, step))
            entry["count"] += count
            entry["example"] = entry["example"] or "%s (%s), at %s" % (kind, message, rest)
    gaps = {"GAP": {}, "suspect": {}}
    for name, r in runs:
        for (mod, method, occasion), (tier, count, why) in r["gaps"].items():
            entry = gaps[tier].setdefault((simple(method), occasion), {"mods": {}, "count": 0, "why": why})
            entry["mods"].setdefault((mod, name), []).append(method)
            entry["count"] += count

    def ordered(found):
        return [dict(e, key=k) for k, e in sorted(found.items(), key=lambda i: (-len({m for m, _ in i[1]["mods"]}), -i[1]["count"], i[0]))]

    return unfinished, ordered(failures), ordered(gaps["GAP"]), ordered(gaps["suspect"])


def version(run):
    key = run.split("drive-", 1)[-1]
    return VERSIONS.get(key, run)


def state_key(entry):
    return "%s|%s" % entry["key"]


def state(ranked, runs, previous=None):
    """{"failures": {cause: [runs that had it]}}; a cause of an earlier report stays as long as one of its runs did not finish or is not here."""
    unfinished, failures = ranked[0], ranked[1]
    finished = {name for name, _ in runs} - {u["run"] for u in unfinished}
    out = {key: names for key, names in (previous or {}).get("failures", {}).items() if not set(names) <= finished}
    for e in failures:
        out[state_key(e)] = sorted({run for _, run in e["mods"]})
    return {"failures": out}


def render(ranked, limit=50, previous=None, silent=((), ())):
    unfinished, failures, sure, suspect = ranked
    out = ["%d runs unfinished, %d causes of failures, %d sure gaps, %d suspects" % (len(unfinished), len(failures), len(sure), len(suspect))]
    for u in unfinished:
        out.append("UNFINISHED %s (%s): %s" % (u["run"], version(u["run"]), u["why"]))

    def section(title, entries, head, detail):
        if not entries:
            return
        out.append("")
        out.append("== %s" % title)
        for n, e in enumerate(entries[:limit], 1):
            mods = sorted({m for m, _ in e["mods"]})
            out.append("%3d. %s: %d mod(s), x%d" % (n, head(e), len(mods), e["count"]))
            for (mod, run), what in sorted(e["mods"].items())[:8]:
                out.append("       %s (%s): %s" % (mod, version(run), detail(what)))
            if len(e["mods"]) > 8:
                out.append("       and %d more" % (len(e["mods"]) - 8))
        if len(entries) > limit:
            out.append("     and %d more entries (--limit)" % (len(entries) - limit))

    def few(what):
        return "; ".join(what[:3]) + ("; and %d more" % (len(what) - 3) if len(what) > 3 else "")

    if previous is not None:
        known = previous.get("failures", {})
        new = [e for e in failures if state_key(e) not in known]
        out.insert(1, "%d failures are new since the last report" % len(new))
        section("new failures since the last report", new, lambda e: e["example"], few)
        failures = [e for e in failures if state_key(e) in known]
    section("failures", failures, lambda e: e["example"], few)
    section("sure gaps", sure, lambda e: "%s not run when %s (%s)" % (e["key"][0], e["key"][1], e["why"]), few)
    section("suspects", suspect, lambda e: "%s not run when %s (%s)" % (e["key"][0], e["key"][1], e["why"]), few)
    entries, wrong = silent
    section("ran without effect (suspects, not failures)", entries, lambda e: "%s, %s (of %d looked at)" % (e["key"][0], e["why"], e["tried"]), few)
    for check in wrong:
        out.append("check '%s' flags most of what it looks at: left out" % check)
    return "\n".join(out)


def log_in(path):
    return [os.path.join(d, f) for f in LOG_NAMES for d in (path, os.path.join(path, "logs")) if os.path.isfile(os.path.join(d, f))]


def expand(spec):
    """A folder of downloaded artifacts stands for the runs in it."""
    if os.path.isdir(spec) and not log_in(spec):
        inner = sorted(os.path.join(spec, d) for d in os.listdir(spec)
                       if "drive-" in d and not d.endswith("-full-log") and os.path.isdir(os.path.join(spec, d)))
        if inner:
            return inner
    return [spec]


def read(spec):
    """(run name, text) of one argument; text None for a folder without a log."""
    name, path = spec.split("=", 1) if "=" in spec and not os.path.exists(spec) else (None, spec)
    if os.path.isdir(path):
        found = log_in(path)
        path = found[0] if found else path
    if not name:
        hits = re.findall(r"drive-(?:client-)?[a-z0-9]+", os.path.abspath(path).replace("\\", "/"))
        name = hits[-1] if hits else os.path.basename(path)
    if os.path.isdir(path):
        return name, None
    with open(path, encoding="utf-8", errors="replace") as f:
        return name, f.read()


# ---- --faults: distinct faults of one or a few runs, from every file a run leaves

LINK_ERRORS = ("ClassCastException", "NoSuchMethodError", "NoSuchFieldError", "NoClassDefFoundError", "ClassNotFoundException", "AbstractMethodError",
               "IllegalAccessError", "VerifyError", "IncompatibleClassChangeError")
MISSING_CLASS = ("NoClassDefFoundError", "ClassNotFoundException")
GAME = re.compile(r"^(java|javax|jdk|sun|net\.minecraft|net\.neoforged|com\.mojang|cpw|org\.spongepowered|it\.unimi|com\.google|org\.apache|io\.netty|org\.lwjgl)\.")
LAYER = re.compile(r"^(org\.kylebeep\.legacyconnector|legacyconnector)\.")
PLATFORM = ("java.", "net.minecraft", "net.neoforged", "org.kylebeep.", "legacyconnector.", "com.mojang.")
MIXIN = re.compile(r"\$[a-z]{3}\d{3}\$([a-z0-9_]+)\$")
LINE = re.compile(r"^\[[^\]]*\] \[[^\]]*/(?P<level>[A-Z]+)\] \[(?P<logger>[^\]]*)\]: (?P<text>.*)$")
EXCEPTION = re.compile(r"^(?:Caused by: )?(?P<type>(?:[a-z_]\w*\.)+[A-Z][\w$]*(?:Exception|Error|Throwable))(?:: (?P<message>.*))?$")
INLINE = re.compile(r"\b((?:java\.lang|java\.util)\.\w+(?:Exception|Error))(?:: (.*))?")
FRAME = re.compile(r"^\s+at (?:(?P<module>[^\s(]*)/)?(?P<method>[\w.$<>]+)\((?:[^:)]*(?::(?P<line>\d+))?)\)")
# what kind of sighting, worst first
KINDS = ("crash", "not loaded", "driver", "log", "scene")
# errors of the machine, not of the run: the narrator has no speech library on a runner
NOISE = ("com.mojang.text2speech",)


def frame_owner(module, method):
    """'game', 'layer', 'mod' or 'mixin:<mod>' for a frame; the module name of a log's trace says more than the package does."""
    mixin = MIXIN.search(method)
    if mixin:
        return "layer" if mixin[1] == "legacyconnector" else "mixin:" + mixin[1]
    module = (module or "").split("/")[-1].split("@")[0]
    if LAYER.match(method) or module == "legacyconnector":
        return "layer"
    return "game" if GAME.match(method) or module in ("minecraft", "neoforge") else "mod"


def normalized(message):
    return re.sub(r"\b([a-z0-9_]+):[a-z0-9_/.]+", r"\1:*", re.sub(r"\d+", "N", message or "")).strip()[:160]


def sighting(kind, error, message, frames, subject="", mod=None, count=1):
    """frames: [(owner, "a.b.C.m:12")] from the top."""
    error = error.rsplit(".", 1)[-1]
    inner = re.search(r"Exception (?:java\.lang\.)?(\w+(?:Error|Exception)): (\S+)", message or "")
    if error == "ExceptionInInitializerError" and inner:
        error, message = inner[1], inner[2]
    outside = [(o, f) for o, f in frames if o != "game"]
    mods = next((f for o, f in frames if o == "mod" or o.startswith("mixin:")), None)
    layers = next((f for o, f in frames if o == "layer"), None)
    # the top frame that is not the game's; a driver line does not say whether its layer frame lies above the mod's
    top = frames[0] if frames and frames[0][0] != "game" else next(((o, f) for o, f in outside if f == mods), outside[0] if outside else None)
    whose = "unclear"
    if top:
        whose = "layer" if top[0] == "layer" else "mod"
    if error in MISSING_CLASS:
        error = "MissingClass"
    if error == "MissingClass" or error in LINK_ERRORS:
        cast = re.search(r"class (\S+) cannot be cast to class (\S+)", message or "")
        if error == "MissingClass":
            name = re.split(r"[\s(]", (message or "?").strip())[0].replace("/", ".")
            detail = ".".join(name.split(".")[:3]) if name.count(".") > 2 else name
            whose = "layer" if name.startswith(PLATFORM) or name.startswith("net.minecraftforge") else "library"
        elif cast:
            source = cast[1] if cast[1].startswith(PLATFORM) else "a mod's class"
            detail = "%s cannot be %s" % (source, cast[2])
            if LAYER.match(cast[2]) or LAYER.match(cast[1]) or LAYER.match(cast[2].replace("net.minecraftforge.", "legacyconnector.")):
                whose = "layer"
        else:
            detail = normalized(message)
            if error != "ClassCastException" or "legacyconnector" in (message or ""):
                whose = "layer"
    elif error.startswith("Json"):
        detail = normalized(message)
        whose = "data"
    else:
        detail = re.sub(r":-?\d+$", "", top[1]) if top else normalized(message)
    return {"key": (error, detail), "kind": kind, "whose": whose, "message": message or "", "subject": subject, "mod": mod, "count": count,
            "top": top[1] if top else (frames[0][1] if frames else ""), "mod_frame": mods, "layer_frame": layers}


def driver_sightings(parsed):
    out = []
    for (mod, obj, step), (error, message, rest, count) in parsed["failures"].items():
        frames = []
        for i, part in enumerate(rest.split(", ")):
            label, _, name = part.rpartition(" ")
            if i == 0 or label in ("mod", "layer"):
                plain = re.sub(r":-?\d+$", "", name)
                owner = frame_owner(None, plain) if i == 0 else label
                frames.append((owner, name))
        subject = "%s %s" % (obj, step)
        if mod == "-":
            named = re.search(r"\b([a-z0-9_]+):[a-z0-9_]", subject)
            mod = named[1] if named else None
        out.append(sighting("driver", error, message, frames, subject, mod, count))
    return out


def log_sightings(text, crash=False):
    """The errors of a log (ERROR and FATAL traces, and what the layer reports in one line) or of a crash report."""
    out, lines = [], text.splitlines()
    level, header, logger, i = "", "", "", 0
    while i < len(lines):
        line = lines[i]
        head = LINE.match(line)
        if head:
            level, header, logger = head["level"], head["text"], head["logger"]
            said = head["text"]
            if "LegacyConnector/" in head["logger"] and "LegacyConnector/Drive" not in head["logger"] and level in ("WARN", "ERROR", "FATAL"):
                named = re.search(r"\bmod '?([a-z0-9_]+)'? (?:cannot|threw)|\bentry ([a-z0-9_]+):", said)
                mod = named and (named[1] or named[2])
                missing = re.search(r"cannot run here: missing class ([\w.$]+)", said)
                found = INLINE.search(said)
                if missing:
                    out.append(sighting("not loaded", "ClassNotFoundException", missing[1], [], "while loading", mod))
                elif found and not (i + 1 < len(lines) and (FRAME.match(lines[i + 1]) or EXCEPTION.match(lines[i + 1]))):
                    one = sighting("log", found[1], found[2], [], said[:100], mod)
                    if one["key"][0] != "MissingClass":
                        # the log cuts such a line anywhere, class names included: what the layer was doing tells one fault from another
                        report = said[:found.start()].rstrip(" :.(")
                        report = re.sub(r"\b([Mm]od) '?[a-z0-9_]+'? ", r"\1 * ", report)
                        report = re.sub(r"its [\w ]+ handler", "its * handler", normalized(report))
                        one["key"] = (one["key"][0], re.sub(r"^java\.lang\.$|: java\.lang$", "", report))
                        one["whose"] = "layer" if "could not be written" in report else one["whose"]
                    out.append(one)
            i += 1
            continue
        start = EXCEPTION.match(line)
        if not start or not (crash or level in ("ERROR", "FATAL") and not any(n in logger for n in NOISE)):
            i += 1
            continue
        chain = []
        while i < len(lines):
            cause_line = EXCEPTION.match(lines[i])
            if cause_line:
                chain.append((cause_line["type"], cause_line["message"], []))
            elif chain and (frame := FRAME.match(lines[i])):
                at = frame["method"] + (":" + frame["line"] if frame["line"] else "")
                chain[-1][2].append((frame_owner(frame["module"], frame["method"]), at, frame["module"]))
            elif not re.match(r"^\s+(\.\.\. \d+ more|at )|^Stacktrace:", lines[i]):
                break
            i += 1
        chain = [c for c in chain if c[2]]
        if chain:
            error, message, frames = chain[-1]
            module = next((m.split("/")[-1].split("@")[0] for o, _, m in frames if o == "mod" and m), None)
            out.append(sighting("crash" if crash else "log", error, message, [(o, f) for o, f, _ in frames], "" if crash else header[:100], module))
        if crash:
            break  # what follows repeats the trace
    return out


def slurp(path):
    with open(path, encoding="utf-8", errors="replace") as f:
        return f.read()


def run_sightings(folder):
    """Everything wrong that one run folder says."""
    files = {os.path.basename(p): p for p in log_in(folder)}
    log = files.get("latest.log") or files.get("log.txt")
    drive = files.get("legacyconnector-drive.txt") or log
    out, crashed = [], False
    for d in ("crash", "crash-reports", os.path.join("logs", "crash-reports")):
        d = os.path.join(folder, d)
        for name in sorted(os.listdir(d)) if os.path.isdir(d) else []:
            crashed = True
            out += log_sightings(slurp(os.path.join(d, name)), crash=True)
    if drive:
        parsed = parse(slurp(drive))
        out += driver_sightings(parsed)
        why = parsed["unfinished"]
        if why:
            missing = re.search(r"mod (\S+) did not load: .*?(ClassNotFoundException|NoClassDefFoundError): ([\w./$]+)", why)
            if missing:
                out.append(sighting("not loaded", missing[2], missing[3], [], "the driven mod", missing[1]))
            else:
                out.append(sighting("not loaded", "DriveUnfinished", re.sub(r"; .*", "", why), [], why[:100]))
    if log:
        out += log_sightings(slurp(log))
    report = os.path.join(folder, "report.md")
    if os.path.isfile(report):
        for what in re.findall(r"^- FAILED: (.*)$", slurp(report), re.M):
            if not (crashed and ("crash" in what or "got no matching answer" in what)):
                out.append(sighting("scene", "SceneFailed", what[:200], [], "report.md"))
    return out


def faults(specs):
    """[(fault, ...)] ranked, of the run folders named (a folder of downloaded artifacts stands for the runs in it)."""
    found = {}
    for spec in specs:
        for folder in expand(spec):
            hits = re.findall(r"drive-(?:client-)?[a-z0-9]+", os.path.abspath(folder).replace("\\", "/"))
            run = hits[-1] if hits else os.path.basename(os.path.normpath(folder))
            here = {}
            for s in run_sightings(folder):
                f = here.setdefault(s["key"], dict(s, mods=set(), runs={run}, counts={}))
                f["counts"][s["kind"]] = f["counts"].get(s["kind"], 0) + s["count"]
                if KINDS.index(s["kind"]) < KINDS.index(f["kind"]):
                    f["kind"] = s["kind"]
                if s["mod"]:
                    f["mods"].add(s["mod"])
                for part in ("mod_frame", "layer_frame", "top", "subject"):
                    f[part] = f[part] or s[part]
                if f["whose"] == "unclear":
                    f["whose"] = s["whose"]
            for key, f in here.items():
                # one occurrence often stands both in the log and in the driver's list
                f["count"] = max(f.pop("counts").values())
                into = found.setdefault(key, f)
                if into is not f:
                    into["mods"] |= f["mods"]
                    into["runs"] |= f["runs"]
                    into["count"] += f["count"]
                    into["kind"] = min(into["kind"], f["kind"], key=KINDS.index)
    return sorted(found.values(), key=lambda f: (f["whose"] == "data", KINDS.index(f["kind"]), -len(f["mods"]), -f["count"], f["key"]))


def render_faults(found, known=None, limit=30):
    """known: the faults of older runs; one is "had before" when a run of the same set had it."""
    older = {(run, f["key"]) for f in known or () for run in f["runs"]}
    sets = {run for f in known or () for run in f["runs"]}
    out = ["%d distinct faults" % len(found)]
    if known is not None:
        new = [f for f in found if not any((r, f["key"]) in older for r in f["runs"])]
        now = {(r, f["key"]) for f in found for r in f["runs"]}
        ran = {r for r, _ in now}
        out[0] += ", %d not in the older runs, %d of theirs not seen now" % (len(new), len({k for r, k in older - now if r in ran}))
        found = new + [f for f in found if f not in new]
    for n, f in enumerate(found[:limit], 1):
        mark = ""
        if known is not None:
            if any((r, f["key"]) in older for r in f["runs"]):
                mark = " [had before]"
            else:
                mark = " [NEW]" if f["runs"] & sets else " [no older run of this set]"
        mods = sorted(f["mods"])
        who = "" if not mods else ", %d mod(s): %s%s" % (len(mods), ", ".join(mods[:4]), ", ..." if len(mods) > 4 else "")
        error, detail = f["key"]
        out.append("%2d.%s %s, %s: %s %s" % (n, mark, f["kind"], "whose unclear" if f["whose"] == "unclear" else f["whose"], error, detail))
        out.append("    x%d%s (%s)" % (f["count"], who, ", ".join(sorted(f["runs"]))))
        example = f["subject"]
        if f["message"] and f["message"] not in detail:
            example = (example + " :: " if example else "") + f["message"][:140]
        if example:
            out.append("    e.g. %s" % example)
        frames = [("mod", f["mod_frame"]), ("layer", f["layer_frame"])]
        if f["top"] and f["top"] not in (f["mod_frame"], f["layer_frame"]):
            frames.insert(0, ("top", f["top"]))
        if any(v for _, v in frames):
            out.append("    " + "  ".join("%s %s" % (k, v) for k, v in frames if v))
    if len(found) > limit:
        out.append("and %d more (--limit)" % (len(found) - limit))
    return "\n".join(out)


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("runs", nargs="*")
    parser.add_argument("--limit", type=int, help="entries per section (50); with --faults, faults listed (30)")
    parser.add_argument("--faults", action="store_true", help="the distinct faults of run folders")
    parser.add_argument("--known", action="append", default=[], help="with --faults: an older run folder (may be given more than once)")
    parser.add_argument("--expect", default="", help="names of runs that must be there, separated by spaces")
    parser.add_argument("--state-in", help="what an earlier report wrote with --state-out; a file that is not there is no earlier report")
    parser.add_argument("--state-out")
    args = parser.parse_args(argv)
    if args.faults:
        print(render_faults(faults(args.runs), faults(args.known) if args.known else None, args.limit or 30))
        return
    args.limit = args.limit or 50
    found = [(name, text) for name, text in (read(r) for spec in args.runs for r in expand(spec)) if text is not None]
    runs = [(name, parse(text)) for name, text in found]
    missing = sorted(set(args.expect.split()) - {name for name, _ in runs})
    runs += [(name, {"failures": {}, "gaps": {}, "unfinished": "no log: the run did not start or left nothing"}) for name in missing]
    previous = None
    if args.state_in and os.path.isfile(args.state_in):
        with open(args.state_in, encoding="utf-8") as f:
            previous = json.load(f)
    for name, r in runs:
        if not (r["failures"] or r["gaps"] or r["unfinished"]):
            print("note: %s has no findings (or no DRIVE lines)" % name, file=sys.stderr)
    ranked = rank(runs)
    print(render(ranked, args.limit, previous, no_effect(runs)))
    if args.state_out:
        with open(args.state_out, "w", encoding="utf-8") as f:
            json.dump(state(ranked, runs, previous), f, indent=1, sort_keys=True)


if __name__ == "__main__":
    main()
