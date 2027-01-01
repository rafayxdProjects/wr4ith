package com.ghostclient.mixin;

import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Gives FastUse access to the local item use counter. */
@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
	@Accessor("itemUseTimeLeft")
	void ghostclient$setItemUseTimeLeft(int value);
}
