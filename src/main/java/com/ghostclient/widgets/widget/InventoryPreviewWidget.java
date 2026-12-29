package com.ghostclient.widgets.widget;

import com.ghostclient.widgets.Widget;
import com.ghostclient.widgets.WidgetCanvas;
import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;
import com.ghostclient.widgets.WidgetRenderer;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Key PvP item counts with item icons: crystals, obsidian, totems, gapples and pearls. */
public final class InventoryPreviewWidget extends Widget {
	private static final Item[] TRACKED = {
			Items.END_CRYSTAL, Items.OBSIDIAN, Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE, Items.ENDER_PEARL
	};
	private static final ItemStack[] ICONS = {
			new ItemStack(Items.END_CRYSTAL), new ItemStack(Items.OBSIDIAN), new ItemStack(Items.TOTEM_OF_UNDYING),
			new ItemStack(Items.GOLDEN_APPLE), new ItemStack(Items.ENDER_PEARL)
	};
	private static final int COLUMN = 22;
	private static final int ICON = 16;

	private final int[] counts = new int[TRACKED.length];

	public InventoryPreviewWidget() {
		super("inventory_preview", "Inventory Preview", "Shows counts of your key PvP items.",
				WidgetCategory.PLAYER, 0.012, 0.945, 1.0F, true);
	}

	@Override
	public void update(WidgetContext ctx) {
		for (int i = 0; i < counts.length; i++) {
			counts[i] = 0;
		}
		ClientPlayerEntity player = ctx.player();
		if (player != null) {
			for (ItemStack stack : player.getInventory().getMainStacks()) {
				add(stack);
			}
			add(player.getOffHandStack());
		}
		width = WidgetRenderer.PAD_LEFT + WidgetRenderer.PAD_RIGHT + COLUMN * TRACKED.length;
		height = WidgetRenderer.PAD_Y + ICON + WidgetRenderer.PAD_Y;
		present = true;
	}

	private void add(ItemStack stack) {
		if (stack.isEmpty()) {
			return;
		}
		Item item = stack.getItem();
		for (int i = 0; i < TRACKED.length; i++) {
			if (item == TRACKED[i] || (i == 3 && item == Items.ENCHANTED_GOLDEN_APPLE)) {
				counts[i] += stack.getCount();
				return;
			}
		}
	}

	@Override
	public void draw(WidgetCanvas canvas) {
		canvas.panel(width, height, 6, true);
		for (int i = 0; i < TRACKED.length; i++) {
			int columnX = WidgetRenderer.PAD_LEFT + i * COLUMN;
			int iconX = columnX + 3;
			int iconY = WidgetRenderer.PAD_Y;
			if (counts[i] > 0) {
				canvas.item(ICONS[i], iconX, iconY);
				String text = String.valueOf(counts[i]);
				canvas.text(text, iconX + ICON - canvas.width(text), iconY + ICON - canvas.fontHeight() + 1,
						WidgetRenderer.TEXT);
			} else {
				canvas.rounded(iconX, iconY, ICON, ICON, 3, 0x16FFFFFF);
				canvas.text("0", iconX + ICON / 2 - canvas.width("0") / 2, iconY + (ICON - canvas.fontHeight()) / 2,
						WidgetRenderer.TEXT_MUTED);
			}
		}
	}
}
