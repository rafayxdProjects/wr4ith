package com.ghostclient.widgets.widget;

import com.ghostclient.GhostClient;
import com.ghostclient.module.Module;
import com.ghostclient.module.ModuleManager;
import com.ghostclient.widgets.Widget;
import com.ghostclient.widgets.WidgetCanvas;
import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;
import com.ghostclient.widgets.WidgetRenderer;
import net.minecraft.client.font.TextRenderer;

/** One-line summary of enabled combat modules. */
public final class CombatStatusWidget extends Widget {
	private static final String[][] FEATURES = {
			{"auto_crystal", "Crystal"}, {"auto_anchor", "Anchor"}, {"bed_aura", "Bed"},
			{"surround", "Surround"}, {"self_trap", "Trap"}, {"auto_trap", "Auto Trap"},
			{"burrow", "Burrow"}, {"anti_surround", "Anti"}, {"kill_aura", "Aura"},
			{"triggerbot", "Trigger"}, {"auto_totem", "Totem"}
	};
	private static final int MAX_VALUE_WIDTH = 140;

	private String value = "Idle";
	private boolean active;

	public CombatStatusWidget() {
		super("combat_status", "Combat Status", "Shows which combat modules are active.",
				WidgetCategory.COMBAT, 0.988, 0.654, 1.0F, true);
	}

	@Override
	public void update(WidgetContext ctx) {
		TextRenderer tr = ctx.textRenderer();
		StringBuilder builder = new StringBuilder();
		GhostClient ghost = GhostClient.get();
		ModuleManager modules = ghost == null ? null : ghost.getModuleManager();
		if (modules != null) {
			for (String[] feature : FEATURES) {
				Module module = modules.getById(feature[0]);
				if (module != null && module.isEnabled()) {
					if (builder.length() > 0) {
						builder.append(", ");
					}
					builder.append(feature[1]);
				}
			}
		}
		active = builder.length() > 0;
		value = active ? WidgetRenderer.trim(tr, builder.toString(), MAX_VALUE_WIDTH) : "Idle";
		int contentWidth = Math.max(tr.getWidth("Combat"), tr.getWidth(value));
		width = contentWidth + WidgetRenderer.PAD_LEFT + WidgetRenderer.PAD_RIGHT;
		height = WidgetRenderer.PAD_Y + tr.fontHeight + 2 + tr.fontHeight + WidgetRenderer.PAD_Y;
		present = true;
	}

	@Override
	public void draw(WidgetCanvas canvas) {
		canvas.panel(width, height, 6, true);
		int y = WidgetRenderer.PAD_Y;
		canvas.text("Combat", WidgetRenderer.PAD_LEFT, y, WidgetRenderer.TEXT_DIM);
		canvas.text(value, WidgetRenderer.PAD_LEFT, y + canvas.fontHeight() + 2,
				active ? canvas.accent() : WidgetRenderer.TEXT_MUTED);
	}
}
