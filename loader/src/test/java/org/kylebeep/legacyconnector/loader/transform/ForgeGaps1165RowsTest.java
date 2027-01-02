package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Members Forge 1.16.5 mods were found to use (link survey of 2027-01-02) have their rows in the composed tables. */
class ForgeGaps1165RowsTest {
    private static void calls(String... keys) {
        for (String source : new String[] {"1.16.5", "1.15.2"}) {
            Mc1201Tables t = Mc1201Tables.loadChain(ForwardStage.chainFrom(source));
            for (String key : keys) assertTrue(t.calls.containsKey(key), source + " " + key);
        }
    }

    @Test
    void basicEventHooksTicks() {
        String e = "net/neoforged/neoforge/event/EventHooks.";
        calls(e + "onPlayerPreTick(Lnet/minecraft/world/entity/player/Player;)V", e + "onPreWorldTick(Lnet/minecraft/world/level/Level;)V",
                e + "onPostWorldTick(Lnet/minecraft/world/level/Level;)V", e + "onPreServerTick()V", e + "onPostServerTick()V");
    }

    @Test
    void modelConstructorsAndTheVertexBuilder() {
        calls("net/minecraft/client/model/PigModel.<init>(F)V", "net/minecraft/client/model/TridentModel.<init>()V",
                "com/mojang/blaze3d/vertex/VertexConsumer.getVertexBuilder()Lcom/mojang/blaze3d/vertex/VertexConsumer;");
    }

    @Test
    void entityCollisionsOfABlockView() {
        String query = ".getEntityCollisions(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/stream/Stream;";
        calls("net/minecraft/world/level/CollisionGetter" + query, "net/minecraft/world/level/LevelReader" + query,
                "net/minecraft/world/level/PathNavigationRegion" + query);
    }

    @Test
    void riptideSpinOfALivingEntity() {
        calls("net/minecraft/world/entity/LivingEntity.startAutoSpinAttack(I)V");
    }

    @Test
    void theListenerOfTheBackupQuestion() {
        String field = "net/minecraft/client/gui/screens/BackupConfirmScreen.listener:Lnet/minecraft/client/gui/screens/BackupConfirmScreen$Listener;";
        for (String source : new String[] {"1.16.5", "1.15.2"}) {
            assertEquals("onProceed", Mc1201Tables.loadChain(ForwardStage.chainFrom(source)).members.get(field), source);
        }
    }
}
