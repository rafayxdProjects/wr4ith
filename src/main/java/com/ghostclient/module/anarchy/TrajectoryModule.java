package com.ghostclient.module.anarchy;

import com.ghostclient.event.Render2DEvent;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.render.EspColors;
import com.ghostclient.render.EspRenderer;
import com.ghostclient.render.RenderMatrices;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.ModeSetting;
import com.ghostclient.setting.NumberSetting;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

/**
 * Draws a predicted flight path for the item in your hand and for nearby projectiles.
 * The prediction uses simple block collision checks and vanilla gravity and drag values.
 */
public final class TrajectoryModule extends Module {
	private static final Vector3f POINT = new Vector3f();

	private final BoolSetting heldItem = addSetting(
			new BoolSetting("held_item", "Held Item", true));
	private final BoolSetting projectiles = addSetting(
			new BoolSetting("projectiles", "Other Projectiles", true));
	private final BoolSetting impact = addSetting(
			new BoolSetting("impact", "Mark Impact", true));
	private final NumberSetting range = addSetting(
			new NumberSetting("range", "Projectile Range", 48.0, 16.0, 96.0, 8.0));
	private final NumberSetting ticks = addSetting(
			new NumberSetting("ticks", "Max Ticks", 60.0, 20.0, 100.0, 5.0));
	private final ModeSetting color = addSetting(
			new ModeSetting("color", "Color", "Cyan", EspColors.PRESETS));

	public TrajectoryModule() {
		super("trajectory", "Trajectory",
				"Draws the predicted path of your held projectile and nearby projectiles.",
				Category.ANARCHY, Keybind.NONE);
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
		int argb = EspColors.resolve(color.getValue(), 0xFF4FE3FF);
		int lineColor = EspRenderer.withAlpha(argb, 0.85F);
		int maxTicks = (int) Math.round(ticks.getValue());
		boolean markImpact = impact.getValue();

		if (heldItem.getValue()) {
			drawHeld(context, world, player, argb, lineColor, maxTicks, markImpact);
		}
		if (projectiles.getValue()) {
			double maxRangeSq = range.getValue() * range.getValue();
			for (Entity entity : world.getEntities()) {
				if (!(entity instanceof ProjectileEntity projectile) || projectile.isRemoved()) {
					continue;
				}
				if (projectile.squaredDistanceTo(player) > maxRangeSq) {
					continue;
				}
				Vec3d velocity = projectile.getVelocity();
				if (velocity.lengthSquared() < 1e-5) {
					continue;
				}
				simulate(context, world, new Vec3d(projectile.getX(), projectile.getY(), projectile.getZ()), velocity, 0.99,
						0.03, maxTicks, lineColor, -1, markImpact);
			}
		}
	}

	private void drawHeld(DrawContext context, ClientWorld world, ClientPlayerEntity player, int argb, int lineColor,
			int maxTicks, boolean markImpact) {
		ItemStack stack = player.getMainHandStack();
		if (stack.isEmpty()) {
			return;
		}
		Item item = stack.getItem();
		double speed;
		double gravity;
		double drag;
		int trailColor = lineColor;
		if (item == Items.BOW) {
			speed = 3.0;
			gravity = 0.05;
		} else if (item == Items.CROSSBOW) {
			speed = 3.15;
			gravity = 0.05;
		} else if (item == Items.TRIDENT) {
			speed = 2.5;
			gravity = 0.05;
		} else if (item == Items.SPLASH_POTION || item == Items.LINGERING_POTION) {
			speed = 0.6;
			gravity = 0.05;
		} else if (item == Items.ENDER_PEARL || item == Items.SNOWBALL || item == Items.EGG
				|| item == Items.EXPERIENCE_BOTTLE) {
			speed = 1.5;
			gravity = 0.03;
		} else {
			return;
		}
		drag = 0.99;
		Vec3d velocity = player.getRotationVec(1.0F).multiply(speed);
		simulate(context, world, player.getEyePos(), velocity, drag, gravity, maxTicks, trailColor, argb, markImpact);
	}

	private void simulate(DrawContext context, ClientWorld world, Vec3d start, Vec3d velocity, double drag,
			double gravity, int maxTicks, int lineColor, int impactColor, boolean markImpact) {
		Vec3d position = start;
		Vec3d motion = velocity;
		boolean hasPrevious = false;
		int prevX = 0;
		int prevY = 0;
		int impactX = 0;
		int impactY = 0;
		boolean hit = false;
		for (int tick = 0; tick < maxTicks; tick++) {
			BlockPos blockPos = BlockPos.ofFloored(position);
			BlockState state = world.getBlockState(blockPos);
			if (!state.getCollisionShape(world, blockPos).isEmpty()) {
				hit = true;
				break;
			}
			if (RenderMatrices.project(position.x, position.y, position.z, POINT)) {
				int px = Math.round(POINT.x);
				int py = Math.round(POINT.y);
				if (hasPrevious) {
					EspRenderer.drawLine(context, prevX, prevY, px, py, lineColor);
				}
				prevX = px;
				prevY = py;
				impactX = px;
				impactY = py;
				hasPrevious = true;
			} else {
				hasPrevious = false;
			}
			motion = motion.multiply(drag);
			motion = motion.add(0.0, -gravity, 0.0);
			position = position.add(motion);
			if (position.y < world.getBottomY() - 8) {
				hit = true;
				break;
			}
		}
		if (markImpact && hit && hasPrevious) {
			int size = 3;
			int color = impactColor == -1 ? lineColor : impactColor;
			context.fill(impactX - size, impactY, impactX + size + 1, impactY + 1, color);
			context.fill(impactX, impactY - size, impactX + 1, impactY + size + 1, color);
		}
	}
}
