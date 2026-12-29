package com.ghostclient.widgets.widget;

import com.ghostclient.widgets.Widget;
import com.ghostclient.widgets.WidgetCanvas;
import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;
import com.ghostclient.widgets.WidgetRenderer;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;

/** Four armor pieces with item icons and remaining durability. */
public final class ArmorStatusWidget extends Widget {
	private static final EquipmentSlot[] SLOTS = {
			EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
	};
	private static final int COLUMN = 22;
	private static final int ICON = 16;

	private final ItemStack[] stacks = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
	private final int[] percents = {-1, -1, -1, -1};

	public ArmorStatusWidget() {
		super("armor_status", "Armor Status", "Shows your armor pieces and durability.",
				WidgetCategory.PLAYER, 0.012, 0.587, 1.0F, true);
	}

	@Override
	public void update(WidgetContext ctx) {
		ClientPlayerEntity player = ctx.player();
		for (int i = 0; i < SLOTS.length; i++) {
			ItemStack stack = player == null ? ItemStack.EMPTY : player.getEquippedStack(SLOTS[i]);
			stacks[i] = stack;
			if (stack.isEmpty()) {
				percents[i] = -1;
			} else if (stack.isDamageable() && stack.getMaxDamage() > 0) {
				int remaining = Math.max(0, stack.getMaxDamage() - stack.getDamage());
				percents[i] = Math.round(100.0F * remaining / stack.getMaxDamage());
			} else {
				percents[i] = -2;
			}
		}
		width = WidgetRenderer.PAD_LEFT + WidgetRenderer.PAD_RIGHT + COLUMN * SLOTS.length;
		height = WidgetRenderer.PAD_Y + ICON + 2 + ctx.textRenderer().fontHeight + WidgetRenderer.PAD_Y;
		present = true;
	}

	@Override
	public void draw(WidgetCanvas canvas) {
		canvas.panel(width, height, 6, true);
		int textY = WidgetRenderer.PAD_Y + ICON + 2;
		for (int i = 0; i < SLOTS.length; i++) {
			int columnX = WidgetRenderer.PAD_LEFT + i * COLUMN;
			if (stacks[i].isEmpty()) {
				canvas.rounded(columnX + 3, WidgetRenderer.PAD_Y, ICON, ICON, 3, 0x16FFFFFF);
				canvas.text("-", columnX + COLUMN / 2 - canvas.width("-") / 2, textY, WidgetRenderer.TEXT_MUTED);
				continue;
			}
			canvas.item(stacks[i], columnX + 3, WidgetRenderer.PAD_Y);
			if (percents[i] == -2) {
				continue;
			}
			int percent = Math.max(0, percents[i]);
			String text = percent + "%";
			int color = percent <= 20 ? WidgetRenderer.AMBER : WidgetRenderer.TEXT;
			canvas.text(text, columnX + COLUMN / 2 - canvas.width(text) / 2, textY, color);
		}
	}
}
