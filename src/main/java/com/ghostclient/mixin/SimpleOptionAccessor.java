package com.ghostclient.mixin;

import net.minecraft.client.option.SimpleOption;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Gives Fullbright the raw option value. The normal setter validates and clamps gamma
 * to 0..1, so the module writes the stored value directly and restores it when disabled.
 */
@Mixin(SimpleOption.class)
public interface SimpleOptionAccessor {
	@Accessor("value")
	Object ghostclient$getRawValue();

	@Accessor("value")
	void ghostclient$setRawValue(Object value);
}
