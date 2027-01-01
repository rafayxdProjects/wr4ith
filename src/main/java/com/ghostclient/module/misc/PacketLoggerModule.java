package com.ghostclient.module.misc;

import com.ghostclient.GhostClient;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.CompatStatus;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import net.minecraft.network.packet.Packet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Writes the class name of each incoming and outgoing packet to the game log. It only
 * reads packet names; it never changes, delays or cancels a packet. The log rate is
 * capped so a busy connection cannot flood the log file.
 */
public final class PacketLoggerModule extends Module {
	private static final Logger LOGGER = LoggerFactory.getLogger("GhostClient/PacketLogger");
	private static final int MAX_LOGS_PER_SECOND = 120;

	private static long windowStartNanos;
	private static int windowCount;

	private final BoolSetting incoming = addSetting(
			new BoolSetting("incoming", "Log Incoming (S2C)", true));
	private final BoolSetting outgoing = addSetting(
			new BoolSetting("outgoing", "Log Outgoing (C2S)", true));

	public PacketLoggerModule() {
		super("packet_logger", "PacketLogger", "Logs packet names to the game log.",
				Category.MISC, Keybind.NONE, CompatStatus.UNTESTED);
	}

	/** Called by the connection hook on the network thread. Never throws. */
	public static void log(String direction, Packet<?> packet) {
		if (packet == null) {
			return;
		}
		try {
			GhostClient ghost = GhostClient.get();
			if (ghost == null || ghost.getModuleManager() == null) {
				return;
			}
			Module module = ghost.getModuleManager().getById("packet_logger");
			if (!(module instanceof PacketLoggerModule logger) || !logger.isEnabled()) {
				return;
			}
			boolean incomingPacket = "S2C".equals(direction);
			if (incomingPacket ? !logger.incoming.getValue() : !logger.outgoing.getValue()) {
				return;
			}
			long now = System.nanoTime();
			if (now - windowStartNanos >= 1_000_000_000L) {
				windowStartNanos = now;
				windowCount = 0;
			}
			if (windowCount >= MAX_LOGS_PER_SECOND) {
				if (windowCount == MAX_LOGS_PER_SECOND) {
					windowCount++;
					LOGGER.warn("[PacketLogger] more than {} packets in one second; extra lines are skipped",
							MAX_LOGS_PER_SECOND);
				}
				return;
			}
			windowCount++;
			LOGGER.info("[PacketLogger] {} {}", direction, packet.getClass().getSimpleName());
		} catch (RuntimeException e) {
			// Logging must never break the connection handler.
		}
	}
}
