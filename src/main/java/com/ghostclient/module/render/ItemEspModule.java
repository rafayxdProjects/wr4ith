package com.ghostclient.module.render;

import com.ghostclient.event.Render2DEvent;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.render.EspRenderer;
import com.ghostclient.render.RenderMatrices;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.ModeSetting;
import com.ghostclient.setting.NumberSetting;
import com.ghostclient.setting.StringSetting;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;

public final class ItemEspModule extends Module {
	private static final int COLOR = 0xFF7FE3FF;

	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Range", 32.0, 8.0, 96.0, 4.0));
	private final BoolSetting showNames = addSetting(
			new BoolSetting("names", "Show Item Names", true));
	private final ModeSetting filterMode = addSetting(
			new ModeSetting("filter_mode", "Filter Mode", "All", "All", "Whitelist", "Blacklist"));
	private final StringSetting filter = addSetting(
			new StringSetting("filter", "Item Filter", "", 160));
	private final BoolSetting showDistance = addSetting(
			new BoolSetting("distance", "Show Distance", true));
	private final BoolSetting fill = addSetting(
			new BoolSetting("fill", "Fill Boxes", false));

	public ItemEspModule() {
		super("item_esp", "Item ESP", "Highlights dropped items with optional name filtering.", Category.RENDER, Keybind.NONE);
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
		boolean names = showNames.getValue();
		boolean distance = showDistance.getValue();
		boolean drawFill = fill.getValue();
		String mode = filterMode.getValue();
		String[] tokens = parseFilter(filter.getValue());

		for (Entity entity : world.getEntities()) {
			if (!(entity instanceof ItemEntity item) || item.isRemoved()) {
				continue;
			}
			ItemStack stack = item.getStack();
			if (stack.isEmpty()) {
				continue;
			}
			if (!matchesFilter(stack, mode, tokens)) {
				continue;
			}
			double distanceSq = item.squaredDistanceTo(player);
			if (distanceSq > maxRangeSq) {
				continue;
			}

			Box box = EspRenderer.interpolatedBox(item, tickProgress);
			String label = null;
			if (names || distance) {
				StringBuilder builder = new StringBuilder();
				if (names) {
					builder.append(stack.getName().getString());
					if (stack.getCount() > 1) {
						builder.append(" x").append(stack.getCount());
					}
				}
				if (distance) {
					if (builder.length() > 0) {
						builder.append(' ');
					}
					builder.append(String.format(Locale.ROOT, "%.1f", Math.sqrt(distanceSq))).append('m');
				}
				label = builder.toString();
			}
			EspRenderer.drawBox(context, box, COLOR, drawFill, label, -1.0F);
		}
	}

	private static String[] parseFilter(String value) {
		String trimmed = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
		if (trimmed.isEmpty()) {
			return new String[0];
		}
		String[] raw = trimmed.split(",");
		int count = 0;
		String[] cleaned = new String[raw.length];
		for (String part : raw) {
			String token = part.trim();
			if (!token.isEmpty()) {
				cleaned[count++] = token;
			}
		}
		String[] result = new String[count];
		System.arraycopy(cleaned, 0, result, 0, count);
		return result;
	}

	private static boolean matchesFilter(ItemStack stack, String mode, String[] tokens) {
		if ("All".equals(mode) || tokens.length == 0) {
			return true;
		}
		Identifier id = Registries.ITEM.getId(stack.getItem());
		String fullId = id.toString().toLowerCase(Locale.ROOT);
		String path = id.getPath().toLowerCase(Locale.ROOT);
		String displayName = stack.getName().getString().toLowerCase(Locale.ROOT);
		boolean listed = false;
		for (String token : tokens) {
			if (path.equals(token) || fullId.equals(token) || displayName.contains(token)) {
				listed = true;
				break;
			}
		}
		return "Whitelist".equals(mode) == listed;
	}
}
