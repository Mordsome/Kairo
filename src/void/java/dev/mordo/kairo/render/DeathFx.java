package dev.mordo.kairo.render;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.core.VoidSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.renderer.MappableRingBuffer;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * Your death in Kairo Void: the last picture of the world holds for a moment, cracks in your colour and breaks into
 * shards that fall away from the death screen behind them. It's over before Minecraft lets you press Respawn (it waits
 * a second), and the death screen works as always underneath. With Fewer flashes or Reduce motion the picture fades.
 */
public final class DeathFx {
	/** Seconds the picture holds before it breaks, and how long one shard falls. */
	private static final float HOLD = 0.24f;
	private static final float FALL = 0.6f;
	private static final float LIFE = 1.25f;
	private static final int VERTICES = 13 * 8 * 6;

	private static boolean capture;
	private static long start;
	private static boolean sample;
	/** For the picture test: the shatter's age in seconds, or below 0 for the real one. */
	public static float testAge = -1;

	private static @Nullable GpuTexture texture;
	private static @Nullable GpuTextureView view;
	private static int width;
	private static int height;
	private static @Nullable MappableRingBuffer config;
	private static boolean failed;

	private DeathFx() {
	}

	/** The death screen is opening. */
	public static void died() {
		if (!failed && Visuals.on() && VoidSettings.INSTANCE.deathShatter.isOn()) {
			capture = true;
			sample = false;
		}
	}

	/** Try it: the parts that are on (all of them if none is) over the world as it is now. */
	public static void sample() {
		VoidSettings s = VoidSettings.INSTANCE;
		boolean all = !s.deathShatter.isOn() && !s.respawnBeam.isOn();
		if (all || s.deathShatter.isOn()) {
			capture = !failed;
			sample = true;
		}
		var player = Minecraft.getInstance().player;
		if (player != null && (all || s.respawnBeam.isOn())) {
			VoidActionFx.WORLD.events.beam(player.position(), s.deathShatter.isOn() || all ? 1.1f : 0);
		}
	}

	private static boolean dead;
	private static int aliveFor;

	/** Every tick: notices when you come back after a death, once the world is there again. */
	public static void tick(Minecraft mc) {
		if (mc.player == null || mc.level == null) {
			return;
		}
		if (mc.player.isDeadOrDying()) {
			dead = true;
			aliveFor = 0;
		} else if (dead && !(mc.gui.screen() instanceof DeathScreen) && ++aliveFor > 3 && mc.gui.screen() == null) {
			dead = false;
			if (Visuals.on() && VoidSettings.INSTANCE.respawnBeam.isOn()) {
				VoidActionFx.WORLD.events.beam(mc.player.position(), 0.1f);
			}
		}
	}

	private static boolean playing() {
		return start != 0 && (testAge >= 0 || (System.nanoTime() - start) / 1e9f < LIFE);
	}

	/** After the world and its effects, before the GUI: keeps the picture when you've just died. */
	public static void afterWorld() {
		if (!capture) {
			return;
		}
		capture = false;
		try {
			RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
			if (main.getColorTextureView() == null) {
				return;
			}
			target(main.width, main.height);
			CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
			try (RenderPass pass = encoder.createRenderPass(() -> "Kairo last picture", view, Optional.empty())) {
				pass.setPipeline(RenderSystem.getCompiledPipeline(KairoPipelines.FX_COPY));
				RenderSystem.bindDefaultUniforms(pass);
				pass.setUniform("InSampler", main.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
				pass.draw(3, 1, 0, 0);
			}
			start = System.nanoTime();
		} catch (RuntimeException e) {
			fail(e);
		}
	}

	/** Over everything, the GUI too: the shards. */
	public static void afterGui() {
		if (start == 0) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (!playing() || failed || !sample && !(mc.gui.screen() instanceof DeathScreen)) {
			stop();
			return;
		}
		RenderTarget main = mc.gameRenderer.mainRenderTarget();
		if (main.width != width || main.height != height || main.getColorTextureView() == null) {
			stop(); // the window changed size
			return;
		}
		try {
			float age = testAge >= 0 ? testAge : (System.nanoTime() - start) / 1e9f;
			boolean fade = VoidComfort.calm() || VoidComfort.still();
			int color = VoidColors.color(VoidSettings.INSTANCE.deathColor.get(), 0.3f, 0);
			GpuBuffer buffer = config.currentBuffer();
			try (GpuBufferSlice.MappedView mapped = buffer.map(false, true)) {
				Std140Builder b = Std140Builder.intoBuffer(mapped.data());
				b.putVec4(age, (float) width / height, HOLD, FALL);
				b.putVec4(((color >> 16) & 0xFF) / 255f, ((color >> 8) & 0xFF) / 255f, (color & 0xFF) / 255f, fade ? 1 : 0);
			}
			GpuSampler linear = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
			CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
			try (RenderPass pass = encoder.createRenderPass(() -> "Kairo shatter", main.getColorTextureView(), Optional.empty())) {
				pass.setPipeline(RenderSystem.getCompiledPipeline(VoidPipelines.SHATTER));
				RenderSystem.bindDefaultUniforms(pass);
				pass.setUniform("InSampler", view, linear);
				pass.setUniform("ShatterConfig", buffer);
				pass.draw(VERTICES, 1, 0, 0);
			}
			config.rotate();
		} catch (RuntimeException e) {
			fail(e);
		}
	}

	private static void fail(RuntimeException e) {
		failed = true;
		stop();
		Kairo.LOGGER.error("The death shatter failed and is turned off for this session", e);
	}

	/** Done: the picture isn't kept around. */
	private static void stop() {
		start = 0;
		if (view != null) {
			view.close();
			texture.close();
			view = null;
			texture = null;
		}
	}

	private static void target(int w, int h) {
		stop();
		width = w;
		height = h;
		GpuDevice device = RenderSystem.getDevice();
		texture = device.createTexture("Kairo last picture", GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING,
			GpuFormat.RGBA8_UNORM, w, h, 1, 1);
		view = device.createTextureView(texture);
		if (config == null) {
			config = new MappableRingBuffer(() -> "Kairo shatter", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE, 32);
		}
	}
}
