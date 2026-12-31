package com.ghostclient.module.render;

import com.ghostclient.event.Render2DEvent;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.render.EspRenderer;
import com.ghostclient.render.RenderMatrices;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.ChestType;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;

public final class StorageEspModule extends Module {
	private record Container(String name, int color, boolean doubleBlock, String group) {
	}

	private static final Box BLOCK_BOX = new Box(0.12, 0.12, 0.12, 0.88, 0.88, 0.88);
	private static final Direction[] HORIZONTAL = {
			Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
	};
	private static final int YELLOW = 0xFFFFFF00;
	private static final Map<BlockEntityType<?>, Container> CONTAINERS = new HashMap<>();
	private static boolean containersInitialized;

	// Built on first render so module registration does not load the block registry early.
	private static void ensureContainers() {
		if (containersInitialized) {
			return;
		}
		containersInitialized = true;
		CONTAINERS.put(BlockEntityType.CHEST, new Container("Chest", YELLOW, true, "chests"));
		CONTAINERS.put(BlockEntityType.TRAPPED_CHEST, new Container("Trapped Chest", 0xFFFF7A59, true, "chests"));
		CONTAINERS.put(BlockEntityType.ENDER_CHEST, new Container("Ender Chest", 0xFFB07CFF, false, "other"));
		CONTAINERS.put(BlockEntityType.BARREL, new Container("Barrel", 0xFFD9A066, false, "barrels"));
		CONTAINERS.put(BlockEntityType.SHULKER_BOX, new Container("Shulker Box", 0xFFFF8FC7, false, "shulkers"));
		CONTAINERS.put(BlockEntityType.HOPPER, new Container("Hopper", 0xFF9AA3AD, false, "barrels"));
		CONTAINERS.put(BlockEntityType.FURNACE, new Container("Furnace", 0xFFFF9E64, false, "machines"));
		CONTAINERS.put(BlockEntityType.BLAST_FURNACE, new Container("Blast Furnace", 0xFFFF9E64, false, "machines"));
		CONTAINERS.put(BlockEntityType.SMOKER, new Container("Smoker", 0xFFFF9E64, false, "machines"));
		CONTAINERS.put(BlockEntityType.BREWING_STAND, new Container("Brewing Stand", 0xFFC4A7FF, false, "machines"));
		CONTAINERS.put(BlockEntityType.DISPENSER, new Container("Dispenser", 0xFFE0B34D, false, "machines"));
		CONTAINERS.put(BlockEntityType.DROPPER, new Container("Dropper", 0xFFE0B34D, false, "machines"));
		CONTAINERS.put(BlockEntityType.CRAFTER, new Container("Crafter", 0xFF7FB8FF, false, "machines"));
		CONTAINERS.put(BlockEntityType.CHISELED_BOOKSHELF, new Container("Bookshelf", 0xFFC7A26B, false, "other"));
	}

	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Range", 32.0, 8.0, 128.0, 4.0));
	private final BoolSetting labels = addSetting(
			new BoolSetting("labels", "Show Labels", true));
	private final BoolSetting distance = addSetting(
			new BoolSetting("distance", "Show Distance", true));
	private final BoolSetting fill = addSetting(
			new BoolSetting("fill", "Fill Boxes", true));
	private final BoolSetting filterChests = addSetting(
			new BoolSetting("filter_chests", "Chests", true));
	private final BoolSetting filterShulkers = addSetting(
			new BoolSetting("filter_shulkers", "Shulker Boxes", true));
	private final BoolSetting filterBarrels = addSetting(
			new BoolSetting("filter_barrels", "Barrels & Hoppers", true));
	private final BoolSetting filterMachines = addSetting(
			new BoolSetting("filter_machines", "Machines", true));
	private final BoolSetting filterOther = addSetting(
			new BoolSetting("filter_other", "Ender Chests & Shelf", true));

	public StorageEspModule() {
		super("storage_esp", "Storage ESP", "Highlights containers around you.", Category.RENDER, Keybind.NONE);
	}

	private boolean groupEnabled(String group) {
		return switch (group) {
			case "chests" -> filterChests.getValue();
			case "shulkers" -> filterShulkers.getValue();
			case "barrels" -> filterBarrels.getValue();
			case "machines" -> filterMachines.getValue();
			default -> filterOther.getValue();
		};
	}

	@Override
	public void onRender2D(Render2DEvent event) {
		MinecraftClient client = MinecraftClient.getInstance();
		ClientWorld world = client.world;
		ClientPlayerEntity player = client.player;
		if (world == null || player == null || !RenderMatrices.isReady()) {
			return;
		}
		ensureContainers();

		DrawContext context = event.context();
		double maxRange = range.getValue();
		double maxRangeSq = maxRange * maxRange;
		boolean showLabels = labels.getValue();
		boolean showDistance = distance.getValue();
		boolean drawFill = fill.getValue();

		for (BlockEntity blockEntity : world.getBlockEntities()) {
			if (blockEntity.isRemoved()) {
				continue;
			}
			Container container = CONTAINERS.get(blockEntity.getType());
			if (container == null || !groupEnabled(container.group)) {
				continue;
			}

			BlockPos pos = blockEntity.getPos();
			Box box = BLOCK_BOX.offset(pos);
			String name = container.name;

			// A double chest is two chest block entities. Combine them into one box
			// and draw it once, from the half with the lower position.
			if (container.doubleBlock) {
				BlockState state = world.getBlockState(pos);
				BlockPos pair = findPair(world, pos, state);
				if (pair != null) {
					if (pos.compareTo(pair) > 0) {
						continue;
					}
					int minX = Math.min(pos.getX(), pair.getX());
					int maxX = Math.max(pos.getX(), pair.getX());
					int minZ = Math.min(pos.getZ(), pair.getZ());
					int maxZ = Math.max(pos.getZ(), pair.getZ());
					box = new Box(
							minX + BLOCK_BOX.minX, pos.getY() + BLOCK_BOX.minY, minZ + BLOCK_BOX.minZ,
							maxX + BLOCK_BOX.maxX, pos.getY() + BLOCK_BOX.maxY, maxZ + BLOCK_BOX.maxZ);
					name = "Double " + name;
				}
			}

			double centerX = (box.minX + box.maxX) * 0.5;
			double centerY = (box.minY + box.maxY) * 0.5;
			double centerZ = (box.minZ + box.maxZ) * 0.5;
			double distanceSq = player.squaredDistanceTo(centerX, centerY, centerZ);
			if (distanceSq > maxRangeSq) {
				continue;
			}

			String label = null;
			if (showLabels) {
				label = showDistance
						? name + " " + String.format(Locale.ROOT, "%.0f", Math.sqrt(distanceSq)) + "m"
						: name;
			}
			EspRenderer.drawBox(context, box, container.color | 0xFF000000, drawFill, label, -1.0F);
		}
	}

	/**
	 * Returns the other half of a double chest next to {@code pos}, or null.
	 */
	private static BlockPos findPair(ClientWorld world, BlockPos pos, BlockState state) {
		if (!(state.getBlock() instanceof ChestBlock)) {
			return null;
		}
		ChestType type = state.get(ChestBlock.CHEST_TYPE);
		if (type == ChestType.SINGLE) {
			return null;
		}
		Direction facing = ChestBlock.getFacing(state);
		for (Direction direction : HORIZONTAL) {
			BlockPos neighbor = pos.offset(direction);
			BlockState neighborState = world.getBlockState(neighbor);
			if (neighborState.isOf(state.getBlock())
					&& neighborState.get(ChestBlock.CHEST_TYPE) == type.getOpposite()
					&& ChestBlock.getFacing(neighborState) == facing
					&& world.getBlockEntity(neighbor) != null) {
				return neighbor;
			}
		}
		return null;
	}
}
