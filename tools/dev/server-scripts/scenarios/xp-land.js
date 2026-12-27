// Measuring only (never for master): biome map, heights, steps at biome borders, block hashes and chunk generation times of a fresh world.
if (typeof XP === "undefined") {
  var Sys = Java.type("java.lang.System"), TT = Java.type("net.minecraft.server.level.TicketType"), CP = Java.type("net.minecraft.world.level.ChunkPos");
  var HM = Java.type("net.minecraft.world.level.levelgen.Heightmap").Types, LV = Java.type("net.minecraft.world.level.Level");
  var Arr = Java.type("java.util.Arrays"), STATES = Java.type("net.minecraft.world.level.block.Block").BLOCK_STATE_REGISTRY;
  var STRAT = Java.type("net.minecraft.world.level.chunk.PalettedContainer$Strategy").SECTION_STATES;
  XP = { olds: [], step: 0, row: 0, ids: {}, names: [], n: 0, R: 10, i: -1, cur: null, stopped: false, pairs: { gg: [], oo: [], og: [], far: [] }, t: 0, hs: 0 };
  XP.say = function (s) { log.info("SERVERSCRIPT XP " + s); };
  var L = server.overworld(), CS = L.getChunkSource(), G = CS.getGenerator(), RS = CS.randomState(), SA = RS.sampler(), BS = G.getBiomeSource();
  XP.biome = function (x, z) { return String(BS.getNoiseBiome(x >> 2, 16, z >> 2, SA).unwrapKey().get().location()); };
  XP.height = function (x, z) { return G.getBaseHeight(x, z, HM.OCEAN_FLOOR_WG, L, RS); };
  XP.code = function (id) { if (XP.ids[id] === undefined) { XP.ids[id] = XP.n; XP.names.push(id); XP.n++; } var c = XP.ids[id]; return String.fromCharCode(65 + Math.floor(c / 26)) + String.fromCharCode(65 + c % 26); };
  XP.old = function (id) { return id.indexOf("minecraft:") != 0 && id.indexOf("terralith:") != 0; };
  XP.q = function (a) { a.sort(function (x, y) { return x - y; }); var f = function (p) { return a[Math.min(a.length - 1, Math.floor(a.length * p))]; }; return a.length ? "n=" + a.length + " p50=" + f(.5) + " p90=" + f(.9) + " p99=" + f(.99) + " max=" + a[a.length - 1] : "n=0"; };
  XP.near = function () {
    // areas 2 and 3: round the two old places, far from each other, with the most old ones beside them
    var best = [];
    XP.olds.forEach(function (o) { var n = 0; XP.olds.forEach(function (q) { if (Math.abs(q[0] - o[0]) <= 160 && Math.abs(q[1] - o[1]) <= 160) n++; }); best.push([n, o]); });
    best.sort(function (a, b) { return b[0] - a[0]; });
    var a = best[0], b = best.filter(function (q) { return Math.abs(q[1][0] - a[1][0]) > 700 || Math.abs(q[1][1] - a[1][1]) > 700; })[0];
    [a, b].forEach(function (q, k) { if (!q) return; var e = XP.areas[5 + 2 * k]; e.x = q[1][0] >> 4; e.z = q[1][1] >> 4; });
  };

  XP.CATS = ["NoiseChunk.<init>", "NoiseChunk.wrap", ".mapAll", ".hashCode", ".equals", "OldGround$Mixed.mapAll", "OldGround$Mixed.compute", "OldGround.at", "OldGround.make", "OldGround.mean", "OldGround$Places|places", "OldBiomeMap.replace", "OldBiomeMap$Overlay.at", "NearSea.beside", "ExploredLand", "Climate$Sampler.sample", "getNoiseBiome", "fillBiomesFromNoise", "doFill", "buildSurface", "applyBiomeDecoration", "createStructures", "applyCarvers", "iterateNoiseColumn", "LevelLightEngine", "computePreliminarySurfaceLevel"];
  XP.rec = function () {
    try { if (!XP.deep) { XP.deep = true; var mb = Java.type("java.lang.management.ManagementFactory").getPlatformMBeanServer(), ON = Java.type("javax.management.ObjectName");
      mb.invoke(new ON("com.sun.management:type=DiagnosticCommand"), "jfrConfigure", Java.to([Java.to(["stackdepth=512"], "java.lang.String[]")], "java.lang.Object[]"), Java.to(["[Ljava.lang.String;"], "java.lang.String[]")); } } catch (e) { XP.say("PROF depth " + e); }
    try { var r = new (Java.type("jdk.jfr.Recording"))(); r.enable("jdk.ExecutionSample").withPeriod(Java.type("java.time.Duration").ofMillis(10)); r.start(); XP.r = r; } catch (e) { XP.say("PROF " + e); XP.r = null; }
  };
  XP.stopRec = function (what) {
    if (!XP.r) return;
    try {
      var P = Java.type("java.nio.file.Path"), f = P.of("xp.jfr"); XP.r.stop(); XP.r.dump(f); XP.r.close(); XP.r = null;
      var ev = Java.type("jdk.jfr.consumer.RecordingFile").readAllEvents(f), all = 0, inc = {}, self = {}, step = Math.max(1, Math.floor(ev.size() / 5000)), used = 0;
      for (var i = 0; i < ev.size(); i += step) {
        var e = ev.get(i), st = e.getStackTrace(); if (st == null) continue; used++;
        var fr = st.getFrames(), names = [], n = fr.size();
        for (var k = 0; k < n; k++) { var m = fr.get(k).getMethod(), t = String(m.getType().getName()); names.push(t.substring(t.lastIndexOf(".") + 1) + "." + m.getName()); }
        if (n) self[names[0]] = (self[names[0]] || 0) + 1;
        var txt = "\n" + names.join("\n") + "\n";
        XP.CATS.forEach(function (c) { var hit = c.split("|").some(function (q) { return txt.indexOf(q) >= 0; }); if (hit) inc[c] = (inc[c] || 0) + 1; });
      }
      XP.say("PROF " + what + " samples=" + ev.size() + " read=" + used + " :: " + XP.CATS.map(function (c) { return c + "=" + (100 * (inc[c] || 0) / used).toFixed(1); }).join(" "));
      XP.say("SELF " + what + " :: " + Object.keys(self).sort(function (a, b) { return self[b] - self[a]; }).slice(0, 25).map(function (c) { return c + "=" + (100 * self[c] / used).toFixed(1); }).join(" "));
    } catch (e) { XP.say("PROF " + e); }
  };
  XP.areas = [];
  for (var k = 0; k < 5; k++) { XP.areas.push({ l: server.getLevel(LV.NETHER), x: 200 + 60 * k, z: 200, name: "nether" + k }); if (k < 4) XP.areas.push({ l: L, x: [300, -300, 500, -500][k], z: [300, 300, -500, -500][k], name: "over" + k }); }
}
(function () {
  if (tick < 700 || XP.stopped) return;
  if (XP.step == 0) {
    for (var r = 0; r < 8 && XP.row < 256; r++, XP.row++) {
      var z = (XP.row >> 1) * 64 - 4096 + 8, s = "";
      for (var i = 0; i < 64; i++) { var bx = (i + (XP.row & 1) * 64) * 64 - 4096 + 8, id = XP.biome(bx, z); s += XP.code(id); if (XP.old(id)) XP.olds.push([bx, z]); }
      XP.say("B " + XP.row + " " + s);
    }
    if (XP.row >= 256) { XP.step = 1; XP.row = 0; for (var i = 0; i < XP.names.length; i++) XP.say("ID " + i + " " + XP.names[i]); XP.say("OLD points " + XP.olds.length + " of 16384"); XP.near(); }
    return;
  }
  if (XP.step == 1) {
    if (XP.row == 0) XP.rec();
    var t0 = Sys.nanoTime();
    var z = XP.row * 200 - 4000, x0 = (XP.row * 977) % 6000 - 3000, o = XP.olds[Math.floor(XP.row * XP.olds.length / 20)]; if (XP.row < 20 && o) { x0 = o[0] - 320; z = o[1]; } var hs = [], bs = [];
    for (var i = 0; i < 160; i++) { hs.push(XP.height(x0 + i * 4, z)); bs.push(XP.old(XP.biome(x0 + i * 4, z))); }
    XP.t += Sys.nanoTime() - t0; XP.hs += 160;
    for (var i = 1; i < 160; i++) {
      var d = Math.abs(hs[i] - hs[i - 1]), k = bs[i] != bs[i - 1] ? "og" : bs[i] ? "oo" : "gg";
      XP.pairs[k].push(d);
      if (k == "og" && i > 4 && i < 156) XP.pairs.far.push(Math.abs(hs[i + 4] - hs[i - 5]));
    }
    XP.say("H " + XP.row + " " + hs.filter(function (v, i) { return i % 4 == 0; }).join(","));
    if (++XP.row >= 40) {
      XP.say("STEP 4 blocks game " + XP.q(XP.pairs.gg)); XP.say("STEP 4 blocks old " + XP.q(XP.pairs.oo)); XP.say("STEP 4 blocks border " + XP.q(XP.pairs.og)); XP.say("STEP 36 blocks across border " + XP.q(XP.pairs.far));
      XP.say("HEIGHT+BIOME QUERY us=" + (XP.t / XP.hs / 1000).toFixed(1));
      XP.stopRec('query'); XP.step = 2;
    }
    return;
  }
  var each = function (a, f) { for (var x = a.x - XP.R; x <= a.x + XP.R; x++) for (var z = a.z - XP.R; z <= a.z + XP.R; z++) f(new CP(x, z), x, z); };
  if (XP.cur == null) {
    if (++XP.i >= XP.areas.length) { XP.say("DONE"); XP.stopped = true; server.halt(false); return; }
    var a = XP.cur = XP.areas[XP.i]; a.t = Sys.nanoTime();
    if (a.name.indexOf('over') == 0) XP.rec(); a.t = Sys.nanoTime();
    each(a, function (p) { a.l.getChunkSource().addRegionTicket(TT.FORCED, p, 0, p); });
    return;
  }
  var a = XP.cur, full = 0;
  each(a, function (p, x, z) { if (a.l.getChunkSource().getChunkNow(x, z) != null) full++; });
  if (full < 441 && Sys.nanoTime() - a.t < 200e9) return;
  XP.say("GEN " + a.name + " chunks=" + full + " ms/chunk=" + ((Sys.nanoTime() - a.t) / 1e6 / full).toFixed(3));
  if (a.name.indexOf('over') == 0) XP.stopRec(a.name);
  if (a.l == server.overworld()) { var od = 0; each(a, function (p, x, z) { if (XP.old(XP.biome(x * 16 + 8, z * 16 + 8))) od++; }); XP.say("OLD chunks in " + a.name + ": " + od); }
  if (a.name == "never") {
    var line = [], old = 0;
    each(a, function (p, x, z) {
      var c = a.l.getChunkSource().getChunkNow(x, z), h = 1; if (c == null) return;
      if (XP.old(XP.biome(x * 16 + 8, z * 16 + 8))) old++;
      var ss = c.getSections();
      for (var i = 0; i < ss.length; i++) { if (ss[i].hasOnlyAir()) continue; var pk = ss[i].getStates().pack(STATES, STRAT), pe = pk.paletteEntries(), tx = i + ":"; for (var s = 0; s < pe.size(); s++) tx += pe.get(s) + ";";
        h = Arr.hashCode(Java.to([h, tx, pk.storage().isPresent() ? String(Arr.hashCode(pk.storage().get().toArray())) : "-"], "java.lang.Object[]")); }
      line.push(((h >>> 0) & 0xffffff).toString(16)); if (line.length == 21) { XP.say("C " + x + " " + line.join(" ")); line = []; }
    });
    XP.say("OLD chunks in over0: " + old);
  }
  each(a, function (p) { a.l.getChunkSource().removeRegionTicket(TT.FORCED, p, 0, p); });
  XP.cur = null;
})();
