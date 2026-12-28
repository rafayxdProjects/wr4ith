package com.ghostclient.module.combat;

import com.ghostclient.GhostClient;
import com.ghostclient.combat.CombatManager;
import com.ghostclient.event.Render2DEvent;
import com.ghostclient.gui.GuiTheme;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.Window;
import net.minecraft.entity.LivingEntity;

/**
 * Shows the shared combat target: name, health, absorption, distance and armor.
 */
public final class CombatTargetHudModule extends Module {
	private final BoolSetting healthBar = addSetting(
			new BoolSetting("health_bar", "Health Bar", true));
	private final BoolSetting distance = addSetting(
			new BoolSetting("distance", "Show Distance", true));
	private final BoolSetting armor = addSetting(
			new BoolSetting("armor", "Show Armor", true));

	public CombatTargetHudModule() {
		super("combat_target_hud", "Combat Target HUD",
				"Shows the current combat target with health, distance and armor.",
				Category.COMBAT, Keybind.NONE);
	}

	@Override
	public void onRender2D(Render2DEvent event) {
		MinecraftClient client = MinecraftClient.getInstance();
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null) {
			return;
		}
		CombatManager combat = GhostClient.get() == null ? null : GhostClient.get().getCombatManager();
		LivingEntity target = combat == null ? null : combat.getCurrentTarget();
		if (target == null || !target.isAlive() || target.isRemoved()) {
			return;
		}

		Window window = client.getWindow();
		TextRenderer tr = client.textRenderer;
		DrawContext context = event.context();
		int width = 168;
		int height = 46;
		int x = Math.max(4, (window.getScaledWidth() - width) / 2);
		int y = Math.max(4, window.getScaledHeight() - 96);
		GuiTheme.roundedBox(context, x, y, width, height, 6,
				GuiTheme.alpha(GuiTheme.PANEL_BG, 0.88F), GuiTheme.alpha(GuiTheme.PANEL_BORDER, 0.9F));

		String name = tr.trimToWidth(target.getName().getString(), width - 16);
		context.drawText(tr, name, x + 8, y + 6, GuiTheme.ACCENT, false);

		float maxHealth = Math.max(1.0F, target.getMaxHealth());
		float health = target.getHealth();
		float absorption = target.getAbsorptionAmount();
		String healthText = String.format(Locale.ROOT, "%.1f", health);
		if (absorption > 0.0F) {
			healthText += String.format(Locale.ROOT, " +%.1f", absorption);
		}
		context.drawText(tr, healthText, x + width - 8 - tr.getWidth(healthText), y + 6, GuiTheme.TEXT, false);

		if (healthBar.getValue()) {
			int barX = x + 8;
			int barY = y + 19;
			int barWidth = width - 16;
			float fraction = Math.max(0.0F, Math.min(1.0F, (health + absorption) / maxHealth));
			context.fill(barX, barY, barX + barWidth, barY + 4, 0xC80E0F11);
			int filled = Math.round(barWidth * fraction);
			if (filled > 0) {
				context.fill(barX, barY, barX + filled, barY + 4, healthColor(fraction));
			}
		}

		StringBuilder info = new StringBuilder();
		if (distance.getValue()) {
			info.append(String.format(Locale.ROOT, "%.1fm", Math.sqrt(target.squaredDistanceTo(player))));
		}
		if (armor.getValue()) {
			if (info.length() > 0) {
				info.append("  ");
			}
			info.append("Armor ").append(target.getArmor());
		}
		if (info.length() > 0) {
			context.drawText(tr, info.toString(), x + 8, y + 29, GuiTheme.TEXT_DIM, false);
		}
	}

	private static int healthColor(float fraction) {
		if (fraction > 0.5F) {
			return GuiTheme.ONLINE;
		}
		if (fraction > 0.25F) {
			return 0xFFFFB347;
		}
		return GuiTheme.DANGER;
	}
}
