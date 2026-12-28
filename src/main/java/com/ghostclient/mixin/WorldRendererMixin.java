package com.ghostclient.mixin;

import com.ghostclient.render.RenderMatrices;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.memory.ObjectAllocator;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {
	/**
	 * Captures the exact view and projection matrices used for this frame's world render.
	 * The view matrix contains camera rotation only; coordinates are camera-relative.
	 */
	@Inject(method = "render", at = @At("HEAD"))
	private void ghostclient$captureMatrices(
			ObjectAllocator allocator,
			RenderTickCounter tickCounter,
			boolean renderBlockOutline,
			Camera camera,
			Matrix4f viewMatrix,
			Matrix4f projectionMatrix,
			Matrix4f cullProjectionMatrix,
			GpuBufferSlice fogBuffer,
			Vector4f fogColor,
			boolean renderSky,
			CallbackInfo ci
	) {
		RenderMatrices.update(viewMatrix, projectionMatrix, camera.getCameraPos());
	}
}
