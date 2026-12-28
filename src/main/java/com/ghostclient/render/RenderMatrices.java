package com.ghostclient.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Window;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Holds the world view and projection matrices captured at the start of each world render.
 * World-space points are transformed relative to the camera, then projected to GUI pixels.
 */
public final class RenderMatrices {
	private static final Matrix4f VIEW = new Matrix4f();
	private static final Matrix4f PROJECTION = new Matrix4f();
	private static final Vector4f SCRATCH = new Vector4f();
	private static volatile boolean ready;
	private static double cameraX;
	private static double cameraY;
	private static double cameraZ;

	private RenderMatrices() {
	}

	public static void update(Matrix4f viewMatrix, Matrix4f projectionMatrix, Vec3d cameraPos) {
		VIEW.set(viewMatrix);
		PROJECTION.set(projectionMatrix);
		cameraX = cameraPos.x;
		cameraY = cameraPos.y;
		cameraZ = cameraPos.z;
		ready = true;
	}

	public static void invalidate() {
		ready = false;
	}

	public static boolean isReady() {
		return ready;
	}

	/**
	 * Projects a world position into scaled GUI coordinates.
	 * Returns false when the point is behind the camera or outside the depth range.
	 */
	public static boolean project(double x, double y, double z, Vector3f out) {
		if (!ready) {
			return false;
		}

		Vector4f v = SCRATCH;
		v.set((float) (x - cameraX), (float) (y - cameraY), (float) (z - cameraZ), 1.0F);
		VIEW.transform(v);
		PROJECTION.transform(v);

		if (v.w <= 0.0001F) {
			return false;
		}

		float ndcX = v.x / v.w;
		float ndcY = v.y / v.w;
		float ndcZ = v.z / v.w;
		if (ndcZ < -1.0F || ndcZ > 1.0F) {
			return false;
		}

		Window window = MinecraftClient.getInstance().getWindow();
		out.x = (ndcX * 0.5F + 0.5F) * window.getScaledWidth();
		out.y = (1.0F - (ndcY * 0.5F + 0.5F)) * window.getScaledHeight();
		out.z = ndcZ;
		return true;
	}
}
