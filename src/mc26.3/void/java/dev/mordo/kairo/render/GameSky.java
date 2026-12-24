package dev.mordo.kairo.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;

/** Minecraft's own sky, drawn into a picture (for the sky preview). */
final class GameSky implements AutoCloseable {
	private final SkyRenderer sky;
	private final RenderTarget target;

	GameSky(Minecraft mc, RenderTarget target) {
		this.target = target;
		sky = new SkyRenderer(mc.getTextureManager(), mc.getAtlasManager(), target);
	}

	/** Draws over {@code target} with the current projection and model view. */
	void render(SkyRenderState state, GpuBufferSlice fog) {
		sky.render(fog, state);
	}

	/** No dark half below the horizon. */
	static void clearBelow(SkyRenderState state) {
		state.shouldRenderDarkDisc = false;
	}

	@Override
	public void close() {
		sky.close();
	}
}
