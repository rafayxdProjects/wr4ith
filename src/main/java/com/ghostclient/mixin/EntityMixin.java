package com.ghostclient.mixin;

import com.ghostclient.GhostClient;
import com.ghostclient.module.Module;
import com.ghostclient.module.combat.VelocityModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Applies the Velocity module scale to knockback that the server sends for the local player. */
@Mixin(Entity.class)
public abstract class EntityMixin {
	@ModifyVariable(method = "setVelocityClient(Lnet/minecraft/util/math/Vec3d;)V", at = @At("HEAD"), argsOnly = true)
	private Vec3d ghostclient$modifyKnockback(Vec3d velocity) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client == null || client.player == null || (Object) this != client.player || velocity == null) {
			return velocity;
		}
		GhostClient ghost = GhostClient.get();
		if (ghost == null || ghost.getModuleManager() == null) {
			return velocity;
		}
		Module module = ghost.getModuleManager().getById("velocity");
		if (module instanceof VelocityModule vel && vel.isEnabled()) {
			return vel.modifyKnockback(velocity);
		}
		return velocity;
	}
}
