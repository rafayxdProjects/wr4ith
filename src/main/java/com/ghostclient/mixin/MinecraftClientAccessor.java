package com.ghostclient.mixin;

import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Gives FastPlace access to the local item use cooldown. */
@Mixin(MinecraftClient.class)
public interface MinecraftClientAccessor {
	@Accessor("itemUseCooldown")
	int ghostclient$getItemUseCooldown();

	@Accessor("itemUseCooldown")
	void ghostclient$setItemUseCooldown(int value);
}
