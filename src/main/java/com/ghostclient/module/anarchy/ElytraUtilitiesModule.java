package com.ghostclient.module.anarchy;

import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.module.combat.CombatHelper;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;

/**
 * Elytra helpers: swaps an elytra into the chest slot while falling, and optionally
 * uses firework rockets while gliding. All actions are local inventory or item uses.
 */
public final class ElytraUtilitiesModule extends Module {
	private static final int CHEST_SCREEN_SLOT = 6;

	private final BoolSetting autoEquip = addSetting(
			new BoolSetting("auto_equip", "Auto Equip", true));
	private final NumberSetting minFall = addSetting(
			new NumberSetting("min_fall", "Min Fall Distance", 4.0, 2.0, 12.0, 1.0));
	private final BoolSetting autoFirework = addSetting(
			new BoolSetting("auto_firework", "Auto Firework", false));
	private final NumberSetting fireworkDelay = addSetting(
			new NumberSetting("firework_delay", "Firework Delay (ticks)", 20.0, 10.0, 80.0, 5.0));
	private final NumberSetting delay = addSetting(
			new NumberSetting("delay", "Swap Delay (ticks)", 3.0, 1.0, 10.0, 1.0));

	private int cooldown;
	private long nextFireworkNanos;

	public ElytraUtilitiesModule() {
		super("elytra_utilities", "Elytra Utilities",
				"Equips an elytra while falling and can boost with firework rockets.",
				Category.ANARCHY, Keybind.NONE);
	}

	@Override
	protected void onEnabled() {
		reset();
	}

	@Override
	protected void onDisabled() {
		reset();
	}

	@Override
	public void onWorldChange(ClientWorld world) {
		reset();
	}

	private void reset() {
		cooldown = 0;
		nextFireworkNanos = 0L;
		AnarchyInventory.reset();
	}

	@Override
	public void onTick(MinecraftClient client) {
		if (cooldown > 0) {
			cooldown--;
			return;
		}
		if (!AnarchyInventory.canUse(client)) {
			return;
		}
		ClientPlayerEntity player = client.player;
		if (player == null) {
			return;
		}
		if (autoEquip.getValue() && shouldEquip(client, player) && equipElytra(client, player)) {
			cooldown = (int) Math.round(delay.getValue());
			return;
		}
		if (autoFirework.getValue()) {
			tryFirework(client, player);
		}
	}

	private boolean shouldEquip(MinecraftClient client, ClientPlayerEntity player) {
		if (player.isOnGround() || player.isGliding() || player.isTouchingWater() || player.isClimbing()
				|| player.hasVehicle()) {
			return false;
		}
		if (player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA)) {
			return false;
		}
		if (player.isUsingItem()) {
			return false;
		}
		if (player.fallDistance >= minFall.getValue()) {
			return true;
		}
		return player.getVelocity().y < -0.75;
	}

	private boolean equipElytra(MinecraftClient client, ClientPlayerEntity player) {
		int index = AnarchyInventory.findItem(player.getInventory(), Items.ELYTRA, 0, 36);
		if (index < 0) {
			return false;
		}
		return AnarchyInventory.swapWithArmor(client, player, index, CHEST_SCREEN_SLOT);
	}

	private void tryFirework(MinecraftClient client, ClientPlayerEntity player) {
		if (!player.isGliding() || player.isOnGround() || player.isTouchingWater()) {
			return;
		}
		long now = System.nanoTime();
		if (now < nextFireworkNanos) {
			return;
		}
		double horizontal = Math.sqrt(player.getVelocity().x * player.getVelocity().x
				+ player.getVelocity().z * player.getVelocity().z);
		// Only boost when the glide is slow, so rockets are not wasted at full speed.
		if (horizontal > 1.15) {
			return;
		}
		Hand hand = CombatHelper.selectItem(player, stack -> stack.isOf(Items.FIREWORK_ROCKET));
		if (hand == null) {
			return;
		}
		ActionResult result = client.interactionManager.interactItem(player, hand);
		if (result.isAccepted()) {
			player.swingHand(hand);
		}
		// Keep the configured pace even when the use is not accepted, so no packet spam occurs.
		nextFireworkNanos = now + (long) (fireworkDelay.getValue() * 50_000_000.0);
	}
}
