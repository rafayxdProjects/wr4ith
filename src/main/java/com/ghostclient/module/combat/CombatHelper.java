package com.ghostclient.module.combat;

import com.ghostclient.compat.CompatMonitor;
import com.ghostclient.compat.SafeInventory;
import com.ghostclient.module.fun.FakePlayerModule;
import java.util.function.Predicate;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * Shared helpers for combat modules: target search, inventory actions and safe block placement.
 */
public final class CombatHelper {
	private static final Direction[] SUPPORT_ORDER = {
			Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
	};

	private CombatHelper() {
	}

	/** Common guards: local player can act (alive, not spectator, no open screen). */
	public static boolean canAct(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		return player != null && client.world != null && client.interactionManager != null
				&& client.currentScreen == null && player.isAlive() && !player.isSpectator()
				&& player.currentScreenHandler == player.playerScreenHandler;
	}

	/** Current vanilla entity interaction range of the local player (attribute based). */
	public static double entityReach(ClientPlayerEntity player) {
		return player == null ? 0.0 : Math.max(0.0, player.getEntityInteractionRange());
	}

	/** Current vanilla block interaction range of the local player (attribute based). */
	public static double blockReach(ClientPlayerEntity player) {
		return player == null ? 0.0 : Math.max(0.0, player.getBlockInteractionRange());
	}

	/** Closest distance from the player's eyes to the target hitbox. */
	public static double entityReachDistance(ClientPlayerEntity player, Entity target) {
		if (player == null || target == null) {
			return Double.MAX_VALUE;
		}
		return distanceToBox(player.getEyePos(), target.getBoundingBox());
	}

	/** True when the target hitbox is inside the player's current vanilla attack range. */
	public static boolean canReachEntity(ClientPlayerEntity player, Entity target) {
		return player != null && target != null
				&& entityReachDistance(player, target) <= entityReach(player) + 0.0001;
	}

	/** True when the point is inside the player's current vanilla block interaction range. */
	public static boolean canReachBlock(ClientPlayerEntity player, Vec3d point) {
		if (player == null || point == null) {
			return false;
		}
		double reach = blockReach(player);
		return player.getEyePos().squaredDistanceTo(point) <= reach * reach + 0.0001;
	}

	/** Nearest living, attackable target within range (block distance). */
	public static LivingEntity findTarget(ClientPlayerEntity player, ClientWorld world, double range, boolean playersOnly) {
		double bestSq = range * range;
		LivingEntity best = null;
		for (Entity entity : world.getEntities()) {
			if (!(entity instanceof LivingEntity living) || living == player) {
				continue;
			}
			if (living instanceof ArmorStandEntity || !living.isAlive() || living.isRemoved() || living.isSpectator()
					|| FakePlayerModule.isFake(living)) {
				continue;
			}
			if (playersOnly && !(living instanceof PlayerEntity)) {
				continue;
			}
			double distanceSq = living.squaredDistanceTo(player);
			if (distanceSq <= bestSq) {
				bestSq = distanceSq;
				best = living;
			}
		}
		return best;
	}

	/** Nearest living target inside both the given range and the player's current entity reach. */
	public static LivingEntity findReachableTarget(ClientPlayerEntity player, ClientWorld world, double range,
			boolean playersOnly) {
		double bestSq = range * range;
		LivingEntity best = null;
		for (Entity entity : world.getEntities()) {
			if (!(entity instanceof LivingEntity living) || living == player) {
				continue;
			}
			if (living instanceof ArmorStandEntity || !living.isAlive() || living.isRemoved() || living.isSpectator()
					|| FakePlayerModule.isFake(living)) {
				continue;
			}
			if (playersOnly && !(living instanceof PlayerEntity)) {
				continue;
			}
			double distanceSq = living.squaredDistanceTo(player);
			if (distanceSq <= bestSq && canReachEntity(player, living)) {
				bestSq = distanceSq;
				best = living;
			}
		}
		return best;
	}

	/** Maps a main-inventory index (0-35) to its slot id in the player screen handler. */
	public static int inventoryScreenSlot(int inventoryIndex) {
		return inventoryIndex < 9 ? inventoryIndex + 36 : inventoryIndex;
	}

	/** Swaps a main-inventory slot with the offhand slot through the shared safe inventory path. */
	public static void swapWithOffhand(MinecraftClient client, ClientPlayerEntity player, int inventoryIndex) {
		SafeInventory.swapWithOffhand(client, player, inventoryIndex);
	}

	/** Returns a hand that holds the given item, or null. */
	public static Hand handHolding(ClientPlayerEntity player, Item item, boolean allowOffhand) {
		if (player.getMainHandStack().isOf(item)) {
			return Hand.MAIN_HAND;
		}
		if (allowOffhand && player.getOffHandStack().isOf(item)) {
			return Hand.OFF_HAND;
		}
		return null;
	}

	/** Returns a hand that does not hold the given item, or null if both hands hold it. */
	public static Hand handNotHolding(ClientPlayerEntity player, Item item) {
		if (!player.getMainHandStack().isOf(item)) {
			return Hand.MAIN_HAND;
		}
		if (!player.getOffHandStack().isOf(item)) {
			return Hand.OFF_HAND;
		}
		return null;
	}

	/** Returns a hand whose stack does not match the filter, or null if both hands match. */
	public static Hand handNotMatching(ClientPlayerEntity player, Predicate<ItemStack> filter) {
		if (!filter.test(player.getMainHandStack())) {
			return Hand.MAIN_HAND;
		}
		if (!filter.test(player.getOffHandStack())) {
			return Hand.OFF_HAND;
		}
		return null;
	}

	/**
	 * Finds a usable hand for an item matching the filter. Checks the main hand first, then
	 * selects a hotbar slot (the client syncs the selected slot with the next interaction),
	 * and finally falls back to the offhand.
	 */
	public static Hand selectItem(ClientPlayerEntity player, Predicate<ItemStack> filter) {
		if (filter.test(player.getMainHandStack())) {
			return Hand.MAIN_HAND;
		}
		PlayerInventory inventory = player.getInventory();
		int selected = inventory.getSelectedSlot();
		for (int i = 0; i < PlayerInventory.HOTBAR_SIZE; i++) {
			if (i != selected && filter.test(inventory.getStack(i))) {
				inventory.setSelectedSlot(i);
				return Hand.MAIN_HAND;
			}
		}
		if (filter.test(player.getOffHandStack())) {
			return Hand.OFF_HAND;
		}
		return null;
	}

	/** Counts all Totems of Undying in the main inventory and offhand. */
	public static int countTotems(PlayerInventory inventory) {
		int total = 0;
		for (int i = 0; i < PlayerInventory.MAIN_SIZE; i++) {
			ItemStack stack = inventory.getStack(i);
			if (stack.isOf(net.minecraft.item.Items.TOTEM_OF_UNDYING)) {
				total += stack.getCount();
			}
		}
		return total;
	}

	/** True when the block at the position can be replaced by a placed block. */
	public static boolean isReplaceable(ClientWorld world, BlockPos pos) {
		BlockState state = world.getBlockState(pos);
		return state.isAir() || state.isReplaceable();
	}

	/** True when the block has a collision shape (solid for standing and for walls). */
	public static boolean isSolid(ClientWorld world, BlockPos pos) {
		BlockState state = world.getBlockState(pos);
		return !state.isAir() && !state.getCollisionShape(world, pos).isEmpty();
	}

	/** True for blocks that are safe crystal or hole material. */
	public static boolean isBlastResistant(BlockState state) {
		return state.isOf(net.minecraft.block.Blocks.OBSIDIAN)
				|| state.isOf(net.minecraft.block.Blocks.CRYING_OBSIDIAN)
				|| state.isOf(net.minecraft.block.Blocks.BEDROCK)
				|| state.isOf(net.minecraft.block.Blocks.RESPAWN_ANCHOR)
				|| state.isOf(net.minecraft.block.Blocks.ENDER_CHEST);
	}

	/**
	 * Places the item in the given hand at {@code pos} by using the first suitable solid
	 * neighbour block (below first, then the four sides). Checks reach before interacting,
	 * so no out-of-range interaction is sent. Returns true when the server accepts the use.
	 */
	public static boolean tryPlaceAt(MinecraftClient client, ClientPlayerEntity player, ClientWorld world, BlockPos pos,
			Hand hand) {
		if (!isReplaceable(world, pos)) {
			return false;
		}
		Vec3d eye = player.getEyePos();
		for (Direction supportDirection : SUPPORT_ORDER) {
			BlockPos support = pos.offset(supportDirection);
			BlockState supportState = world.getBlockState(support);
			if (!isSafeSupport(world, support, supportState)) {
				continue;
			}
			// Side placements only use blast resistant blocks (placed obsidian walls), never
			// random side blocks, so no interactive block is clicked by accident.
			if (supportDirection.getAxis().isHorizontal() && !isBlastResistant(supportState)) {
				continue;
			}
			Direction face = supportDirection.getOpposite();
			Vec3d center = support.toCenterPos();
			Vec3d hitPos = new Vec3d(
					center.x + face.getOffsetX() * 0.5,
					center.y + face.getOffsetY() * 0.5,
					center.z + face.getOffsetZ() * 0.5);
			if (!canReachBlock(player, hitPos)) {
				continue;
			}
			BlockHitResult hit = new BlockHitResult(hitPos, face, support, false);
			// Capture the held stack before the action, because placing the last block empties it.
			ItemStack held = player.getStackInHand(hand);
			// One interaction attempt per call keeps the packet rate low and predictable.
			ActionResult result = client.interactionManager.interactBlock(player, hand, hit);
			if (result.isAccepted()) {
				player.swingHand(hand);
				CompatMonitor.expectPlacedBlock(world, pos, held, "block placement");
				return true;
			}
			return false;
		}
		return false;
	}

	/** Solid full block that does not react to a right click (no inventory, menu or explosion). */
	private static boolean isSafeSupport(ClientWorld world, BlockPos pos, BlockState state) {
		if (state.isAir() || !state.isOpaqueFullCube() || world.getBlockEntity(pos) != null) {
			return false;
		}
		return !(state.isOf(net.minecraft.block.Blocks.RESPAWN_ANCHOR)
				|| state.isOf(net.minecraft.block.Blocks.CRAFTING_TABLE)
				|| state.isOf(net.minecraft.block.Blocks.ENCHANTING_TABLE)
				|| state.isOf(net.minecraft.block.Blocks.STONECUTTER)
				|| state.isOf(net.minecraft.block.Blocks.GRINDSTONE)
				|| state.isOf(net.minecraft.block.Blocks.LOOM)
				|| state.isOf(net.minecraft.block.Blocks.CARTOGRAPHY_TABLE)
				|| state.isOf(net.minecraft.block.Blocks.SMITHING_TABLE)
				|| state.isOf(net.minecraft.block.Blocks.FLETCHING_TABLE)
				|| state.isOf(net.minecraft.block.Blocks.BEACON)
				|| state.isOf(net.minecraft.block.Blocks.JUKEBOX)
				|| state.isOf(net.minecraft.block.Blocks.NOTE_BLOCK)
				|| state.isOf(net.minecraft.block.Blocks.DAYLIGHT_DETECTOR)
				|| state.isOf(net.minecraft.block.Blocks.COMPARATOR)
				|| state.isOf(net.minecraft.block.Blocks.REPEATER)
				|| state.isOf(net.minecraft.block.Blocks.LEVER)
				|| state.isOf(net.minecraft.block.Blocks.TNT)
				|| state.isOf(net.minecraft.block.Blocks.ANVIL)
				|| state.isOf(net.minecraft.block.Blocks.CHIPPED_ANVIL)
				|| state.isOf(net.minecraft.block.Blocks.DAMAGED_ANVIL)
				|| state.isOf(net.minecraft.block.Blocks.FLOWER_POT));
	}

	/** Distance from a point to the closest point of a box. */
	public static double distanceToBox(Vec3d point, Box box) {
		double dx = Math.max(Math.max(box.minX - point.x, 0.0), point.x - box.maxX);
		double dy = Math.max(Math.max(box.minY - point.y, 0.0), point.y - box.maxY);
		double dz = Math.max(Math.max(box.minZ - point.z, 0.0), point.z - box.maxZ);
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}

	/** True when no entity occupies the box (used to check crystal and bed space). */
	public static boolean isBoxFree(ClientWorld world, Box box) {
		return world.getOtherEntities(null, box).isEmpty();
	}
}
