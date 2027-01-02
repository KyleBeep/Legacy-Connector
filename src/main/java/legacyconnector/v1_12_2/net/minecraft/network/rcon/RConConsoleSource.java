package legacyconnector.v1_12_2.net.minecraft.network.rcon;

import legacyconnector.v1_12_2.net.minecraft.command.ICommandSender;
import legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d;
import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.commands.CommandSourceStack;
import org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122;

/** The remote console as a command sender: its answers go back over the connection, and it may run every command. */
public class RConConsoleSource implements ICommandSender, org.kylebeep.legacyconnector.core.commands.GamesSender {
    private final CommandSourceStack source;

    public RConConsoleSource(CommandSourceStack source) {
        this.source = source;
    }

    @Override
    public CommandSourceStack source() {
        return source;
    }

    @Override
    public String getName() {
        return "Rcon";
    }

    @Override
    public void sendMessage(ITextComponent component) {
        if (component != null) source.sendSystemMessage(component.mcc$modern());
    }

    @Override
    public boolean canUseCommand(int permLevel, String commandName) {
        return true;
    }

    @Override
    public BlockPos getPosition() {
        var p = source.getPosition();
        return new BlockPos(p.x, p.y, p.z);
    }

    @Override
    public Vec3d getPositionVector() {
        var p = source.getPosition();
        return new Vec3d(p.x, p.y, p.z);
    }

    @Override
    public World getEntityWorld() {
        return WorldBridge1122.wrap(source.getLevel());
    }

    @Override
    public MinecraftServer getServer() {
        return MinecraftServer.mcc$instance();
    }

    @Override
    public boolean sendCommandFeedback() {
        return true;
    }
}
