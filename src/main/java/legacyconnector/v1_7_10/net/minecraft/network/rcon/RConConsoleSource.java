package legacyconnector.v1_7_10.net.minecraft.network.rcon;

import legacyconnector.v1_7_10.net.minecraft.command.ICommandSender;
import legacyconnector.v1_7_10.net.minecraft.util.ChatComponentText;
import legacyconnector.v1_7_10.net.minecraft.util.ChunkCoordinates;
import legacyconnector.v1_7_10.net.minecraft.util.IChatComponent;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.commands.CommandSourceStack;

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
    public String getCommandSenderName() {
        return "Rcon";
    }

    @Override
    public IChatComponent getFormattedCommandSenderName() {
        return new ChatComponentText(getCommandSenderName());
    }

    @Override
    public void addChatMessage(IChatComponent message) {
        if (message != null) source.sendSystemMessage(message.mcc$toModern());
    }

    @Override
    public boolean canCommandSenderUseCommand(int permissionLevel, String command) {
        return true;
    }

    @Override
    public ChunkCoordinates getPlayerCoordinates() {
        return new ChunkCoordinates(0, 0, 0);
    }

    @Override
    public World getEntityWorld() {
        return World.mcc$wrap(source.getLevel());
    }
}
