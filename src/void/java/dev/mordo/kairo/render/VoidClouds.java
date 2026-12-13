package dev.mordo.kairo.render;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.core.VoidSettings;
import dev.mordo.kairo.core.VoidSettings.CloudStyle;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import org.jspecify.annotations.Nullable;

/**
 * Cloud styles: Minecraft's own clouds (the same shapes, height, distance and setting), coloured by Kairo's shader.
 * Minecraft builds the cloud faces (or Sodium does, the same way); only the pipeline that colours them is swapped, so
 * clouds that are off stay off. A small map of which cells hold a cloud tells the shader where the outline runs.
 */
public final class VoidClouds {
	private static @Nullable GpuTexture map;
	private static @Nullable GpuTextureView mapView;
	private static long @Nullable [] mapCells;
	private static int mapWidth = 1;
	private static int mapHeight = 1;
	private static @Nullable MappableRingBuffer config;
	private static boolean ready;
	private static boolean failed;

	private VoidClouds() {
	}

	private static boolean wanted() {
		return !failed && Visuals.on() && VoidSettings.INSTANCE.cloudStyle.get() != CloudStyle.VANILLA;
	}

	/** Minecraft has placed its clouds for this frame: {@code cells} says which are there, the cell at the camera is (x, z). */
	public static void prepare(long[] cells, int width, int height, int cellX, int cellZ) {
		ready = false;
		if (!wanted()) {
			return;
		}
		try {
			if (cells != mapCells) {
				upload(cells, width, height);
			}
			if (config == null) {
				config = new MappableRingBuffer(() -> "Kairo clouds", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE, 16 * 3);
			} else {
				config.rotate();
			}
			VoidSettings s = VoidSettings.INSTANCE;
			int color = VoidColors.color(s.cloudColor.get(), 0.3f, 0);
			float time = (System.nanoTime() / 1_000_000L % 3_600_000L) / 1000f * (VoidComfort.still() ? 0.3f : 1);
			try (GpuBufferSlice.MappedView view = config.currentBuffer().map(false, true)) {
				Std140Builder b = Std140Builder.intoBuffer(view.data());
				b.putVec4(((color >> 16) & 0xFF) / 255f, ((color >> 8) & 0xFF) / 255f, (color & 0xFF) / 255f, s.cloudGlow.floatValue());
				b.putVec4(s.cloudStyle.get() == CloudStyle.NEON ? 1 : 0, s.cloudColor.get().ordinal(), time, 0);
				b.putVec4(Math.floorMod(cellX, mapWidth), Math.floorMod(cellZ, mapHeight), mapWidth, mapHeight);
			}
			ready = true;
		} catch (RuntimeException e) {
			failed = true;
			Kairo.LOGGER.error("Cloud styles failed and are turned off for this session", e);
		}
	}

	/** The pipeline to colour the clouds with: ours for the colour stages, {@code vanilla} for anything else. */
	public static RenderPipeline pipeline(RenderPipeline vanilla) {
		if (!ready || !wanted()) {
			return vanilla;
		}
		if (vanilla == RenderPipelines.CLOUDS) {
			return VoidPipelines.CLOUDS;
		}
		if (vanilla == RenderPipelines.FLAT_CLOUDS) {
			return VoidPipelines.FLAT_CLOUDS;
		}
		if (vanilla == RenderPipelines.OIT_CLOUDS.accumulatePipeline()) {
			return VoidPipelines.OIT_CLOUDS;
		}
		if (vanilla == RenderPipelines.OIT_FLAT_CLOUDS.accumulatePipeline()) {
			return VoidPipelines.OIT_FLAT_CLOUDS;
		}
		return vanilla;
	}

	/** Binds what our pipelines need on top of Minecraft's. */
	public static void bind(RenderPass pass, RenderPipeline pipeline) {
		if (pipeline == VoidPipelines.CLOUDS || pipeline == VoidPipelines.FLAT_CLOUDS || pipeline == VoidPipelines.OIT_CLOUDS
			|| pipeline == VoidPipelines.OIT_FLAT_CLOUDS) {
			pass.setUniform("CloudMap", mapView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
			pass.setUniform("KairoClouds", config.currentBuffer());
		}
	}

	private static void upload(long[] cells, int width, int height) {
		if (mapView != null) {
			mapView.close();
			map.close();
		}
		var device = RenderSystem.getDevice();
		map = device.createTexture("Kairo cloud map", GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, GpuFormat.RGBA8_UNORM,
			width, height, 1, 1);
		try (NativeImage image = new NativeImage(width, height, false)) {
			for (int z = 0; z < height; z++) {
				for (int x = 0; x < width; x++) {
					image.setPixel(x, z, cells[x + z * width] != 0 ? 0xFFFFFFFF : 0xFF000000);
				}
			}
			device.createCommandEncoder().writeToTexture(map, image);
		}
		mapView = device.createTextureView(map);
		mapCells = cells;
		mapWidth = width;
		mapHeight = height;
	}
}
