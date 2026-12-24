package dev.mordo.kairo.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import dev.mordo.kairo.port.Passes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import org.joml.Vector4f;

/** Minecraft's own sky, drawn into a picture (for the sky preview). */
final class GameSky implements AutoCloseable {
	private final SkyRenderer sky;
	private final RenderTarget target;

	GameSky(Minecraft mc, RenderTarget target) {
		this.target = target;
		sky = new SkyRenderer(mc.getTextureManager(), mc.getAtlasManager());
	}

	/** Draws over {@code target} with the current projection and model view. */
	void render(SkyRenderState state, GpuBufferSlice fog) {
		RenderSystem.setShaderFog(fog);
		sky.prepare(state);
		try (RenderPass pass = Passes.open(() -> "Kairo sky preview", target.getColorTextureView(), target.getDepthTextureView())) {
			RenderSystem.bindDefaultUniforms(pass);
			sky.render(state, pass, new Vector4f(state.skyColor, 1));
		}
	}

	/** No dark half below the horizon. */
	static void clearBelow(SkyRenderState state) {
		state.hasSkyOccluder = false;
	}

	@Override
	public void close() {
		sky.close();
	}
}
