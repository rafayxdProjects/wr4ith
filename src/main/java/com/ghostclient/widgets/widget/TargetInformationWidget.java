package com.ghostclient.widgets.widget;

import com.ghostclient.GhostClient;
import com.ghostclient.combat.CombatManager;
import com.ghostclient.gui.GuiTheme;
import com.ghostclient.widgets.Widget;
import com.ghostclient.widgets.WidgetCanvas;
import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;
import com.ghostclient.widgets.WidgetRenderer;
import java.util.Locale;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;

/**
 * Current combat target from the shared CombatManager: name, health, absorption, distance
 * and armor. Hidden in the live HUD while there is no target. Uses sample data in the editor.
 */
public final class TargetInformationWidget extends Widget {
	private static final int MAX_NAME_WIDTH = 82;
	private static final int MIN_WIDTH = 132;

	private String nameText = "";
	private String healthText = "";
	private String infoText = "";
	private float targetFraction = 1.0F;
	private float barAnim = 1.0F;
	private int barColor = WidgetRenderer.TEXT;

	public TargetInformationWidget() {
		super("target_information", "Target Information", "Shows the shared combat target with health and armor.",
				WidgetCategory.COMBAT, 0.988, 0.404, 1.0F, true);
	}

	@Override
	public void update(WidgetContext ctx) {
		TextRenderer tr = ctx.textRenderer();
		ClientPlayerEntity player = ctx.player();
		LivingEntity target = null;
		GhostClient ghost = GhostClient.get();
		if (ghost != null && ghost.getCombatManager() != null) {
			CombatManager combat = ghost.getCombatManager();
			target = combat.getCurrentTarget();
		}
		boolean real = target != null && target.isAlive() && !target.isRemoved();
		present = real || ctx.isPreview();
		if (!present) {
			width = 0;
			height = 0;
			return;
		}

		String name;
		float health;
		float absorption;
		float maxHealth;
		int armor;
		double distance = -1.0;
		if (real) {
			name = target.getName().getString();
			maxHealth = Math.max(1.0F, target.getMaxHealth());
			health = target.getHealth();
			absorption = target.getAbsorptionAmount();
			armor = target.getArmor();
			if (player != null) {
				distance = Math.sqrt(target.squaredDistanceTo(player));
			}
		} else {
			name = "Target";
			maxHealth = 20.0F;
			health = 16.4F;
			absorption = 0.0F;
			armor = 12;
			distance = 3.2;
		}
		nameText = WidgetRenderer.trim(tr, name, MAX_NAME_WIDTH);
		healthText = String.format(Locale.ROOT, "%.1f", health);
		if (absorption > 0.0F) {
			healthText += String.format(Locale.ROOT, " +%.1f", absorption);
		}
		StringBuilder info = new StringBuilder();
		if (distance >= 0.0) {
			info.append(String.format(Locale.ROOT, "%.1fm", distance));
		}
		if (ctx.isPreview() || real) {
			if (info.length() > 0) {
				info.append("  ");
			}
			info.append("Armor ").append(armor);
		}
		infoText = WidgetRenderer.trim(tr, info.toString(), 150);
		targetFraction = Math.max(0.0F, Math.min(1.0F, (health + absorption) / maxHealth));
		barColor = targetFraction > 0.5F ? ctx.accent() : WidgetRenderer.AMBER;
		if (ctx.animations() && ctx.delta() > 0.0F) {
			barAnim = GuiTheme.approach(barAnim, targetFraction, ctx.delta(), 8.0F);
			barAnim = Math.max(0.0F, Math.min(1.0F, barAnim));
		} else {
			barAnim = targetFraction;
		}
		int contentWidth = Math.max(tr.getWidth(nameText) + 6 + tr.getWidth(healthText),
				Math.max(tr.getWidth(infoText), MIN_WIDTH));
		width = contentWidth + WidgetRenderer.PAD_LEFT + WidgetRenderer.PAD_RIGHT;
		height = WidgetRenderer.PAD_Y + tr.fontHeight + 3 + 4 + 3 + tr.fontHeight + WidgetRenderer.PAD_Y;
	}

	@Override
	public void draw(WidgetCanvas canvas) {
		canvas.panel(width, height, 6, true);
		int x = WidgetRenderer.PAD_LEFT;
		int y = WidgetRenderer.PAD_Y;
		canvas.text(nameText, x, y, WidgetRenderer.TEXT);
		canvas.text(healthText, width - WidgetRenderer.PAD_RIGHT - canvas.width(healthText), y, barColor);
		int barY = y + canvas.fontHeight() + 3;
		canvas.bar(x, barY, width - WidgetRenderer.PAD_LEFT - WidgetRenderer.PAD_RIGHT, 4, barAnim, barColor,
				WidgetRenderer.TRACK);
		canvas.text(infoText, x, barY + 4 + 3, WidgetRenderer.TEXT_DIM);
	}
}
