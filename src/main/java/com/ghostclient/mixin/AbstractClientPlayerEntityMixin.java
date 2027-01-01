package com.ghostclient.mixin;

import com.ghostclient.GhostClient;
import com.ghostclient.module.Module;
import com.ghostclient.module.fun.CustomCapeModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.AssetInfo;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Replaces only the local player's cape texture while CustomCape is enabled. */
@Mixin(AbstractClientPlayerEntity.class)
public abstract class AbstractClientPlayerEntityMixin {
	@Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
	private void ghostclient$customCape(CallbackInfoReturnable<SkinTextures> cir) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client == null || client.player == null || (Object) this != client.player) {
			return;
		}
		GhostClient ghost = GhostClient.get();
		if (ghost == null || ghost.getModuleManager() == null) {
			return;
		}
		Module module = ghost.getModuleManager().getById("custom_cape");
		if (!(module instanceof CustomCapeModule cape) || !cape.isEnabled()) {
			return;
		}
		Identifier texture = cape.capeTexture();
		SkinTextures skin = cir.getReturnValue();
		if (texture == null || skin == null) {
			return;
		}
		cir.setReturnValue(new SkinTextures(skin.body(), new AssetInfo.TextureAssetInfo(texture), skin.elytra(),
				skin.model(), skin.secure()));
	}
}
