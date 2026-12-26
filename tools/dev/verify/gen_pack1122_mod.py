"""Builds the test mod of the scenario pack1122-moves: a Forge 1.12.2 jar of our own code (SRG member names) with

* an entity whose box is not centred on its position: its own setPosition gives it the box and its own resetPositionToBB takes the position back, as
  a rocket in one flight mode does; it moves by nothing every tick and must stay where it is; its own copyDataFromOld takes a value that is not saved
  along to another dimension;
* a player who has the tag lcfast gets PlayerCapabilities.walkSpeed written through reflection, as an upgrade item does;
* a block item whose blockstate "inventory" variant names an OBJ model that is there twice: a red one under models/block, which Forge read, and a
  blue one under models/item.

The class files are compiled against stand-ins of the game's and Forge's classes written here (they stay out of the jar).

    py -3 tools/dev/verify/gen_pack1122_mod.py <out dir>      (writes <out dir>/lctestpack1122-1.0.jar; needs JDK 21's javac, JAVA_HOME or PATH)
"""
import importlib.util
import os
import struct
import subprocess
import sys
import tempfile
import zipfile
import zlib

# generators are run with python -I, which leaves this folder out of the import path: the one neighbour this needs is named
_spec = importlib.util.spec_from_file_location("gen_throw_mod", os.path.join(os.path.dirname(os.path.abspath(__file__)), "gen_throw_mod.py"))
_throw = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(_throw)
javac, stub = _throw.javac, _throw.stub

MODID = "lctestpack1122"
FML = "net/minecraftforge/fml/"
RUNTIME = "@java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.RUNTIME)"
ENTRY = "net.minecraftforge.registries.IForgeRegistryEntry"
ENTITY = "net.minecraft.entity.Entity"
BOX = "net.minecraft.util.math.AxisAlignedBB"
NBT = "net.minecraft.nbt.NBTTagCompound"

STUBS = dict([
    stub("net/minecraft/world/World", "public boolean field_72995_K;"),
    stub("net/minecraft/nbt/NBTTagCompound"),
    stub("net/minecraft/util/ResourceLocation", "public ResourceLocation(String a, String b) {}"),
    stub("net/minecraft/util/math/AxisAlignedBB",
         "public double field_72340_a, field_72338_b, field_72339_c, field_72336_d, field_72337_e, field_72334_f;"
         " public AxisAlignedBB(double a, double b, double c, double d, double e, double f) {}"),
    ("net/minecraft/entity/MoverType.java", "package net.minecraft.entity;\npublic enum MoverType { SELF }\n"),
    stub("net/minecraft/entity/Entity",
         "public net.minecraft.world.World field_70170_p; public double field_70165_t, field_70163_u, field_70161_v;"
         " public Entity(net.minecraft.world.World w) {} protected abstract void func_70088_a();"
         " protected abstract void func_70037_a(" + NBT + " t); protected abstract void func_70014_b(" + NBT + " t);"
         " protected void func_70105_a(float w, float h) {} public void func_70107_b(double x, double y, double z) {}"
         " public void func_174826_a(" + BOX + " b) {} public " + BOX + " func_174813_aQ() { return null; } public void func_174829_m() {}"
         " public void func_180432_n(Entity old) {} public void func_70091_d(MoverType t, double x, double y, double z) {}"
         " public void func_70071_h_() {} public java.util.Set<String> func_184216_O() { return null; } public boolean func_184211_a(String s) { return false; }", "abstract class"),
    stub("net/minecraft/entity/EntityLivingBase", "public EntityLivingBase(net.minecraft.world.World w) { super(w); }", "abstract class", ENTITY),
    stub("net/minecraft/entity/player/PlayerCapabilities"),
    stub("net/minecraft/entity/player/EntityPlayer",
         "public PlayerCapabilities field_71075_bZ; public EntityPlayer(net.minecraft.world.World w) { super(w); }", "abstract class",
         "net.minecraft.entity.EntityLivingBase"),
    stub("net/minecraft/block/material/Material", "public static Material field_151576_e;"),
    stub("net/minecraftforge/registries/IForgeRegistryEntry",
         "V setRegistryName(String n); public static class Impl<V extends IForgeRegistryEntry<V>> implements IForgeRegistryEntry<V> {"
         " public final V setRegistryName(String n) { return null; } }", "interface", generics="<V>"),
    stub("net/minecraftforge/registries/IForgeRegistry", "void register(V value);", "interface", generics="<V extends IForgeRegistryEntry<V>>"),
    stub("net/minecraft/block/Block",
         "public Block(net.minecraft.block.material.Material m) {} public Block func_149663_c(String n) { return this; }", "class",
         "net.minecraftforge.registries.IForgeRegistryEntry.Impl<Block>"),
    stub("net/minecraft/item/Item", "", "class", "net.minecraftforge.registries.IForgeRegistryEntry.Impl<Item>"),
    stub("net/minecraft/item/ItemBlock", "public ItemBlock(net.minecraft.block.Block b) {}", "class", "Item"),
    stub(FML + "common/registry/ForgeRegistries",
         "public static net.minecraftforge.registries.IForgeRegistry<net.minecraft.block.Block> BLOCKS;"
         " public static net.minecraftforge.registries.IForgeRegistry<net.minecraft.item.Item> ITEMS;"),
    stub(FML + "common/registry/EntityRegistry",
         "public static void registerModEntity(net.minecraft.util.ResourceLocation id, Class<? extends " + ENTITY + "> c, String name, int n,"
         " Object mod, int range, int frequency, boolean velocity) {}"),
    stub("net/minecraft/client/renderer/block/model/ModelResourceLocation", "public ModelResourceLocation(String a, String b) {}"),
    stub("net/minecraftforge/client/model/ModelLoader",
         "public static void setCustomModelResourceLocation(net.minecraft.item.Item i, int meta,"
         " net.minecraft.client.renderer.block.model.ModelResourceLocation l) {}"),
    stub(FML + "relauncher/Side", "public boolean isClient() { return false; }"),
    stub(FML + "common/event/FMLPreInitializationEvent", "public net.minecraftforge.fml.relauncher.Side getSide() { return null; }"),
    stub(FML + "common/eventhandler/EventBus", "public void register(Object o) {}"),
    stub("net/minecraftforge/common/MinecraftForge", "public static net.minecraftforge.fml.common.eventhandler.EventBus EVENT_BUS;"),
    stub("net/minecraftforge/event/entity/living/LivingEvent",
         "public net.minecraft.entity.EntityLivingBase getEntityLiving() { return null; }"
         " public static class LivingUpdateEvent extends LivingEvent {}"),
    (FML + "common/eventhandler/SubscribeEvent.java",
     "package net.minecraftforge.fml.common.eventhandler;\n" + RUNTIME + "\npublic @interface SubscribeEvent {}\n"),
    (FML + "common/Mod.java", "package net.minecraftforge.fml.common;\n" + RUNTIME + "\npublic @interface Mod {\n  String modid(); String name(); String version();\n"
     "  " + RUNTIME + " @interface EventHandler {}\n}\n"),
])

SOURCES = {
    "lctest/pack/PackMod.java": """package lctest.pack;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.PlayerCapabilities;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityRegistry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

@Mod(modid = "lctestpack1122", name = "LC test pack moves", version = "1.0")
public class PackMod {
    private boolean fast;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        Block motor = new Block(Material.field_151576_e).func_149663_c("lctestmotor");
        motor.setRegistryName("motor");
        ForgeRegistries.BLOCKS.register(motor);
        Item item = new ItemBlock(motor);
        item.setRegistryName("motor");
        ForgeRegistries.ITEMS.register(item);
        EntityRegistry.registerModEntity(new ResourceLocation("lctestpack1122", "boxed"), EntityBoxed.class, "lctestboxed", 1, this, 64, 3, true);
        MinecraftForge.EVENT_BUS.register(this);
        if (event.getSide().isClient()) Models.register(item);
    }

    @SubscribeEvent
    public void living(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (player.field_70170_p.field_72995_K) return;
        boolean wanted = player.func_184216_O().contains("lcfast");
        if (wanted == fast) return;
        fast = wanted;
        try {
            java.lang.reflect.Field speed = PlayerCapabilities.class.getDeclaredField("field_75097_g");
            speed.setAccessible(true);
            speed.setFloat(player.field_71075_bZ, wanted ? 0.3F : 0.1F);
            if (wanted) player.func_184211_a("lcwrote");
        } catch (ReflectiveOperationException e) {
            player.func_184211_a("lcfailed:" + e.getClass().getSimpleName());
        }
    }
}
""",
    "lctest/pack/Models.java": """package lctest.pack;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.item.Item;
import net.minecraftforge.client.model.ModelLoader;

public class Models {
    static void register(Item item) {
        ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation("lctestpack1122:motor", "inventory"));
    }
}
""",
    "lctest/pack/EntityBoxed.java": """package lctest.pack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MoverType;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.world.World;

public class EntityBoxed extends Entity {
    public int carried;
    public int moves;

    public EntityBoxed(World world) {
        super(world);
        func_70105_a(1.0F, 1.0F);
    }

    public void func_70107_b(double x, double y, double z) {
        super.func_70107_b(x, y, z);
        func_174826_a(new AxisAlignedBB(x - 1, y + 0.5, z - 1, x + 1, y + 2.5, z + 1));
    }

    public void func_174829_m() {
        AxisAlignedBB box = func_174813_aQ();
        field_70165_t = (box.field_72340_a + box.field_72336_d) / 2.0;
        field_70163_u = box.field_72338_b - 0.5;
        field_70161_v = (box.field_72339_c + box.field_72334_f) / 2.0;
    }

    public void func_70071_h_() {
        super.func_70071_h_();
        if (field_70170_p.field_72995_K) return;
        func_70107_b(field_70165_t, field_70163_u, field_70161_v);
        func_70091_d(MoverType.SELF, 0.0, 0.0, 0.0);
        moves++;
    }

    public void func_180432_n(Entity old) {
        super.func_180432_n(old);
        carried = ((EntityBoxed) old).carried;
    }

    protected void func_70088_a() {}
    protected void func_70037_a(NBTTagCompound tag) {}
    protected void func_70014_b(NBTTagCompound tag) {}
}
""",
}


def png(colour):
    """A 16x16 picture of one colour."""
    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xffffffff)
    rows = b"".join(b"\0" + bytes(colour) * 16 for _ in range(16))
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", 16, 16, 8, 2, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(rows)) + chunk(b"IEND", b"")


def cube(material):
    """A full cube as Wavefront OBJ."""
    out = ["mtllib %s.mtl" % material]
    out += ["v %d %d %d" % (x, y, z) for x in (0, 1) for y in (0, 1) for z in (0, 1)]
    out += ["vt 0 0", "vt 1 0", "vt 1 1", "vt 0 1", "usemtl %s" % material]
    for face in ((1, 2, 4, 3), (5, 7, 8, 6), (1, 5, 6, 2), (3, 4, 8, 7), (1, 3, 7, 5), (2, 6, 8, 4)):
        out.append("f " + " ".join("%d/%d" % (v, i + 1) for i, v in enumerate(face)))
    return ("\n".join(out) + "\n").encode()


def material(name, texture):
    return ("newmtl %s\nmap_Kd %s:items/%s\n" % (name, MODID, texture)).encode()


A = "assets/%s/" % MODID
RESOURCES = {
    "mcmod.info": ('[{"modid": "%s", "name": "LC test pack moves", "version": "1.0", "mcversion": "1.12.2"}]' % MODID).encode(),
    "pack.mcmeta": b'{"pack": {"pack_format": 3, "description": "lctestpack1122"}}',
    A + "blockstates/motor.json": ("""{"forge_marker": 1, "defaults": {"model": "%s:thing.obj", "transform": "forge:default-block"},
 "variants": {"normal": [{}], "inventory": [{}]}}""" % MODID).encode(),
    A + "models/block/thing.obj": cube("red"),
    A + "models/block/red.mtl": material("red", "red"),
    A + "models/item/thing.obj": cube("blue"),
    A + "models/item/blue.mtl": material("blue", "blue"),
    A + "models/item/motor.json": ('{"parent": "item/generated", "textures": {"layer0": "%s:items/absent"}}' % MODID).encode(),
    A + "textures/items/red.png": png((220, 30, 30)),
    A + "textures/items/blue.png": png((30, 60, 220)),
}


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    out = os.path.join(sys.argv[1], MODID + "-1.0.jar")
    os.makedirs(sys.argv[1], exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        src, classes = os.path.join(tmp, "src"), os.path.join(tmp, "classes")
        sources = dict(STUBS)
        sources.update(SOURCES)
        for rel, text in sources.items():
            path = os.path.join(src, rel)
            os.makedirs(os.path.dirname(path), exist_ok=True)
            with open(path, "w", encoding="utf-8") as f:
                f.write(text)
        subprocess.run([javac(), "--release", "8", "-proc:none", "-nowarn", "-Xlint:-options", "-d", classes] + [os.path.join(src, rel) for rel in sources], check=True)
        with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
            for name, data in sorted(RESOURCES.items()):
                z.writestr(name, data)
            for name in sorted(os.listdir(os.path.join(classes, "lctest", "pack"))):
                z.write(os.path.join(classes, "lctest", "pack", name), "lctest/pack/" + name)
    print(out)


if __name__ == "__main__":
    main()
