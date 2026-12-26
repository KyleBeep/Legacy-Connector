package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.mojang.datafixers.DSL;
import com.mojang.serialization.Dynamic;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.TagParser;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

class EntityUpgradeTest {
    private static final String STAND = "{id:\"minecraft:armor_stand\",HandItems:[{id:\"minecraft:diamond\",Count:1b,tag:{mark:5}},{}]}";
    private static final String CART = "{id:\"some:cart\",Items:[{Slot:0b,id:\"minecraft:diamond\",Count:2b,tag:{mark:6}}]}";

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static CompoundTag tag(String text) {
        try {
            return TagParser.parseTag(text);
        } catch (Exception e) {
            throw new IllegalArgumentException(text, e);
        }
    }

    private static CompoundTag game(DSL.TypeReference type, CompoundTag tag, int from, int to) {
        return (CompoundTag) DataFixers.getDataFixer().update(type, new Dynamic<>(NbtOps.INSTANCE, tag), from, to).getValue();
    }

    private static CompoundTag apart(EntityUpgrade.Kind kind, DSL.TypeReference type, CompoundTag root, int from) {
        return EntityUpgrade.apart(kind, root, rest -> game(type, rest, from, 3955), one -> game(References.ENTITY, one, from, 3955));
    }

    @Test
    void anEntityFileWithAModsEntityKeepsItemData() {
        CompoundTag out = apart(EntityUpgrade.Kind.ENTITY_CHUNK, References.ENTITY_CHUNK,
                tag("{DataVersion:3465,Position:[I;0,0],Entities:[{id:\"some:bear\",Passengers:[" + STAND + "]}," + CART + "]}"), 3465);
        CompoundTag bear = out.getList("Entities", 10).getCompound(0);
        assertEquals("some:bear", bear.getString("id"));
        assertEquals(5, mark(bear.getList("Passengers", 10).getCompound(0).getList("HandItems", 10).getCompound(0)));
        CompoundTag cart = out.getList("Entities", 10).getCompound(1);
        assertEquals("some:cart", cart.getString("id"));
        assertEquals(6, mark(cart.getList("Items", 10).getCompound(0)));
    }

    @Test
    void anOldChunkKeepsItsEntities() {
        CompoundTag out = apart(EntityUpgrade.Kind.CHUNK, References.CHUNK,
                tag("{DataVersion:2586,Level:{xPos:0,zPos:0,Status:\"full\",Sections:[],Entities:[{id:\"some:bear\"}," + STAND + "]}}"), 2586);
        assertEquals(2, out.getList("entities", 10).size());
        assertEquals(5, mark(out.getList("entities", 10).getCompound(1).getList("HandItems", 10).getCompound(0)));
    }

    @Test
    void theGamesOwnEntitiesAreLeftToTheGame() {
        assertNull(apart(EntityUpgrade.Kind.ENTITY_CHUNK, References.ENTITY_CHUNK, tag("{Entities:[" + STAND + "]}"), 3465));
    }

    private static int mark(CompoundTag stack) {
        return stack.getCompound("components").getCompound("minecraft:custom_data").getInt("mark");
    }
}
