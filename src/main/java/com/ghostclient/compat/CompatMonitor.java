package com.ghostclient.compat;

import com.ghostclient.GhostClient;
import com.ghostclient.module.Module;
import com.ghostclient.module.ModuleManager;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.client.network.PlayerListEntry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.EntityPosition;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRotationS2CPacket;
import net.minecraft.network.packet.s2c.play.PositionFlag;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Minecraft-side glue for the compatibility test framework.
 *
 * It tracks which module is running, asks {@link CompatState} whether an automated action
 * is allowed by the active profile, checks that predicted block and inventory changes are
 * confirmed by the server, and records server position and rotation corrections. It never
 * hides actions or changes packets to avoid detection; when a profile denies an action or
 * a module keeps failing confirmation, the action is cancelled or the module is disabled.
 */
public final class CompatMonitor {
	private static final Logger LOGGER = LoggerFactory.getLogger("GhostClient/Compat");
	private static final CompatState STATE = new CompatState(AcProfile.OFF);
	private static final ThreadLocal<String> CURRENT_MODULE = new ThreadLocal<>();
	private static final List<BlockCheck> BLOCK_CHECKS = new ArrayList<>();
	private static final List<InventoryCheck> INVENTORY_CHECKS = new ArrayList<>();
	private static final List<EntityCheck> ENTITY_CHECKS = new ArrayList<>();
	private static final MovementTracker MOVEMENT = new MovementTracker();
	private static final int MAX_CHECKS = 64;
	private static final double MIN_CORRECTION_DISTANCE = 0.05;
	private static final double MAX_CORRECTION_DISTANCE = 8.0;

	static {
		STATE.setListener(CompatMonitor::onEvent);
	}

	private record BlockCheck(String moduleId, ClientWorld world, BlockPos pos, Predicate<BlockState> expected,
			String label, long dueTick) {
	}

	private record InventoryCheck(String moduleId, ClientWorld world, Predicate<ClientPlayerEntity> condition,
			String label, long dueTick) {
	}

	private record EntityCheck(String moduleId, ClientWorld world, net.minecraft.util.math.Box box,
			Predicate<net.minecraft.entity.Entity> expected, String label, long dueTick) {
	}

	private static ClientWorld lastWorld;
	private static long tick;
	private static long worldChangeTick;
	private static boolean logWriteWarned;

	private CompatMonitor() {
	}

	/** Starts a new diagnostics session. Called once from the client entry point. */
	public static void onSessionStart() {
		BLOCK_CHECKS.clear();
		INVENTORY_CHECKS.clear();
		ENTITY_CHECKS.clear();
		MOVEMENT.reset();
		tick = 0L;
		worldChangeTick = 0L;
		lastWorld = null;
		appendLog("=== WR4ITH " + GhostClient.MOD_VERSION + " compatibility diagnostics "
				+ Instant.now() + " ===");
	}

	/** Called by the module manager before a module tick. */
	public static void enterModule(Module module) {
		if (module == null) {
			CURRENT_MODULE.remove();
		} else {
			CURRENT_MODULE.set(module.getId());
		}
	}

	/** Called by the module manager after a module tick, also when the tick throws. */
	public static void exitModule() {
		CURRENT_MODULE.remove();
	}

	public static String currentModuleId() {
		return CURRENT_MODULE.get();
	}

	public static void setProfile(AcProfile profile) {
		STATE.setProfile(profile == null ? AcProfile.OFF : profile);
	}

	public static AcProfile profile() {
		return STATE.currentProfile();
	}

	public static CompatState.Stats stats(AcProfile profile) {
		return STATE.stats(profile);
	}

	/** Resets the shared inventory gap after a module is disabled or the world changes. */
	public static void resetInventoryTimer() {
		STATE.resetInventoryTimer();
	}

	/**
	 * Compatibility decision for one automated action from the module that is ticking.
	 * Returns true for manual player actions and when the action is allowed and recorded.
	 */
	public static boolean allowAction(ActionType type, double reach) {
		try {
			String moduleId = CURRENT_MODULE.get();
			if (moduleId == null) {
				return true;
			}
			return STATE.beginAction(moduleId, type, reach, System.nanoTime()).allowed();
		} catch (RuntimeException e) {
			LOGGER.error("Compatibility check failed; the automated action was blocked.", e);
			return false;
		}
	}

	/** Schedules a check that the block at the position becomes the expected block. */
	public static void expectBlock(ClientWorld world, BlockPos pos, Predicate<BlockState> expected, String label) {
		String moduleId = CURRENT_MODULE.get();
		if (moduleId == null || world == null || pos == null || expected == null) {
			return;
		}
		addBlockCheck(new BlockCheck(moduleId, world, pos.toImmutable(), expected,
				label == null ? "block action" : label, tick + checkDelayTicks()));
	}

	/** Schedules a block confirmation check for a held block item. */
	public static void expectPlacedBlock(ClientWorld world, BlockPos pos, ItemStack stack, String label) {
		if (stack == null || !(stack.getItem() instanceof BlockItem blockItem)) {
			return;
		}
		expectBlock(world, pos, state -> state.isOf(blockItem.getBlock()), label);
	}

	/** Schedules a check that an inventory operation has the expected local result. */
	public static void expectInventory(MinecraftClient client, String label, Predicate<ClientPlayerEntity> condition) {
		String moduleId = CURRENT_MODULE.get();
		if (moduleId == null || client == null || client.world == null || client.player == null || condition == null) {
			return;
		}
		addInventoryCheck(new InventoryCheck(moduleId, client.world, condition,
				label == null ? "inventory action" : label, tick + checkDelayTicks()));
	}

	/** Schedules a check that an entity matching the condition exists in the box. */
	public static void expectEntity(ClientWorld world, net.minecraft.util.math.Box box, String label,
			Predicate<net.minecraft.entity.Entity> expected) {
		String moduleId = CURRENT_MODULE.get();
		if (moduleId == null || world == null || box == null || expected == null) {
			return;
		}
		if (ENTITY_CHECKS.size() >= MAX_CHECKS) {
			ENTITY_CHECKS.remove(0);
		}
		ENTITY_CHECKS.add(new EntityCheck(moduleId, world, box, expected,
				label == null ? "entity action" : label, tick + checkDelayTicks()));
	}

	private static void addBlockCheck(BlockCheck check) {
		if (BLOCK_CHECKS.size() >= MAX_CHECKS) {
			BLOCK_CHECKS.remove(0);
		}
		BLOCK_CHECKS.add(check);
	}

	private static void addInventoryCheck(InventoryCheck check) {
		if (INVENTORY_CHECKS.size() >= MAX_CHECKS) {
			INVENTORY_CHECKS.remove(0);
		}
		INVENTORY_CHECKS.add(check);
	}

	/** Called once per client tick before module ticks. */
	public static void onClientTick(MinecraftClient client) {
		try {
			tick++;
			ClientWorld world = client == null ? null : client.world;
			if (world != lastWorld) {
				lastWorld = world;
				worldChangeTick = tick;
				BLOCK_CHECKS.clear();
				INVENTORY_CHECKS.clear();
				ENTITY_CHECKS.clear();
				STATE.resetInventoryTimer();
				STATE.clearAllUnconfirmed();
				MOVEMENT.onWorldChange();
				if (world != null) {
					logModuleStates("world change");
				}
				return;
			}
			if (world == null) {
				BLOCK_CHECKS.clear();
				INVENTORY_CHECKS.clear();
				ENTITY_CHECKS.clear();
				return;
			}
			ClientPlayerEntity player = client.player;
			if (player != null) {
				MOVEMENT.onClientTick(tick, player.getX(), player.getY(), player.getZ(), player.isOnGround(),
						latency(client));
			}
			resolveBlockChecks(world);
			resolveInventoryChecks(client, world);
			resolveEntityChecks(world);
		} catch (RuntimeException e) {
			LOGGER.error("Compatibility tick failed; pending checks were cleared.", e);
			BLOCK_CHECKS.clear();
			INVENTORY_CHECKS.clear();
			ENTITY_CHECKS.clear();
			noteNetworkError("compatibility tick error: " + e.getClass().getSimpleName());
		}
	}

	private static void resolveBlockChecks(ClientWorld world) {
		Iterator<BlockCheck> iterator = BLOCK_CHECKS.iterator();
		while (iterator.hasNext()) {
			BlockCheck check = iterator.next();
			if (check.world() != world) {
				iterator.remove();
				continue;
			}
			if (tick < check.dueTick()) {
				continue;
			}
			iterator.remove();
			BlockState actual = world.getBlockState(check.pos());
			if (check.expected().test(actual)) {
				STATE.noteConfirmed(check.moduleId());
			} else {
				handleUnconfirmed(check.moduleId(), check.label() + " at " + formatPos(check.pos())
						+ " was not confirmed by the server (found " + describeState(actual) + ")");
			}
		}
	}

	private static void resolveInventoryChecks(MinecraftClient client, ClientWorld world) {
		Iterator<InventoryCheck> iterator = INVENTORY_CHECKS.iterator();
		ClientPlayerEntity player = client.player;
		while (iterator.hasNext()) {
			InventoryCheck check = iterator.next();
			if (check.world() != world) {
				iterator.remove();
				continue;
			}
			if (player == null) {
				iterator.remove();
				continue;
			}
			if (client.currentScreen != null || player.currentScreenHandler != player.playerScreenHandler) {
				// A screen changed after the action; skip instead of reporting a false rejection.
				iterator.remove();
				continue;
			}
			if (tick < check.dueTick()) {
				continue;
			}
			iterator.remove();
			boolean confirmed;
			try {
				confirmed = check.condition().test(player);
			} catch (RuntimeException e) {
				LOGGER.warn("Inventory confirmation check '{}' failed.", check.label(), e);
				confirmed = true;
			}
			if (confirmed) {
				STATE.noteConfirmed(check.moduleId());
			} else {
				handleUnconfirmed(check.moduleId(), check.label() + " was not confirmed by the server");
			}
		}
	}

	private static void resolveEntityChecks(ClientWorld world) {
		Iterator<EntityCheck> iterator = ENTITY_CHECKS.iterator();
		while (iterator.hasNext()) {
			EntityCheck check = iterator.next();
			if (check.world() != world) {
				iterator.remove();
				continue;
			}
			if (tick < check.dueTick()) {
				continue;
			}
			iterator.remove();
			boolean confirmed = world.getOtherEntities(null, check.box()).stream().anyMatch(check.expected());
			if (confirmed) {
				STATE.noteConfirmed(check.moduleId());
			} else {
				handleUnconfirmed(check.moduleId(), check.label() + " was not confirmed by the server");
			}
		}
	}

	private static void handleUnconfirmed(String moduleId, String detail) {
		int count = STATE.noteUnconfirmed(moduleId, detail);
		if (STATE.shouldFailSafe(moduleId)) {
			failSafe(moduleId, count + " unconfirmed actions in profile "
					+ STATE.currentProfile().getDisplayName());
		}
	}

	private static void failSafe(String moduleId, String reason) {
		boolean disabled = false;
		try {
			GhostClient ghost = GhostClient.get();
			if (ghost != null && ghost.getModuleManager() != null) {
				Module module = ghost.getModuleManager().getById(moduleId);
				if (module != null && module.isEnabled()) {
					module.setEnabled(false);
					disabled = true;
				}
			}
		} catch (RuntimeException e) {
			LOGGER.error("Compatibility fail-safe could not disable module '{}'.", moduleId, e);
		}
		BLOCK_CHECKS.removeIf(check -> check.moduleId().equals(moduleId));
		INVENTORY_CHECKS.removeIf(check -> check.moduleId().equals(moduleId));
		ENTITY_CHECKS.removeIf(check -> check.moduleId().equals(moduleId));
		STATE.noteFailSafe(moduleId, reason + (disabled ? "; module disabled" : "; module was not enabled"));
	}

	/**
	 * Called from the network handler before the vanilla handler applies a server position
	 * packet. Small moves are recorded as server position corrections; large teleports and
	 * packets right after a world change are ignored.
	 */
	public static void onServerPositionLook(MinecraftClient client, PlayerPositionLookS2CPacket packet) {
		try {
			if (client == null || packet == null) {
				return;
			}
			ClientPlayerEntity player = client.player;
			if (player == null || client.world == null || player.hasVehicle() || player.isSpectator()) {
				return;
			}
			if (player.age < 20 || tick - worldChangeTick < 20) {
				return;
			}
			EntityPosition change = packet.change();
			Set<PositionFlag> relatives = packet.relatives();
			Vec3d pos = change.position();
			double dx = relatives.contains(PositionFlag.X) ? pos.x : pos.x - player.getX();
			double dy = relatives.contains(PositionFlag.Y) ? pos.y : pos.y - player.getY();
			double dz = relatives.contains(PositionFlag.Z) ? pos.z : pos.z - player.getZ();
			double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
			float targetYaw = relatives.contains(PositionFlag.Y_ROT)
					? player.getYaw() + change.yaw() : change.yaw();
			float targetPitch = relatives.contains(PositionFlag.X_ROT)
					? player.getPitch() + change.pitch() : change.pitch();
			double rotationDelta = Math.abs(MathHelper.wrapDegrees(targetYaw - player.getYaw()))
					+ Math.abs(targetPitch - player.getPitch());
			if (distance > MAX_CORRECTION_DISTANCE) {
				return;
			}
			if (distance < MIN_CORRECTION_DISTANCE && rotationDelta < 1.0) {
				return;
			}
			int ping = latency(client);
			MovementTracker.Correction correction = MOVEMENT.onServerPositionCorrection(tick, dx, dy, dz,
					rotationDelta, ping);
			String moduleId = STATE.moduleForRecentAction(System.nanoTime());
			MovementTracker.Snapshot snapshot = MOVEMENT.snapshot();
			STATE.noteServerCorrection(moduleId, String.format(Locale.ROOT,
					"server correction: position=%.2f blocks, rotation=%.1f deg, predictionDiscrepancy=%s, ground=%s, latency=%d ms, ticksSinceCorrection=%d%s",
					correction.distance(), correction.rotationDegrees(), correction.predictionDiscrepancy(),
					snapshot.onGround(), correction.latencyMs(), snapshot.ticksSinceCorrection(),
					moduleId == null ? "" : ", after " + moduleId));
		} catch (RuntimeException e) {
			LOGGER.error("Could not record a server position correction.", e);
			noteNetworkError("server position correction error: " + e.getClass().getSimpleName());
		}
	}

	/** Records forced server rotation changes that differ from the client rotation. */
	public static void onServerRotation(MinecraftClient client, PlayerRotationS2CPacket packet) {
		try {
			if (client == null || packet == null) {
				return;
			}
			ClientPlayerEntity player = client.player;
			if (player == null || client.world == null || player.age < 20 || tick - worldChangeTick < 20) {
				return;
			}
			float targetYaw = packet.relativeYaw() ? player.getYaw() + packet.yaw() : packet.yaw();
			float targetPitch = packet.relativePitch() ? player.getPitch() + packet.pitch() : packet.pitch();
			float yawDelta = Math.abs(MathHelper.wrapDegrees(targetYaw - player.getYaw()));
			float pitchDelta = Math.abs(targetPitch - player.getPitch());
			if (yawDelta + pitchDelta < 1.0F) {
				return;
			}
			int ping = latency(client);
			MovementTracker.Correction correction = MOVEMENT.onServerRotationCorrection(tick,
					yawDelta + pitchDelta, ping);
			String moduleId = STATE.moduleForRecentAction(System.nanoTime());
			MovementTracker.Snapshot snapshot = MOVEMENT.snapshot();
			STATE.noteServerCorrection(moduleId, String.format(Locale.ROOT,
					"server rotation correction: rotation=%.1f deg, predictionDiscrepancy=%s, ground=%s, latency=%d ms, ticksSinceCorrection=%d%s",
					correction.rotationDegrees(), correction.predictionDiscrepancy(), snapshot.onGround(),
					correction.latencyMs(), snapshot.ticksSinceCorrection(),
					moduleId == null ? "" : ", after " + moduleId));
		} catch (RuntimeException e) {
			LOGGER.error("Could not record a server rotation correction.", e);
			noteNetworkError("server rotation correction error: " + e.getClass().getSimpleName());
		}
	}

	/** Records a combat interaction failure for the module that is ticking. */
	public static void noteCombatFailure(String moduleId, String detail) {
		try {
			STATE.noteCombatFailure(moduleId == null ? CURRENT_MODULE.get() : moduleId,
					detail == null ? "combat action failed" : detail, System.nanoTime());
		} catch (RuntimeException e) {
			LOGGER.error("Could not record a combat interaction failure.", e);
		}
	}

	/** Records a network handling error without throwing into the packet path. */
	public static void noteNetworkError(String detail) {
		try {
			STATE.noteNetworkError(detail == null ? "network error" : detail, System.nanoTime());
		} catch (RuntimeException e) {
			LOGGER.error("Could not record a network error.", e);
		}
	}

	/** Called when a server connection is ready, before normal play. */
	public static void onConnectionJoin() {
		BLOCK_CHECKS.clear();
		INVENTORY_CHECKS.clear();
		ENTITY_CHECKS.clear();
		STATE.resetInventoryTimer();
		STATE.clearAllUnconfirmed();
		MOVEMENT.onWorldChange();
		appendLog(Instant.now() + " connection joined; pending confirmation checks cleared");
	}

	/** Called when the server connection closes; writes a final summary of this connection. */
	public static void onConnectionDisconnect() {
		BLOCK_CHECKS.clear();
		INVENTORY_CHECKS.clear();
		ENTITY_CHECKS.clear();
		STATE.resetInventoryTimer();
		STATE.clearAllUnconfirmed();
		MOVEMENT.onDisconnect();
		logSessionSummary("connection closed");
		logModuleStates("connection closed");
	}

	/** Called once when the game client stops; writes a final session summary. */
	public static void onSessionEnd() {
		logSessionSummary("client stopping");
		logModuleStates("client stopping");
	}

	private static void logSessionSummary(String reason) {
		AcProfile profile = STATE.currentProfile();
		CompatState.Stats stats = STATE.stats(profile);
		appendLog(Instant.now() + " session summary (" + reason + "): profile=" + profile.getDisplayName()
				+ ", actions=" + stats.actions() + ", blocked=" + stats.blocked()
				+ ", unconfirmed=" + stats.unconfirmed() + ", corrections=" + stats.corrections()
				+ ", moduleFaults=" + ModuleDiagnostics.failureCount() + ", " + MOVEMENT.describe());
	}

	private static void logModuleStates(String reason) {
		try {
			GhostClient ghost = GhostClient.get();
			ModuleManager manager = ghost == null ? null : ghost.getModuleManager();
			if (manager == null) {
				return;
			}
			List<String> enabled = new ArrayList<>();
			for (Module module : manager.getModules()) {
				if (module.isEnabled()) {
					enabled.add(module.getId());
				}
			}
			appendLog(Instant.now() + " module state (" + reason + "): " + enabled.size() + "/"
					+ manager.getModules().size() + " enabled"
					+ (enabled.isEmpty() ? "" : ": " + String.join(", ", enabled)));
		} catch (RuntimeException e) {
			LOGGER.warn("Could not write the module state summary: {}", e.getMessage());
		}
	}

	private static int checkDelayTicks() {
		try {
			return ConfirmationTiming.delayTicks(latency(MinecraftClient.getInstance()));
		} catch (RuntimeException e) {
			return ConfirmationTiming.BASE_DELAY_TICKS;
		}
	}

	private static int latency(MinecraftClient client) {
		if (client == null || client.player == null || client.getNetworkHandler() == null) {
			return 0;
		}
		try {
			PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
			return entry == null ? 0 : Math.max(0, entry.getLatency());
		} catch (RuntimeException e) {
			return 0;
		}
	}

	private static String formatPos(BlockPos pos) {
		return pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
	}

	private static String describeState(BlockState state) {
		if (state.isAir()) {
			return "air";
		}
		return state.getBlock().getName().getString();
	}

	private static void onEvent(CompatState.Event event) {
		LOGGER.info("[{}] {} {}: {}", event.profile().getDisplayName(), event.moduleId(), event.type(),
				event.detail());
		appendLog(Instant.ofEpochMilli(event.timeMillis()) + " [" + event.profile().getDisplayName() + "] "
				+ event.moduleId() + " " + event.type() + ": " + event.detail());
	}

	private static synchronized void appendLog(String line) {
		try {
			Path directory = FabricLoader.getInstance().getConfigDir().resolve(GhostClient.MOD_ID);
			Files.createDirectories(directory);
			Path file = directory.resolve("diagnostics.log");
			Files.writeString(file, line + System.lineSeparator(), StandardCharsets.UTF_8,
					StandardOpenOption.CREATE, StandardOpenOption.APPEND);
		} catch (Exception e) {
			if (!logWriteWarned) {
				logWriteWarned = true;
				LOGGER.warn("Could not write the compatibility diagnostics log: {}", e.getMessage());
			}
		}
	}
}
