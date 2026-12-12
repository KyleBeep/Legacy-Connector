package legacyconnector.v1_12_2.net.minecraft.advancements;

import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** An advancement: a view over the modern one the server loaded. */
public class Advancement {
    private final net.minecraft.advancements.Advancement holder;

    public Advancement(net.minecraft.advancements.Advancement holder) {
        this.holder = holder;
    }

    public static Advancement mcc$of(net.minecraft.advancements.Advancement holder) {
        return holder == null ? null : new Advancement(holder);
    }

    public net.minecraft.advancements.Advancement mcc$modern() {
        return holder;
    }

    public ResourceLocation getId() {
        return new ResourceLocation(holder.getId().getNamespace(), holder.getId().getPath());
    }

    public Advancement getParent() {
        return mcc$of(holder.getParent());
    }

    /** The criteria by name (each names its modern trigger). */
    public java.util.Map<String, Criterion> getCriteria() {
        java.util.Map<String, Criterion> out = new java.util.LinkedHashMap<>();
        holder.getCriteria().forEach((name, c) -> out.put(name, Criterion.mcc$of(c)));
        return out;
    }

    public AdvancementRewards getRewards() {
        return new AdvancementRewards(holder.getRewards());
    }

    public int getRequirementCount() {
        return holder.getRequirements().length;
    }

    public legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent getDisplayText() {
        return new legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentString(holder.getChatComponent().getString());
    }

    /** How it shows in the advancements screen (null for a hidden-root or recipe advancement without display). */
    public DisplayInfo getDisplay() {
        return DisplayInfo.mcc$of(holder.getDisplay());
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Advancement a && a.holder.getId().equals(holder.getId());
    }

    @Override
    public int hashCode() {
        return holder.getId().hashCode();
    }

    @Override
    public String toString() {
        return "SimpleAdvancement{id=" + holder.getId() + '}';
    }
}
