package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import net.minecraft.world.entity.ai.goal.TemptGoal;

public class EntityAITempt extends GoalTask {
    public EntityAITempt(EntityCreature entity, double speed, Item item, boolean scaredByPlayerMovement) {
        super(entity, 3, m -> new TemptGoal(m, speed, item == null ? net.minecraft.world.item.crafting.Ingredient.EMPTY : net.minecraft.world.item.crafting.Ingredient.of(ItemStack.mcc$toModern(new ItemStack(item))),
                scaredByPlayerMovement));
    }

    /** Whether the tempt goal is following a player holding the item right now. */
    public boolean isRunning() {
        return goal() instanceof TemptGoal t && t.isRunning();
    }
}
