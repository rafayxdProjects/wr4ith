package com.ghostclient.module.combat;

import com.ghostclient.event.AttackEvent;
import com.ghostclient.event.Render2DEvent;
import com.ghostclient.gui.GuiTheme;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.notify.Notifier;
import com.ghostclient.render.RenderMatrices;
import com.ghostclient.setting.BoolSetting;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.Window;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

/**
 * Tracks kills, hits and deaths for the current session and draws a small overlay.
 */
public final class CombatStatisticsModule extends Module {
	private final BoolSetting showOverlay = addSetting(
			new BoolSetting("overlay", "Show Overlay", true));

	private final KillTracker killTracker = new KillTracker();
	private int kills;
	private int hits;
	private int deaths;
	private boolean wasDead;

	public CombatStatisticsModule() {
		super("combat_statistics", "Combat Statistics", "Tracks session kills, hits and deaths.", Category.COMBAT, Keybind.NONE);
	}

	@Override
	protected void onEnabled() {
		resetStats();
	}

	@Override
	protected void onDisabled() {
		if (kills > 0 || hits > 0 || deaths > 0) {
			Notifier.info("Session: " + kills + " kills, " + hits + " hits, " + deaths + " deaths",
					Notifier.MODULE_NAME_COLOR);
		}
		killTracker.clear();
		wasDead = false;
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		killTracker.clear();
		wasDead = false;
	}

	private void resetStats() {
		kills = 0;
		hits = 0;
		deaths = 0;
		wasDead = false;
		killTracker.clear();
	}

	@Override
	public void onAttack(AttackEvent event) {
		if (!(event.target() instanceof LivingEntity living) || living == event.attacker()) {
			return;
		}
		if (!living.isAlive() || living.isRemoved()) {
			return;
		}
		hits++;
		killTracker.record(living);
	}

	@Override
	public void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null) {
			return;
		}
		kills += killTracker.poll(client.world).size();
		boolean deadNow = player.isDead() || player.getHealth() <= 0.0F;
		if (deadNow && !wasDead) {
			deaths++;
			wasDead = true;
		} else if (!deadNow && player.getHealth() > 0.0F) {
			wasDead = false;
		}
	}

	@Override
	public void onRender2D(Render2DEvent event) {
		if (!showOverlay.getValue() || !RenderMatrices.isReady()) {
			return;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null || client.world == null) {
			return;
		}
		Window window = client.getWindow();
		TextRenderer tr = client.textRenderer;
		DrawContext context = event.context();
		int width = 104;
		int height = 64;
		int x = Math.max(4, window.getScaledWidth() - width - 8);
		int y = 8;
		GuiTheme.roundedBox(context, x, y, width, height, 6,
				GuiTheme.alpha(GuiTheme.PANEL_BG, 0.88F), GuiTheme.alpha(GuiTheme.PANEL_BORDER, 0.9F));
		context.drawText(tr, "Combat Stats", x + 8, y + 6, GuiTheme.ACCENT, false);
		int lineY = y + 19;
		context.drawText(tr, "Kills " + kills, x + 8, lineY, GuiTheme.TEXT, false);
		context.drawText(tr, "Hits " + hits, x + 8, lineY + 10, GuiTheme.TEXT_DIM, false);
		context.drawText(tr, "Deaths " + deaths, x + 8, lineY + 20, GuiTheme.TEXT_DIM, false);
		float ratio = kills / (float) Math.max(1, deaths);
		context.drawText(tr, "K/D " + String.format(Locale.ROOT, "%.2f", ratio), x + 8, lineY + 30,
				GuiTheme.TEXT_DIM, false);
	}
}
