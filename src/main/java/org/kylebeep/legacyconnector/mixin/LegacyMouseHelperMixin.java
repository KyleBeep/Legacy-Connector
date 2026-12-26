package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.MouseHandler;
import org.kylebeep.legacyconnector.core.client.MouseMotion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/**
 * The game's own share of the mouse movement old mods ask for ({@link MouseMotion}): each frame it turns the player by what no mod took. Running at the
 * {@code LocalPlayer.turn} call site lets {@link MouseHandler#turnPlayer} still drain {@code accumulatedDX/DY} so the camera does not snap when the mod
 * stops asking.
 */
@Mixin(MouseHandler.class)
public abstract class LegacyMouseHelperMixin {
    @ModifyArgs(method = "turnPlayer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void legacyconnector$suppressTurnWhenMouseHelperConsumed(Args args) {
        MouseHandler self = (MouseHandler) (Object) this;
        MouseMotion.GAME.turn(self.xpos(), self.ypos(), self.isMouseGrabbed());
        if (MouseMotion.GAME.tookX()) args.set(0, 0.0D);
        if (MouseMotion.GAME.tookY()) args.set(1, 0.0D);
    }

    @Inject(method = "handleAccumulatedMovement", at = @At("RETURN"), require = 0)
    private void legacyconnector$movementHandled(CallbackInfo ci) {
        MouseMotion.GAME.endTurn();
    }
}
