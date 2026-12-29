package com.ghostclient.widgets.widget;

import com.ghostclient.gui.GuiTheme;
import com.ghostclient.widgets.Widget;
import com.ghostclient.widgets.WidgetCanvas;
import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;
import com.ghostclient.widgets.WidgetRenderer;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.network.ClientPlayerEntity;

/** Player name, health value with absorption and an animated health bar. */
public final class PlayerStatusWidget extends Widget {
	private static final int MIN_BAR_WIDTH = 96;

	private String nameText = "";
	private String healthText = "";
	private float targetFraction = 1.0F;
	private float barAnim = 1.0F;
	private int barColor = WidgetRenderer.TEXT;

	public PlayerStatusWidget() {
		super("player_status", "Player Status", "Shows your name, health and absorption.",
				WidgetCategory.PLAYER, 0.012, 0.44, 1.0F, true);
	}

	@Override
	public void update(WidgetContext ctx) {
		TextRenderer tr = ctx.textRenderer();
		ClientPlayerEntity player = ctx.player();
		barColor = ctx.accent();
		if (player == null) {
			String sessionName = "Player";
			MinecraftClient client = ctx.client();
			if (client.getSession() != null && client.getSession().getUsername() != null
					&& !client.getSession().getUsername().isEmpty()) {
				sessionName = client.getSession().getUsername();
			}
			nameText = WidgetRenderer.trim(tr, sessionName, 78);
			healthText = "20.0";
			targetFraction = 1.0F;
		} else {
			nameText = WidgetRenderer.trim(tr, player.getName().getString(), 78);
			float health = player.getHealth();
			float absorption = player.getAbsorptionAmount();
			healthText = String.format(Locale.ROOT, "%.1f", health);
			if (absorption > 0.0F) {
				healthText += String.format(Locale.ROOT, " +%.1f", absorption);
			}
			float maxHealth = Math.max(1.0F, player.getMaxHealth());
			targetFraction = Math.max(0.0F, Math.min(1.0F, (health + absorption) / maxHealth));
			if (targetFraction <= 0.5F) {
				barColor = WidgetRenderer.AMBER;
			}
		}
		if (ctx.animations() && ctx.delta() > 0.0F) {
			barAnim = GuiTheme.approach(barAnim, targetFraction, ctx.delta(), 8.0F);
			barAnim = Math.max(0.0F, Math.min(1.0F, barAnim));
		} else {
			barAnim = targetFraction;
		}
		int nameW = tr.getWidth(nameText);
		int healthW = tr.getWidth(healthText);
		width = Math.max(MIN_BAR_WIDTH, nameW + 6 + healthW) + WidgetRenderer.PAD_LEFT + WidgetRenderer.PAD_RIGHT;
		height = WidgetRenderer.PAD_Y + tr.fontHeight + 3 + 3 + WidgetRenderer.PAD_Y;
		present = true;
	}

	@Override
	public void draw(WidgetCanvas canvas) {
		canvas.panel(width, height, 6, true);
		int x = WidgetRenderer.PAD_LEFT;
		int y = WidgetRenderer.PAD_Y;
		canvas.text(nameText, x, y, WidgetRenderer.TEXT);
		canvas.text(healthText, width - WidgetRenderer.PAD_RIGHT - canvas.width(healthText), y, barColor);
		int barY = y + canvas.fontHeight() + 3;
		canvas.bar(x, barY, width - WidgetRenderer.PAD_LEFT - WidgetRenderer.PAD_RIGHT, 3, barAnim, barColor,
				WidgetRenderer.TRACK);
	}
}
