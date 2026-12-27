// Measuring only (never for master): a world without a mark, then the same world with worldgen.oldBiomeGround = all.
if (typeof XE === "undefined") {
  var TT = Java.type("net.minecraft.server.level.TicketType"), CP = Java.type("net.minecraft.world.level.ChunkPos"), HM = Java.type("net.minecraft.world.level.levelgen.Heightmap").Types;
  var BP = Java.type("net.minecraft.core.BlockPos"), Tags = Java.type("net.minecraft.tags.BlockTags"), Fs = Java.type("java.nio.file.Files"), P = Java.type("java.nio.file.Path"), Arr = Java.type("java.util.Arrays");
  XE = { second: Fs.exists(P.of("xe-first.txt")), asked: false, stopped: false, IN: 8, OUT: 18, C: 300 };
  XE.say = function (s) { log.info("SERVERSCRIPT XP " + s); };
}
(function () {
  if (tick < 700 || XE.stopped) return;
  var l = server.overworld(), cs = l.getChunkSource(), R = XE.second ? XE.OUT : XE.IN, C = XE.C;
  var each = function (r, f) { for (var x = C - r; x <= C + r; x++) for (var z = C - r; z <= C + r; z++) f(x, z); };
  if (!XE.asked) { XE.asked = true; each(R, function (x, z) { var p = new CP(x, z); cs.addRegionTicket(TT.FORCED, p, 0, p); }); return; }
  var full = 0; each(R, function (x, z) { if (cs.getChunkNow(x, z) != null) full++; });
  if (full < (2 * R + 1) * (2 * R + 1)) return;
  var ground = function (x, z) {
    var c = cs.getChunkNow(x >> 4, z >> 4), y = c.getHeight(HM.OCEAN_FLOOR, x & 15, z & 15), at = new BP.MutableBlockPos();
    for (; y > -60; y--) { var s = c.getBlockState(at.set(new BP(x | 0, y | 0, z | 0))); if (s.blocksMotion() && !s.is(Tags.LOGS) && !s.is(Tags.LEAVES)) return y; }
    return y;
  };
  var biome = function (x, z) { return String(l.getNoiseBiome(x >> 2, 16, z >> 2).unwrapKey().get().location()); };
  var old = function (id) { return id.indexOf("minecraft:") != 0; };
  var hash = 7; each(XE.IN, function (x, z) { hash = Arr.hashCode(Java.to([hash, Arr.hashCode(cs.getChunkNow(x, z).getOrCreateHeightmapUnprimed(HM.OCEAN_FLOOR).getRawData())], "int[]")); });
  XE.say("EDGE launch " + (XE.second ? 2 : 1) + " chunks " + full + " explored heights hash " + hash);
  // the steps between neighbouring columns on the square rings between two chunks: 8 is the edge of the explored land, less lies in it, more outside
  for (var r = 4; r < R; r++) {
    var d = [], change = 0, olds = 0, lo = (C - r) * 16, hi = (C + r) * 16 + 15;
    for (var a = lo; a <= hi; a++) [[lo, a, lo - 1, a], [hi, a, hi + 1, a], [a, lo, a, lo - 1], [a, hi, a, hi + 1]].forEach(function (q) {
      d.push(Math.abs(ground(q[0], q[1]) - ground(q[2], q[3]))); var i = biome(q[0], q[1]), o = biome(q[2], q[3]); if (i != o) change++; if (old(o)) olds++; });
    d.sort(function (x, y) { return x - y; }); var sum = 0; d.forEach(function (v) { sum += v; });
    XE.say("RING " + r + " n=" + d.length + " mean=" + (sum / d.length).toFixed(2) + " p50=" + d[d.length >> 1] + " p90=" + d[Math.floor(d.length * .9)] + " p99=" + d[Math.floor(d.length * .99)] + " max=" + d[d.length - 1] + " over8=" + d.filter(function (v) { return v > 8; }).length + " biome changes=" + change + " old outside=" + olds);
  }
  if (!XE.second) {
    var f = P.of("config", "legacyconnector.properties"), t = String(Fs.readString(f)), n = t.replace(/^worldgen\.oldBiomeGround *= *new *$/m, "worldgen.oldBiomeGround = all");
    XE.say("CONFIG changed " + (t != n)); Fs.writeString(f, n); Fs.writeString(P.of("xe-first.txt"), "1");
  }
  XE.say("DONE"); XE.stopped = true; server.halt(false);
})();
