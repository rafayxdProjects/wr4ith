package com.ghostclient.module.combat;

import com.ghostclient.GhostClient;
import com.ghostclient.event.Render2DEvent;
import com.ghostclient.gui.GuiTheme;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.setting.BoolSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.Window;

/**
 * Counts the Totems of Undying in your inventory and shows a small overlay.
 */
public final class TotemCounterModule extends Module {
	private final BoolSetting overlay = addSetting(
			new BoolSetting("overlay", "Show Overlay", true));

	public TotemCounterModule() {
		super("totem_counter", "Totem Counter",
				"Counts the Totems of Undying in your inventory and offhand.",
				Category.COMBAT, Keybind.NONE);
	}

	@Override
	public void onRender2D(Render2DEvent event) {
		if (!overlay.getValue()) {
			return;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null) {
			return;
		}
		int totems = CombatHelper.countTotems(player.getInventory());
		Window window = client.getWindow();
		TextRenderer tr = client.textRenderer;
		DrawContext context = event.context();
		int width = 84;
		int height = 24;
		int x = Math.max(4, window.getScaledWidth() - width - 8);
		int y = 8;
		// Move below the Combat Statistics overlay when both are visible.
		GhostClient ghost = GhostClient.get();
		if (ghost != null && ghost.getModuleManager() != null) {
			Module statistics = ghost.getModuleManager().getById("combat_statistics");
			if (statistics != null && statistics.isEnabled()) {
				y = 76;
			}
		}
		GuiTheme.roundedBox(context, x, y, width, height, 6,
				GuiTheme.alpha(GuiTheme.PANEL_BG, 0.88F), GuiTheme.alpha(GuiTheme.PANEL_BORDER, 0.9F));
		context.drawText(tr, "Totems", x + 8, y + 8, GuiTheme.TEXT_DIM, false);
		String count = String.valueOf(totems);
		context.drawText(tr, count, x + width - 8 - tr.getWidth(count), y + 8,
				totems > 0 ? GuiTheme.ONLINE : GuiTheme.DANGER, false);
	}
}
