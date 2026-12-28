package com.ghostclient.module.render;

import com.ghostclient.GhostClient;
import com.ghostclient.event.Render2DEvent;
import com.ghostclient.friends.FriendManager;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.render.EspRenderer;
import com.ghostclient.render.RenderMatrices;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.ModeSetting;
import com.ghostclient.setting.NumberSetting;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Box;

public final class PlayerEspModule extends Module {
	private static final int COLOR = 0xFFFF6B6B;

	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Range", 96.0, 16.0, 256.0, 8.0));
	private final BoolSetting health = addSetting(
			new BoolSetting("health", "Health Bar", true));
	private final BoolSetting labels = addSetting(
			new BoolSetting("labels", "Show Names", true));
	private final BoolSetting distance = addSetting(
			new BoolSetting("distance", "Show Distance", true));
	private final BoolSetting fill = addSetting(
			new BoolSetting("fill", "Fill Boxes", false));
	private final ModeSetting friendFilter = addSetting(
			new ModeSetting("friend_filter", "Friend Filter", "All", "All", "Hide Friends", "Only Friends"));

	public PlayerEspModule() {
		super("player_esp", "Player ESP", "Highlights other players. Filters friends when set.", Category.RENDER, Keybind.NONE);
	}

	@Override
	public void onRender2D(Render2DEvent event) {
		MinecraftClient client = MinecraftClient.getInstance();
		ClientWorld world = client.world;
		ClientPlayerEntity player = client.player;
		if (world == null || player == null || !RenderMatrices.isReady()) {
			return;
		}

		DrawContext context = event.context();
		float tickProgress = event.tickCounter().getTickProgress(false);
		double maxRangeSq = range.getValue() * range.getValue();
		boolean showHealth = health.getValue();
		boolean showLabels = labels.getValue();
		boolean showDistance = distance.getValue();
		boolean drawFill = fill.getValue();

		for (AbstractClientPlayerEntity other : world.getPlayers()) {
			if (other == player || other.isRemoved() || !other.isAlive() || other.isSpectator()) {
				continue;
			}
			FriendManager friends = GhostClient.get().getFriendManager();
			boolean friend = friends != null && friends.isFriend(other.getName().getString());
			if ("Hide Friends".equals(friendFilter.getValue()) && friend) {
				continue;
			}
			if ("Only Friends".equals(friendFilter.getValue()) && !friend) {
				continue;
			}
			double distanceSq = other.squaredDistanceTo(player);
			if (distanceSq > maxRangeSq) {
				continue;
			}

			Box box = EspRenderer.interpolatedBox(other, tickProgress);
			float healthFraction = showHealth ? other.getHealth() / other.getMaxHealth() : -1.0F;
			String label = null;
			if (showLabels) {
				String name = other.getName().getString();
				label = showDistance
						? name + " " + String.format(Locale.ROOT, "%.1f", Math.sqrt(distanceSq)) + "m"
						: name;
			}
			EspRenderer.drawBox(context, box, COLOR, drawFill, label, healthFraction);
		}
	}
}
