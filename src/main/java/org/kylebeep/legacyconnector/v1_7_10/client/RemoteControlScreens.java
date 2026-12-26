package org.kylebeep.legacyconnector.v1_7_10.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutionException;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.kylebeep.legacyconnector.v1_12_2.gui.LegacyInventory1122;
import org.kylebeep.legacyconnector.v1_7_10.gui.LegacyInventoryContainer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The remote control's {@code survey screens} command: every block of the installed mods is placed by the player and right-clicked with an empty hand, every
 * other item is used, and each screen that opens is looked at and tried out: whether client and server agree on it, whether its window is painted, where its
 * slots are, whether a stack survives being put in, taken out, moved by shift-click and left inside while the screen is closed.
 *
 * <pre>survey screens [mods=a,b] [only=ns:id,...] [skip=ns:id,...] [max=n] [minutes=n]</pre>
 *
 * <p>{@code survey-screens.png} is the contact sheet, {@code screen-<n>.png} the full picture of each finding. Containers whose block opens nothing are listed,
 * not counted as findings: a multiblock's part or a machine that wants a tool does that by design. The steps are plain code in a thread of their own that hands
 * every piece of work to the client or the server thread and waits for ticks; neither of them ever waits for it.</p>
 */
final class RemoteControlScreens {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Survey");
    private static final int FLOOR = RemoteControlSurvey.FLOOR;
    private static final BlockPos AT = new BlockPos(0, FLOOR, 2);
    private static final int THUMB_W = 240, THUMB_H = 135, COLUMNS = 6;
    private static final int STACK = 16;
    /** Stacks of one item tried (the subtypes of 1.7.10 blocks share an item), and full pictures kept. */
    private static final int STACKS_PER_ITEM = 24, PICTURES = 40;
    /** Blocks (or items) of one class of a mod tried when none of them is a finding: colours, woods and tiers of one machine. */
    private static final int ALIKE = 3;
    /** What the slots are tried with, the kinds a machine burns or uses up at once last. */
    private static final List<Item> KINDS = List.of(Items.COBBLESTONE, Items.IRON_INGOT, Items.RAW_IRON, Items.IRON_ORE, Items.GOLD_INGOT, Items.DIAMOND, Items.OAK_LOG,
            Items.WHEAT_SEEDS, Items.WHEAT, Items.PAPER, Items.GLASS_BOTTLE, Items.SAND, Items.DIRT, Items.BEEF, Items.BOOK, Items.OAK_SAPLING, Items.BUCKET,
            Items.LAPIS_LAZULI, Items.QUARTZ, Items.REDSTONE, Items.GLOWSTONE_DUST, Items.COAL);

    private record Subject(String id, ItemStack stack, boolean block) {}

    private record Shot(int[] pixels, int width, int height) {}

    /** What the server knows of a menu: null for no menu but the player's own. */
    private record ServerMenu(String type, int id, int slots) {}

    private final Set<String> mods = new HashSet<>(), only = new HashSet<>(), skip = new HashSet<>();
    private int max = Integer.MAX_VALUE;
    private long minutes = 35;
    private final File out;

    private final List<String> errors = Collections.synchronizedList(new ArrayList<>());
    private final List<BufferedImage> thumbs = new ArrayList<>();
    private final List<String> findings = new ArrayList<>(), closed = new ArrayList<>();
    private final Map<String, Integer> tried = new HashMap<>();
    /** Blocks and items of one class surveyed without a finding. */
    private final Map<String, Integer> alike = new HashMap<>();
    private int opened, pictures, left;
    private volatile String now = "";

    private Minecraft mc;
    private MinecraftServer server;
    private Thread script;
    private volatile String answer;

    RemoteControlScreens(String[] args, File out) {
        this.out = out;
        for (int i = 1; i < args.length; i++) {
            String[] kv = args[i].split("=", 2);
            List<String> values = Arrays.asList((kv.length > 1 ? kv[1] : "").split(","));
            switch (kv[0]) {
                case "mods" -> mods.addAll(values);
                case "only" -> only.addAll(values);
                case "skip" -> skip.addAll(values);
                case "max" -> max = Integer.parseInt(kv[1]);
                case "minutes" -> minutes = Long.parseLong(kv[1]);
                default -> throw new IllegalArgumentException("survey: unknown option " + args[i]);
            }
        }
    }

    // ---- the script's thread and the game's

    private final ConcurrentLinkedQueue<Runnable> work = new ConcurrentLinkedQueue<>();
    private CompletableFuture<Void> pause;
    private int pauseTicks, pauseFrames;

    /** One client tick; the command's answer once every item is done, else null. */
    String tick(Minecraft mc) {
        if (script == null) {
            this.mc = mc;
            server = mc.getSingleplayerServer();
            if (server == null || mc.level == null || mc.player == null) return "error: survey needs a single player world";
            script = new Thread(this::run, "legacyconnector-screens");
            script.setDaemon(true);
            script.setContextClassLoader(Thread.currentThread().getContextClassLoader());
            script.start();
            return null;
        }
        if (mc.level == null || mc.player == null) {
            script.interrupt();
            return "error: the world was left during " + now;
        }
        synchronized (this) {
            if (pause != null && --pauseTicks <= 0 && RemoteControlSurvey.frames >= pauseFrames) {
                pause.complete(null);
                pause = null;
            }
        }
        for (Runnable r; (r = work.poll()) != null; ) r.run();
        return answer;
    }

    private <T> T client(Callable<T> code) throws Exception {
        CompletableFuture<T> done = new CompletableFuture<>();
        work.add(() -> {
            try {
                done.complete(code.call());
            } catch (Throwable t) {
                done.completeExceptionally(t);
            }
        });
        return get(done);
    }

    private <T> T server(Callable<T> code) throws Exception {
        CompletableFuture<T> done = new CompletableFuture<>();
        server.execute(() -> {
            try {
                done.complete(code.call());
            } catch (Throwable t) {
                done.completeExceptionally(t);
            }
        });
        return get(done);
    }

    private static <T> T get(CompletableFuture<T> done) throws Exception {
        try {
            return done.get();
        } catch (ExecutionException e) {
            if (e.getCause() instanceof Exception inner) throw inner;
            throw new IllegalStateException(e.getCause());
        }
    }

    private void pause(int ticks) throws Exception {
        pause(ticks, 0);
    }

    /** Waits for client ticks and for drawn pictures (a software renderer runs several ticks per frame). */
    private void pause(int ticks, int frames) throws Exception {
        CompletableFuture<Void> done = new CompletableFuture<>();
        synchronized (this) {
            pauseTicks = ticks;
            pauseFrames = RemoteControlSurvey.frames + frames;
            pause = done;
        }
        get(done);
    }

    // ---- the survey

    private void run() {
        AbstractAppender appender = null;
        boolean oldHideGui = mc.options.hideGui;
        try {
            RemoteControlSurvey.prepareStage(server);
            server(() -> {
                server.overworld().setDayTime(6000);
                ServerPlayer p = player();
                p.setGameMode(GameType.SURVIVAL); // a placed block leaves the hand, a stack that is put in leaves the inventory
                p.setInvulnerable(true);
                return null;
            });
            List<Subject> subjects = client(this::subjects);
            client(() -> {
                mc.options.hideGui = true;
                mc.options.bobView().set(false);
                return null;
            });
            appender = RemoteControlSurvey.listen(errors);
            long end = System.nanoTime() + minutes * 60_000_000_000L;
            int done = 0;
            for (Subject s : subjects) {
                if (System.nanoTime() > end) break;
                now = s.id;
                done++;
                String kind = kind(s);
                if (!kind.isEmpty() && alike.getOrDefault(kind, 0) >= ALIKE) {
                    left++;
                    continue;
                }
                int before = findings.size();
                try {
                    survey(s);
                    if (!kind.isEmpty() && findings.size() == before) alike.merge(kind, 1, Integer::sum);
                } catch (InterruptedException e) {
                    return;
                } catch (Throwable t) {
                    LOG.error("[survey] {} could not be surveyed", s.id, t);
                    findings.add(s.id + "(SURVEY-FAILED " + t.getClass().getSimpleName() + ")");
                }
            }
            close();
            RemoteControlSurvey.writeSheet(thumbs, COLUMNS, new File(out, "survey-screens.png"));
            if (!closed.isEmpty()) LOG.info("[survey] containers whose block opens nothing ({}): {}", closed.size(), String.join(" ", closed));
            String summary = "SURVEY screens: " + opened + " opened, " + (done - left) + " tried of " + subjects.size() + ", " + left + " left out like others of their class, " + closed.size() + " containers without a screen, "
                    + findings.size() + " findings" + (findings.isEmpty() ? "" : ": " + String.join(" ", findings));
            LOG.info("[survey] {}", summary);
            answer = (findings.isEmpty() ? "" : "error: ") + summary;
        } catch (Throwable t) {
            LOG.error("[survey] the survey of the screens ended at {}", now, t);
            answer = "error: the survey ended at " + now + ": " + t;
        } finally {
            if (appender != null) RemoteControlSurvey.unlisten(appender);
            mc.options.hideGui = oldHideGui;
        }
    }

    /** What the mods list in the creative tabs (subtypes included), and their items that are in none; blocks with a block entity first. */
    private List<Subject> subjects() {
        Map<Item, List<ItemStack>> stacks = new HashMap<>();
        try {
            CreativeModeTabs.tryRebuildTabContents(mc.player.connection.enabledFeatures(), true, mc.level.registryAccess());
        } catch (Throwable t) {
            LOG.warn("[survey] the creative tabs could not be built: {}", t.toString());
        }
        for (CreativeModeTab tab : BuiltInRegistries.CREATIVE_MODE_TAB) {
            for (ItemStack stack : tab.getDisplayItems()) {
                List<ItemStack> of = stacks.computeIfAbsent(stack.getItem(), i -> new ArrayList<>());
                boolean block = Block.byItem(stack.getItem()) != net.minecraft.world.level.block.Blocks.AIR;
                if (of.size() < (block ? STACKS_PER_ITEM : 2) && of.stream().noneMatch(o -> ItemStack.isSameItemSameComponents(o, stack))) of.add(stack.copyWithCount(1));
            }
        }
        List<Subject> first = new ArrayList<>(), items = new ArrayList<>(), plain = new ArrayList<>();
        for (ResourceLocation id : BuiltInRegistries.ITEM.keySet().stream().sorted().toList()) {
            if (RemoteControlSurvey.NOT_MODS.contains(id.getNamespace()) || !mods.isEmpty() && !mods.contains(id.getNamespace())) continue;
            if (!only.isEmpty() && !only.contains(id.toString()) || skip.contains(id.toString())) continue;
            Item item = BuiltInRegistries.ITEM.get(id);
            Block block = Block.byItem(item);
            boolean places = item instanceof BlockItem || block != net.minecraft.world.level.block.Blocks.AIR;
            int n = 0;
            for (ItemStack stack : stacks.getOrDefault(item, List.of(new ItemStack(item)))) {
                String name = id + (n++ == 0 ? "" : "#" + n);
                (places ? block.defaultBlockState().hasBlockEntity() ? first : plain : items).add(new Subject(name, stack, places));
            }
        }
        first.addAll(items);
        first.addAll(plain);
        if (first.size() > max) first.subList(max, first.size()).clear();
        return first;
    }

    /** The mod's class behind a block or item, "" for the layer's own classes, which host every block of the older versions. */
    private static String kind(Subject s) {
        Block block = Block.byItem(s.stack.getItem());
        Class<?> of = s.block && block != net.minecraft.world.level.block.Blocks.AIR ? block.getClass() : s.stack.getItem().getClass();
        String name = of.getName();
        return name.startsWith("org.kylebeep.") || name.startsWith("net.minecraft.") || name.startsWith("legacyconnector.") ? "" : name;
    }

    private void survey(Subject s) throws Exception {
        close();
        List<String> wrong = new ArrayList<>();
        StringBuilder notes = new StringBuilder();
        int broken = ScreenGuard.failures();
        server(() -> {
            ServerLevel level = server.overworld();
            RemoteControlSurvey.clear(level, server);
            ServerPlayer p = player();
            p.getInventory().clearContent();
            p.getInventory().setItem(0, s.stack.copy());
            for (int i = 0; i < KINDS.size(); i++) p.getInventory().setItem(9 + i, new ItemStack(KINDS.get(i), Math.min(STACK, KINDS.get(i).getDefaultMaxStackSize())));
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            p.setHealth(p.getMaxHealth());
            if (p.level() != level || p.distanceToSqr(0.5, FLOOR, 0.5) > 0.01 || p.getYRot() != 0.0F || p.getXRot() != (s.block ? 29.0F : -20.0F))
                p.teleportTo(level, 0.5, FLOOR, 0.5, 0.0F, s.block ? 29.0F : -20.0F);
            return null;
        });
        client(() -> {
            mc.player.getInventory().selected = 0;
            return null;
        });
        pause(4);
        errors.clear();
        if (s.block && !place(s)) {
            LOG.info("[survey] {} NOT-PLACED{}", s.id, errors.isEmpty() ? "" : " error: " + errors.get(0));
            if (!errors.isEmpty()) findings.add(s.id + "(ERRORS)");
            return;
        }
        int size = s.block ? server(this::containerSize) : -1;
        if (!open(s, size)) {
            ServerMenu menu = server(this::menu);
            if (ScreenGuard.failures() > broken) wrong.add("THREW");
            else if (menu != null) wrong.add("NO-SCREEN");
            if (menu != null) notes.append(" menu=").append(menu.type);
            if (size > 0) {
                notes.append(" container of ").append(size).append(" slots");
                if (wrong.isEmpty()) closed.add(s.id);
            }
            if (!errors.isEmpty() && wrong.isEmpty()) wrong.add("ERRORS");
            if (!wrong.isEmpty() || size > 0) record(s, wrong, "no screen" + notes, null);
            return;
        }
        opened++;
        look(s, wrong, notes, broken);
    }

    /** The screen that is open now: every check, and the lines about it. */
    private void look(Subject s, List<String> wrong, StringBuilder notes, int broken) throws Exception {
        pause(4, 3);
        Shot shot = client(this::picture);
        Screen screen = client(() -> mc.screen);
        if (screen == null) {
            wrong.add(ScreenGuard.failures() > broken ? "THREW" : "CLOSED-ITSELF");
            record(s, wrong, "", shot);
            return;
        }
        ServerMenu onServer = server(this::menu);
        notes.append(name(screen));
        RemoteControlScreenChecks.Area area = new RemoteControlScreenChecks.Area(0, 0, shot.width, shot.height);
        if (screen instanceof AbstractContainerScreen<?> acs) {
            AbstractContainerMenu menu = acs.getMenu();
            double scale = mc.getWindow().getGuiScale();
            area = new RemoteControlScreenChecks.Area((int) ((acs.getGuiLeft() + 4) * scale), (int) ((acs.getGuiTop() + 4) * scale),
                    (int) ((acs.getGuiLeft() + acs.getXSize() - 4) * scale), (int) ((acs.getGuiTop() + acs.getYSize() - 4) * scale));
            notes.append(' ').append(acs.getXSize()).append('x').append(acs.getYSize()).append(" slots=").append(menu.slots.size());
            if (onServer != null) {
                if (onServer.slots != menu.slots.size()) wrong.add("MISMATCH(" + menu.slots.size() + "/" + onServer.slots + ")");
                else if (onServer.id != menu.containerId) wrong.add("OTHER-MENU");
            }
            List<RemoteControlScreenChecks.SlotAt> slots = client(() -> menu.slots.stream().map(x -> new RemoteControlScreenChecks.SlotAt(x.x, x.y, x.isActive())).toList());
            String place = RemoteControlScreenChecks.slots(slots, acs.getGuiLeft(), acs.getGuiTop(), acs.getXSize(), acs.getYSize(), acs.width, acs.height);
            if (!place.isEmpty()) wrong.add(place);
            List<RemoteControlScreenChecks.Area> empty = client(() -> menu.slots.stream().filter(x -> x.isActive() && !x.hasItem()).map(x -> new RemoteControlScreenChecks.Area(
                    (int) ((acs.getGuiLeft() + x.x) * scale), (int) ((acs.getGuiTop() + x.y) * scale),
                    (int) ((acs.getGuiLeft() + x.x + 16) * scale), (int) ((acs.getGuiTop() + x.y + 16) * scale)))
                    .filter(a -> a.size() == a.within(shot.width, shot.height).size()).toList());
            int frameless = RemoteControlScreenChecks.frameless(shot.pixels, shot.width, empty);
            boolean unframed = empty.size() >= 4 && frameless * 4 > empty.size() * 3;
            String kind = name(screen) + " " + menu.getClass().getName();
            if (onServer != null && wrong.isEmpty() && tried.merge(kind, 1, Integer::sum) <= 2) new Stacks(s, acs, wrong, notes).run();
            if (unframed) wrong.add("SLOTS-WITHOUT-FRAME");
        }
        int left = ScreenGuard.failures();
        // Escape, as the player presses it; a screen that keeps it for itself is closed the other way
        client(() -> {
            if (mc.screen != null) mc.screen.keyPressed(256, 1, 0);
            return null;
        });
        pause(5);
        if (client(() -> mc.screen != null)) {
            notes.append(" keeps Escape");
            close();
        }
        if (client(() -> mc.screen != null)) wrong.add("NOT-CLOSED");
        ServerMenu after = server(this::menu);
        if (after != null) wrong.add("OPEN-ON-SERVER");
        if (left > broken) wrong.add("THREW");

        // the same view without the screen, and behind an empty one: what of the picture is the screen's own
        pause(1, 2);
        Shot world = client(this::picture);
        client(() -> {
            mc.setScreen(new Empty());
            return null;
        });
        pause(1, 2);
        Shot dark = client(this::picture);
        client(() -> {
            mc.setScreen(null);
            return null;
        });
        if (world.pixels.length == shot.pixels.length && dark.pixels.length == shot.pixels.length) {
            double painted = RemoteControlScreenChecks.painted(shot.pixels, world.pixels, dark.pixels, shot.width, area);
            notes.append(" painted=").append(Math.round(painted * 100)).append('%');
            if (painted < (screen instanceof AbstractContainerScreen<?> ? 0.35 : 0.01)) wrong.add("NO-BACKGROUND");
            int magenta = RemoteControlScreenChecks.magenta(shot.pixels, shot.width) - RemoteControlScreenChecks.magenta(world.pixels, world.width);
            double scale = mc.getWindow().getGuiScale();
            if (magenta >= 48 * scale * scale) wrong.add("NO-TEXTURE");
            else if (magenta > 0) notes.append(" magenta=").append(magenta);
        }
        if (!errors.isEmpty()) wrong.add("ERRORS");
        record(s, wrong, notes.toString(), shot);
    }

    private void record(Subject s, List<String> wrong, String notes, Shot shot) {
        String status = wrong.isEmpty() ? "OK" : String.join("+", new LinkedHashSet<>(wrong));
        String picture = "";
        if (shot != null) {
            BufferedImage thumb = new BufferedImage(THUMB_W, THUMB_H, BufferedImage.TYPE_INT_RGB);
            thumb.setRGB(0, 0, THUMB_W, THUMB_H, RemoteControlScreenChecks.scaled(shot.pixels, shot.width, shot.height, THUMB_W, THUMB_H), 0, THUMB_W);
            thumbs.add(RemoteControlSurvey.label(thumb, s.id, status));
            if (thumbs.size() % 24 == 0) RemoteControlSurvey.writeSheet(thumbs, COLUMNS, new File(out, "survey-screens.png")); // a run that ends the game leaves this much
            if (!wrong.isEmpty() && pictures < PICTURES) {
                picture = " picture=screen-" + ++pictures + ".png";
                BufferedImage full = new BufferedImage(shot.width, shot.height, BufferedImage.TYPE_INT_RGB);
                full.setRGB(0, 0, shot.width, shot.height, RemoteControlScreenChecks.scaled(shot.pixels, shot.width, shot.height, shot.width, shot.height), 0, shot.width);
                try {
                    ImageIO.write(full, "png", new File(out, "screen-" + pictures + ".png"));
                } catch (Exception e) {
                    LOG.error("[survey] the picture could not be written", e);
                }
            }
        }
        LOG.info("[survey] {} {} {}{}{}", s.id, status, notes, picture, errors.isEmpty() ? "" : " error: " + errors.get(0));
        if (!wrong.isEmpty()) findings.add(s.id + "(" + status + ")");
    }

    // ---- placing, opening, closing

    private boolean place(Subject s) throws Exception {
        BlockState before = server(() -> server.overworld().getBlockState(AT));
        client(() -> {
            var hit = new BlockHitResult(new Vec3(AT.getX() + 0.5, FLOOR, AT.getZ() + 0.5), Direction.UP, AT.below(), false);
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
            return null;
        });
        pause(4);
        close(); // a block that asks something as it is placed
        return server(() -> {
            ServerLevel level = server.overworld();
            player().getInventory().setItem(0, ItemStack.EMPTY);
            if (level.getBlockState(AT) != before) return true;
            Block block = Block.byItem(s.stack.getItem());
            if (block == net.minecraft.world.level.block.Blocks.AIR) return false;
            level.setBlock(AT, block.defaultBlockState(), Block.UPDATE_ALL);
            return level.getBlockState(AT) != before;
        });
    }

    /** Right-clicks the block (or uses the item) and waits for a screen; a block that holds something is also tried from above. */
    private boolean open(Subject s, int size) throws Exception {
        for (int attempt = 0; attempt < (size > 0 ? 2 : 1); attempt++) {
            Direction face = attempt == 0 ? Direction.NORTH : Direction.UP;
            pause(2, 1);
            client(() -> {
                if (s.block) click(face);
                else {
                    mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
                    mc.gameMode.releaseUsingItem(mc.player);
                }
                return null;
            });
            for (int i = 0, wait = size > 0 ? 12 : s.block ? 6 : 4; i < wait; i++) {
                pause(1);
                if (client(() -> mc.screen != null)) return true;
                if (i == wait - 1 && wait < 40 && server(this::menu) != null) wait = 40; // the server's half is there: the client gets its time
            }
            if (server(this::menu) != null) return false;
        }
        return false;
    }

    private void click(Direction face) {
        BlockHitResult hit = face == Direction.NORTH && mc.hitResult instanceof BlockHitResult seen && seen.getType() == HitResult.Type.BLOCK && seen.getBlockPos().equals(AT)
                ? seen : new BlockHitResult(Vec3.atCenterOf(AT).relative(face, 0.5), face, AT, false);
        for (InteractionHand hand : InteractionHand.values()) {
            var result = mc.gameMode.useItemOn(mc.player, hand, hit);
            if (result.consumesAction() || result == net.minecraft.world.InteractionResult.FAIL) return;
        }
    }

    /** Closes whatever screen is open, and the menu on both sides. */
    private void close() throws Exception {
        boolean open = client(() -> {
            if (mc.screen == null && mc.player.containerMenu == mc.player.inventoryMenu) return false;
            if (mc.screen instanceof AbstractContainerScreen<?> || mc.player.containerMenu != mc.player.inventoryMenu) mc.player.closeContainer();
            if (mc.screen != null) mc.setScreen(null);
            return true;
        });
        if (open) pause(3);
        server(() -> {
            if (menu() != null) player().closeContainer();
            return null;
        });
    }

    // ---- what is there

    private ServerPlayer player() {
        return server.getPlayerList().getPlayers().get(0);
    }

    private ServerMenu menu() {
        ServerPlayer p = player();
        return p.containerMenu == p.inventoryMenu ? null : new ServerMenu(hosted(p.containerMenu), p.containerMenu.containerId, p.containerMenu.slots.size());
    }

    /** The slots of the block's container, 0 for none: an inventory of its own or an item handler on any side. */
    private int containerSize() {
        ServerLevel level = server.overworld();
        if (level.getBlockEntity(AT) instanceof Container c && c.getContainerSize() > 0) return c.getContainerSize();
        for (int side = -1; side < 6; side++) {
            var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, AT, side < 0 ? null : Direction.from3DDataValue(side));
            if (handler != null && handler.getSlots() > 0) return handler.getSlots();
        }
        return 0;
    }

    private static String hosted(AbstractContainerMenu menu) {
        if (menu instanceof org.kylebeep.legacyconnector.v1_7_10.gui.LegacyMenu m && m.legacy() != null) return m.legacy().getClass().getName();
        if (menu instanceof org.kylebeep.legacyconnector.v1_12_2.gui.LegacyMenu1122 m && m.legacy() != null) return m.legacy().getClass().getName();
        return menu.getClass().getName();
    }

    private static String name(Screen screen) {
        Object hosted = screen instanceof ScreenGuard.Host h ? h.mcc$hosted() : screen instanceof LegacyContainerScreen l ? l.legacy() : null;
        return (hosted == null ? screen : hosted).getClass().getName();
    }

    /** Whether a slot shows the player's own inventory. */
    private static boolean ofPlayer(Slot slot) {
        return slot.container instanceof Inventory
                || slot.container instanceof LegacyInventoryContainer v && v.legacy() instanceof legacyconnector.v1_7_10.net.minecraft.entity.player.InventoryPlayer
                || slot.container instanceof LegacyInventory1122 w && w.legacy() instanceof legacyconnector.v1_12_2.net.minecraft.entity.player.InventoryPlayer;
    }

    private Shot picture() {
        try (NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            int w = image.getWidth(), h = image.getHeight();
            int[] all = new int[w * h];
            for (int y = 0; y < h; y++)
                for (int x = 0; x < w; x++) all[y * w + x] = image.getPixelRGBA(x, y);
            return new Shot(all, w, h);
        }
    }

    /** Nothing but the darkened world. */
    private static final class Empty extends Screen {
        Empty() {
            super(Component.empty());
        }

        @Override
        public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            renderTransparentBackground(graphics);
        }
    }

    // ---- a stack goes in and comes out

    private final class Stacks {
        private final Subject subject;
        private final AbstractContainerScreen<?> screen;
        private final AbstractContainerMenu menu;
        private final List<String> wrong;
        private final StringBuilder notes;

        Stacks(Subject subject, AbstractContainerScreen<?> screen, List<String> wrong, StringBuilder notes) {
            this.subject = subject;
            this.screen = screen;
            this.menu = screen.getMenu();
            this.wrong = wrong;
            this.notes = notes;
        }

        /** Slots tried one after the other until one keeps a stack; a machine may use up or refuse what another holds. */
        void run() throws Exception {
            List<String> bad = new ArrayList<>();
            Set<Integer> used = new HashSet<>();
            boolean good = false;
            int[] pair = null;
            for (int attempt = 0; attempt < 3 && !good; attempt++) {
                pair = client(() -> pair(used));
                if (pair == null) break;
                used.add(pair[0]);
                List<String> now = new ArrayList<>();
                good = attempt(pair, now);
                bad.addAll(now);
                if (client(() -> mc.screen != screen)) {
                    if (bad.isEmpty()) bad.add("CLOSED-ITSELF");
                    break;
                }
            }
            if (used.isEmpty()) notes.append(" no slot takes a stack");
            if (good) for (String b : bad) notes.append(" (").append(b).append(')'); // another slot of the same screen keeps its stack: used up, or a filter
            else wrong.addAll(bad);
            if (good) reopen(pair);
        }

        /** {the first empty slot not of the player that takes one of the stacks, the player's slot with that stack}, or null. */
        private int[] pair(Set<Integer> used) {
            for (Slot target : menu.slots) {
                int x = screen.getGuiLeft() + target.x + 8, y = screen.getGuiTop() + target.y + 8;
                if (used.contains(target.index) || ofPlayer(target) || !target.isActive() || target.hasItem() || x < 0 || y < 0 || x >= screen.width || y >= screen.height)
                    continue;
                for (Item kind : KINDS) {
                    for (Slot source : menu.slots) {
                        if (ofPlayer(source) && source.isActive() && source.getItem().is(kind) && target.mayPlace(source.getItem())) return new int[] {target.index, source.index};
                    }
                }
            }
            return null;
        }

        private boolean attempt(int[] pair, List<String> bad) throws Exception {
            Slot target = menu.slots.get(pair[0]), source = menu.slots.get(pair[1]);
            Item kind = client(() -> source.getItem().getItem());
            int all = server(() -> total(kind));
            boolean hit = hover(target);
            if (!hit) bad.add("SLOT-NOT-HIT");
            away();
            Shot empty = client(RemoteControlScreens.this::picture);
            press(source);
            int carried = server(() -> player().containerMenu.getCarried().getCount());
            if (carried == 0) {
                bad.add("NOT-PICKED-UP");
                return false;
            }
            press(target);
            int inside = server(() -> count(target.index, kind)), rest = server(() -> player().containerMenu.getCarried().getCount());
            if (inside > 0 && rest == carried) { // a filter keeps a picture of the stack
                notes.append(" slot ").append(target.index).append(" is a filter");
                press(source);
                return false;
            }
            if (rest > 0) press(source);
            int put = server(() -> total(kind));
            if (inside > 0 && put < all) {
                pause(10);
                int later = server(() -> total(kind));
                if (RemoteControlScreenChecks.usedUp(all, put, later, inside)) {
                    notes.append(" slot ").append(target.index).append(" uses up ").append(BuiltInRegistries.ITEM.getKey(kind));
                    press(target);
                    press(source);
                    return false;
                }
                // full after the first bite: a second stack then stays whole, where a click that loses items loses them again
                press(target);
                press(source);
                int left = server(() -> total(kind));
                press(source);
                press(target);
                if (server(() -> !player().containerMenu.getCarried().isEmpty())) press(source);
                if (server(() -> count(target.index, kind) > 0 && total(kind) == left)) {
                    notes.append(" slot ").append(target.index).append(" used ").append(put - all).append(' ').append(BuiltInRegistries.ITEM.getKey(kind));
                    press(target);
                    press(source);
                    return false;
                }
            }
            bad(bad, RemoteControlScreenChecks.kept("PUT", all, put), pair, kind, all, put);
            if (inside > 0) {
                away();
                Shot full = client(RemoteControlScreens.this::picture);
                double scale = mc.getWindow().getGuiScale();
                var area = new RemoteControlScreenChecks.Area((int) ((screen.getGuiLeft() + target.x) * scale), (int) ((screen.getGuiTop() + target.y) * scale),
                        (int) ((screen.getGuiLeft() + target.x + 16) * scale), (int) ((screen.getGuiTop() + target.y + 16) * scale));
                if (full.pixels.length == empty.pixels.length && RemoteControlScreenChecks.changed(empty.pixels, full.pixels, full.width, area) < 12 * scale * scale)
                    bad.add("STACK-NOT-DRAWN");
                String differs = differs();
                if (differs != null) bad.add("OUT-OF-STEP");
                if (differs != null) notes.append(" slot ").append(differs);
            } else {
                notes.append(" slot ").append(target.index).append(" did not keep ").append(BuiltInRegistries.ITEM.getKey(kind));
            }
            press(target);
            press(source);
            int back = server(() -> total(kind));
            if (put == all) bad(bad, RemoteControlScreenChecks.kept("TAKE", all, back), pair, kind, all, back);

            // shift-click: into the machine, then out of every slot it went to
            shift(source);
            int in = server(() -> total(kind));
            List<Slot> went = client(() -> menu.slots.stream().filter(x -> !ofPlayer(x) && x.getItem().is(kind)).toList());
            for (Slot slot : went) shift(slot);
            int outAgain = server(() -> total(kind));
            if (in > back && back == all) { // more than there was: the machine's slots show a picture of the stack, unless the player can take it
                for (Slot slot : went) {
                    if (!client(() -> slot.getItem().is(kind))) continue;
                    press(slot);
                    if (server(() -> !player().containerMenu.getCarried().isEmpty())) press(source);
                }
                if (server(() -> held(kind)) == back) {
                    notes.append(" shift-click fills ").append(went.size()).append(" filter slots");
                    return inside > 0 && bad.isEmpty();
                }
            }
            if (back == all) bad(bad, RemoteControlScreenChecks.kept("SHIFT-IN", back, in), pair, kind, back, in);
            if (in == all) bad(bad, RemoteControlScreenChecks.kept("SHIFT-OUT", in, outAgain), pair, kind, in, outAgain);
            if (went.isEmpty()) notes.append(" shift-click keeps it with the player");
            else if (client(() -> went.stream().anyMatch(x -> x.getItem().is(kind)))) notes.append(" shift-click does not bring all back");
            return inside > 0 && bad.isEmpty();
        }

        private void bad(List<String> bad, String what, int[] pair, Item kind, int before, int after) {
            if (what.isEmpty()) return;
            bad.add(what);
            notes.append(" slot ").append(pair[0]).append(' ').append(BuiltInRegistries.ITEM.getKey(kind)).append(' ').append(before).append("->").append(after);
        }

        /** Leaves a stack in the slot, closes the screen and opens it again. */
        private void reopen(int[] pair) throws Exception {
            Slot target = menu.slots.get(pair[0]);
            Item kind = client(() -> KINDS.stream().filter(k -> menu.slots.stream().anyMatch(x -> ofPlayer(x) && x.getItem().is(k)) && target.mayPlace(new ItemStack(k)))
                    .findFirst().orElse(null));
            if (kind == null) return;
            Slot source = client(() -> menu.slots.stream().filter(x -> ofPlayer(x) && x.getItem().is(kind)).findFirst().orElseThrow());
            int all = server(() -> total(kind));
            press(source);
            press(target);
            if (server(() -> !player().containerMenu.getCarried().isEmpty())) press(source);
            int inside = server(() -> count(target.index, kind));
            close();
            if (!RemoteControlScreens.this.open(subject, 1)) {
                wrong.add("NOT-OPENED-AGAIN");
                return;
            }
            pause(6);
            int again = server(() -> total(kind));
            if (again != all) {
                wrong.add(RemoteControlScreenChecks.kept("REOPEN", all, again));
                notes.append(" reopened: ").append(BuiltInRegistries.ITEM.getKey(kind)).append(' ').append(all).append("->").append(again).append(" (").append(inside).append(" inside)");
            }
            if (client(() -> mc.screen instanceof AbstractContainerScreen<?>)) {
                String differs = differs();
                if (differs != null) {
                    wrong.add("REOPEN-OUT-OF-STEP");
                    notes.append(" reopened slot ").append(differs);
                }
            }
        }

        private double x(Slot slot) {
            return screen.getGuiLeft() + slot.x + 8;
        }

        private double y(Slot slot) {
            return screen.getGuiTop() + slot.y + 8;
        }

        /** Whether the screen finds the slot under the mouse where it draws it. */
        private boolean hover(Slot slot) throws Exception {
            client(() -> {
                RemoteControl.moveMouse(mc, x(slot), y(slot));
                return null;
            });
            pause(1, 2);
            return client(() -> screen.getSlotUnderMouse() == slot);
        }

        private void away() throws Exception {
            client(() -> {
                RemoteControl.moveMouse(mc, 1, 1);
                return null;
            });
            pause(1, 2);
        }

        /** A left click on the slot, far enough from the last one not to be a double click. */
        private void press(Slot slot) throws Exception {
            client(() -> {
                RemoteControl.moveMouse(mc, x(slot), y(slot));
                if (mc.screen == screen) RemoteControl.click(screen, x(slot), y(slot), 0);
                return null;
            });
            pause(8, 1);
        }

        /** What the screen does for a click with shift held (the key itself is read from the keyboard, which nobody touches here). */
        private void shift(Slot slot) throws Exception {
            client(() -> {
                var click = AbstractContainerScreen.class.getDeclaredMethod("slotClicked", Slot.class, int.class, int.class, ClickType.class);
                click.setAccessible(true);
                if (mc.screen == screen) click.invoke(screen, slot, slot.index, 0, ClickType.QUICK_MOVE);
                return null;
            });
            pause(8);
        }

        private int count(int index, Item kind) {
            var slots = player().containerMenu.slots;
            return index < slots.size() && slots.get(index).getItem().is(kind) ? slots.get(index).getItem().getCount() : 0;
        }

        /** Every item of the kind on the server: with the player, on the cursor, in the menu's other slots, on the ground. */
        private int total(Item kind) {
            int n = held(kind);
            for (Slot slot : player().containerMenu.slots) if (!ofPlayer(slot) && slot.getItem().is(kind)) n += slot.getItem().getCount();
            return n;
        }

        /** Those of them the player has: carried, in the inventory, on the ground. */
        private int held(Item kind) {
            ServerPlayer p = player();
            int n = p.containerMenu.getCarried().is(kind) ? p.containerMenu.getCarried().getCount() : 0;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(kind)) n += p.getInventory().getItem(i).getCount();
            for (var e : server.overworld().getAllEntities()) if (e instanceof ItemEntity item && item.getItem().is(kind)) n += item.getItem().getCount();
            return n;
        }

        /** The first slot whose stack is another one on the client than on the server, or null. */
        private String differs() throws Exception {
            List<ItemStack> there = server(() -> player().containerMenu.slots.stream().map(x -> x.getItem().copy()).toList());
            return client(() -> {
                if (!(mc.screen instanceof AbstractContainerScreen<?> open)) return null;
                var here = open.getMenu().slots;
                for (int i = 0; i < Math.min(here.size(), there.size()); i++) {
                    ItemStack a = here.get(i).getItem(), b = there.get(i);
                    if (a.isEmpty() && b.isEmpty() || a.getItem() == b.getItem() && a.getCount() == b.getCount()) continue;
                    return i + " shows " + a + ", the server has " + b;
                }
                return null;
            });
        }
    }
}
