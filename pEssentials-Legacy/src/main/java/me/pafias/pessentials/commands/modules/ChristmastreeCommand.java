package me.pafias.pessentials.commands.modules;

import me.pafias.pessentials.commands.ICommand;
import me.pafias.putils.LCC;
import me.pafias.putils.args.ArgumentException;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.BlockVector;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class ChristmastreeCommand extends ICommand {

    private static final int DEFAULT_WIDTH = 6, DEFAULT_HEIGHT = 14, DEFAULT_BASE = 2;
    private static final int MAX_WIDTH = 40, MAX_HEIGHT = 80, MAX_BASE = 20;
    private static final int BLOCKS_PER_TICK = 2000;
    private static final int HISTORY_SIZE = 5;

    // Most recent tree first
    private final Map<UUID, Deque<Tree>> history = new HashMap<>();

    public ChristmastreeCommand() {
        super("christmastree", "essentials.christmastree", "Spawn a beautiful christmas tree", "/christmastree [width] [height] [base] | undo", "xmastree");
    }

    @Override
    public void commandHandler(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(LCC.t("&cOnly players!"));
            return;
        }
        final Player player = (Player) sender;
        if (args.length > 0 && args[0].equalsIgnoreCase("undo")) {
            undo(player);
            return;
        }

        final int width = args.length > 0 ? parse(args[0], "Width", 1, MAX_WIDTH) : DEFAULT_WIDTH;
        final int height = args.length > 1 ? parse(args[1], "Height", 2, MAX_HEIGHT) : DEFAULT_HEIGHT;
        final int base = args.length > 2 ? parse(args[2], "Base", 0, MAX_BASE) : DEFAULT_BASE;

        final Location center = player.getLocation().getBlock().getLocation();
        final World world = center.getWorld();
        final int minHeight = minHeight(world);
        final Iterator<Map.Entry<BlockVector, Piece>> blocks = design(width, height, base).entrySet().iterator();

        final Tree tree = new Tree();
        final Deque<Tree> trees = history.computeIfAbsent(player.getUniqueId(), uuid -> new ArrayDeque<>());
        trees.push(tree);
        while (trees.size() > HISTORY_SIZE)
            trees.removeLast();

        tree.task = new BukkitRunnable() {
            @Override
            public void run() {
                for (int i = 0; i < BLOCKS_PER_TICK && blocks.hasNext(); i++) {
                    final Map.Entry<BlockVector, Piece> entry = blocks.next();
                    final int y = center.getBlockY() + entry.getKey().getBlockY();
                    if (y < minHeight || y >= world.getMaxHeight()) continue;
                    final Block block = world.getBlockAt(center.getBlockX() + entry.getKey().getBlockX(), y, center.getBlockZ() + entry.getKey().getBlockZ());
                    // Every position is written once, so this snapshot is always the original block
                    tree.replaced.add(block.getState());
                    tree.placed.add(entry.getValue().material);
                    entry.getValue().place(block);
                }
                if (blocks.hasNext()) return;
                cancel();
                tree.task = null;
                player.sendMessage(LCC.tf("&aChristmas tree built! &7(%d blocks, &f/%s undo &7to remove it)", tree.placed.size(), label));
            }
        }.runTaskTimer(plugin, 0, 1);
    }

    private void undo(Player player) {
        final Deque<Tree> trees = history.get(player.getUniqueId());
        final Tree tree = trees == null ? null : trees.poll();
        if (tree == null) {
            player.sendMessage(LCC.t("&cYou have no christmas trees to undo."));
            return;
        }
        if (tree.task != null)
            tree.task.cancel();

        new BukkitRunnable() {
            // Newest blocks first
            int index = tree.replaced.size() - 1;

            @Override
            public void run() {
                for (int i = 0; i < BLOCKS_PER_TICK && index >= 0; i++, index--) {
                    final BlockState state = tree.replaced.get(index);
                    // Leave blocks alone that were changed after the tree was built
                    if (state.getBlock().getType() == tree.placed.get(index))
                        state.update(true, false);
                }
                if (index >= 0) return;
                cancel();
                player.sendMessage(LCC.t("&aChristmas tree removed."));
            }
        }.runTaskTimer(plugin, 0, 1);
    }

    /**
     * Every block of the tree, relative to its base, each position appearing exactly once.
     */
    private Map<BlockVector, Piece> design(int width, int height, int base) {
        final Map<BlockVector, Piece> blocks = new LinkedHashMap<>();
        final ThreadLocalRandom random = ThreadLocalRandom.current();
        final boolean flattened = plugin.parseVersion() >= 13;
        // Before 1.13 the wood and leaf types were data values: 1 is spruce, and 4 on leaves stops them decaying
        final Piece log = flattened ? new Piece("SPRUCE_LOG") : new Piece("LOG", 1);
        final Piece leaves = flattened ? new Piece("SPRUCE_LEAVES") : new Piece("LEAVES", 1 | 4);
        final Piece snow = new Piece("SNOW");
        final List<Piece> ornaments = new ArrayList<>();
        // Sea lanterns are 1.8+, shroomlights 1.16+
        for (String name : new String[]{"REDSTONE_BLOCK", "GOLD_BLOCK", "LAPIS_BLOCK", "EMERALD_BLOCK", "DIAMOND_BLOCK", "GLOWSTONE", "SEA_LANTERN", "SHROOMLIGHT"})
            if (Material.getMaterial(name) != null)
                ornaments.add(new Piece(name));
        final int top = base + height;

        // Trunk, running up through the leaves to the star
        final double trunkRadius = Math.max(0.5, width / 5.0);
        for (int y = 0; y < top; y++)
            disc(blocks, y, trunkRadius, log);

        // Leaves, a cone made of tiers that flare out like branches
        final int tierHeight = Math.max(2, height / 4);
        for (int i = 0; i < height; i++) {
            final double cone = width * (1 - (double) i / height);
            final double radius = cone * (1 - 0.35 * (i % tierHeight) / tierHeight);
            disc(blocks, base + i, radius, leaves);
        }

        // Ornaments hang on the outside of the leaves
        for (Map.Entry<BlockVector, Piece> entry : blocks.entrySet()) {
            final BlockVector pos = entry.getKey();
            if (entry.getValue() != leaves || random.nextInt(100) >= 15) continue;
            if (!blocks.containsKey(offset(pos, 1, 0, 0)) || !blocks.containsKey(offset(pos, -1, 0, 0))
                    || !blocks.containsKey(offset(pos, 0, 0, 1)) || !blocks.containsKey(offset(pos, 0, 0, -1)))
                entry.setValue(ornaments.get(random.nextInt(ornaments.size())));
        }

        // Snow on every leaf that's open to the sky
        final List<BlockVector> snowed = new ArrayList<>();
        for (Map.Entry<BlockVector, Piece> entry : blocks.entrySet()) {
            final BlockVector above = offset(entry.getKey(), 0, 1, 0);
            if (entry.getValue() == leaves && !blocks.containsKey(above))
                snowed.add(above);
        }
        for (BlockVector pos : snowed)
            blocks.put(pos, snow);

        // Star
        final Piece gold = new Piece("GOLD_BLOCK");
        blocks.put(new BlockVector(0, top, 0), gold);
        blocks.put(new BlockVector(0, top + 1, 0), new Piece("GLOWSTONE"));
        blocks.put(new BlockVector(1, top + 1, 0), gold);
        blocks.put(new BlockVector(-1, top + 1, 0), gold);
        blocks.put(new BlockVector(0, top + 1, 1), gold);
        blocks.put(new BlockVector(0, top + 1, -1), gold);
        blocks.put(new BlockVector(0, top + 2, 0), gold);

        return blocks;
    }

    private static void disc(Map<BlockVector, Piece> blocks, int y, double radius, Piece piece) {
        final int r = (int) Math.ceil(radius);
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++)
                if (x * x + z * z <= radius * radius)
                    blocks.putIfAbsent(new BlockVector(x, y, z), piece);
    }

    private static BlockVector offset(BlockVector pos, int x, int y, int z) {
        return new BlockVector(pos.getBlockX() + x, pos.getBlockY() + y, pos.getBlockZ() + z);
    }

    // World#getMinHeight is 1.17+, worlds started at 0 before that
    private static int minHeight(World world) {
        try {
            return world.getMinHeight();
        } catch (LinkageError ex) {
            return 0;
        }
    }

    private static int parse(String arg, String name, int min, int max) {
        final int value;
        try {
            value = Integer.parseInt(arg);
        } catch (NumberFormatException ex) {
            throw new ArgumentException(String.format("%s must be a number.", name));
        }
        if (value < min || value > max)
            throw new ArgumentException(String.format("%s must be between %d and %d.", name, min, max));
        return value;
    }

    @Override
    public List<String> tabHandler(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && "undo".startsWith(args[0].toLowerCase(Locale.ROOT)))
            return Collections.singletonList("undo");
        return Collections.emptyList();
    }

    /**
     * A block of the tree. From 1.13 on it's placed as block data, before that as a material with a data value.
     */
    private static final class Piece {

        private static Method setTypeIdAndData;

        private final Material material;
        private final byte data;
        private BlockData blockData;

        private Piece(String material) {
            this(material, 0);
        }

        private Piece(String material, int data) {
            this.material = Material.getMaterial(material);
            this.data = (byte) data;
        }

        @SuppressWarnings("deprecation")
        private void place(Block block) {
            try {
                if (blockData == null) {
                    blockData = material.createBlockData();
                    // Placed leaves would decay without a log close enough
                    if (blockData instanceof Leaves)
                        ((Leaves) blockData).setPersistent(true);
                }
                block.setBlockData(blockData, false);
            } catch (LinkageError ex) {
                // No block data before 1.13, and no API for data values left after it, so the old method goes through reflection
                try {
                    if (setTypeIdAndData == null)
                        setTypeIdAndData = Block.class.getMethod("setTypeIdAndData", int.class, byte.class, boolean.class);
                    setTypeIdAndData.invoke(block, material.getId(), data, false);
                } catch (ReflectiveOperationException e) {
                    block.setType(material);
                }
            }
        }
    }

    private static final class Tree {
        private final List<BlockState> replaced = new ArrayList<>();
        private final List<Material> placed = new ArrayList<>();
        private BukkitTask task;
    }

}
