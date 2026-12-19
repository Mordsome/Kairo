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
import dev.mordo.kairo.core.Edition;
import dev.mordo.kairo.core.VoidSettings;
import dev.mordo.kairo.gui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.FogType;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4fc;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * Kairo Void's sky and depth fog, drawn over the finished world just before your hand: at night a cosmic sky
 * (nebula clouds, a turning galaxy, a ringed planet, shooting stars) and aurora curtains; richer sunrises and
 * sunsets; and distant land fading into a sky-coloured haze. One screen pass that reads the world's depth to tell
 * sky from land and to know how far away each pixel is.
 */
public final class VoidSky {
	/** A copy of the picture and the settings buffer, for one place the sky draws into (the world, a preview). */
	static final class Targets {
		private final String name;
		private @Nullable GpuTexture copyTexture;
		private @Nullable GpuTextureView copyView;
		private @Nullable MappableRingBuffer config;
		private int width = -1;
		private int height = -1;

		Targets(String name) {
			this.name = name;
		}

		void ensure(int w, int h) {
			if (w == width && h == height && copyView != null) {
				return;
			}
			if (copyView != null) {
				copyView.close();
				copyTexture.close();
			}
			width = w;
			height = h;
			GpuDevice device = RenderSystem.getDevice();
			copyTexture = device.createTexture(name + " copy", GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING,
				GpuFormat.RGBA8_UNORM, w, h, 1, 1);
			copyView = device.createTextureView(copyTexture);
			if (config == null) {
				config = new MappableRingBuffer(() -> name, GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE, 64 + 16 * 25);
			}
		}

		void close() {
			if (copyView != null) {
				copyView.close();
				copyTexture.close();
				copyView = null;
				copyTexture = null;
			}
			if (config != null) {
				config.close();
				config = null;
			}
			width = height = -1;
		}
	}

	private static final Targets MAIN = new Targets("Kairo void sky");
	/** Solid things' depth this frame, from before the see-through ones (Improved Transparency only). */
	private static @Nullable GpuTexture solidTexture;
	private static @Nullable GpuTextureView solidView;
	private static boolean solidReady;
	private static boolean drewLast;
	private static boolean failed;
	private static final long START = System.nanoTime();
	/** A preview's own atmosphere while it draws (null: the one you picked), at full strength. */
	static VoidSettings.@Nullable Atmosphere previewAtmosphere;
	/** A preview playing Reactive sky's ripple and glow, and where it looks. */
	static boolean previewReact;
	static float previewYaw;
	/** Automated screenshots can pin the sky's own clock (seconds; negative = real time). */
	public static float testTime = -1;

	private VoidSky() {
	}

	private static boolean wanted(SkyRenderState sky, CameraRenderState camera) {
		if (!Visuals.on() || failed || camera.fogType != FogType.NONE) {
			return false;
		}
		VoidSettings s = VoidSettings.INSTANCE;
		boolean overworld = sky.skybox == DimensionType.Skybox.OVERWORLD;
		boolean skyFx = overworld && (s.cosmicSky.isOn() || s.aurora.isOn() || s.sunsets.isOn() || (s.customSky.isOn() && SkyImage.ready())
			|| s.moonStyle.get() != VoidSettings.MoonStyle.VANILLA || s.constellations.isOn() || SkyReact.active());
		return skyFx || s.depthFog.floatValue() > 0.001f || Atmospheres.current() != VoidSettings.Atmosphere.NONE;
	}

	/** Minecraft's own moon stays away: a moon style is drawn in its place. */
	public static boolean ownMoon() {
		return !failed && Visuals.on() && VoidSettings.INSTANCE.moonStyle.get() != VoidSettings.MoonStyle.VANILLA;
	}

	/**
	 * Improved Transparency: before the see-through things are drawn. Minecraft then writes "nothing here" into the depth
	 * wherever one of them is nearly invisible, and the sky would be painted over the ground there.
	 */
	public static void beforeOit() {
		if (!drewLast || failed) {
			return;
		}
		try {
			RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
			GpuTexture depth = main.getDepthTexture();
			if (depth == null) {
				return;
			}
			GpuDevice device = RenderSystem.getDevice();
			if (solidTexture == null || solidTexture.getWidth(0) != main.width || solidTexture.getHeight(0) != main.height) {
				if (solidView != null) {
					solidView.close();
					solidTexture.close();
				}
				solidTexture = device.createTexture("Kairo solid depth", GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
					depth.getFormat(), main.width, main.height, 1, 1);
				solidView = device.createTextureView(solidTexture);
			}
			device.createCommandEncoder().copyTextureToTexture(depth, solidTexture, 0, 0, 0, 0, 0, main.width, main.height);
			solidReady = true;
		} catch (RuntimeException e) {
			failed = true;
			Kairo.LOGGER.error("Void sky failed and is turned off for this session", e);
		}
	}

	/** Called after the world is drawn and before the hand. */
	public static void render(CameraRenderState camera, SkyRenderState sky) {
		drewLast = wanted(sky, camera);
		boolean solid = solidReady;
		solidReady = false;
		if (!drewLast) {
			return;
		}
		try {
			RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
			GpuTextureView mainView = main.getColorTextureView();
			GpuTextureView depthView = main.getDepthTextureView();
			if (mainView == null || depthView == null) {
				return;
			}
			draw(MAIN, mainView, depthView, solid ? solidView : depthView, main.width, main.height, camera, LevelProjection.of(camera), sky, false);
		} catch (RuntimeException e) {
			failed = true;
			Kairo.LOGGER.error("Void sky failed and is turned off for this session", e);
		}
	}

	/**
	 * The sky pass into any picture: {@code color} is read and drawn over, {@code depth} tells sky from land. The world
	 * uses the frame's projection; a preview its own camera ({@code preview}: it leaves the world's sky state alone).
	 */
	static void draw(Targets targets, GpuTextureView color, GpuTextureView depth, GpuTextureView solidDepth, int w, int h, CameraRenderState camera,
					 Matrix4f projection, SkyRenderState sky, boolean preview) {
		targets.ensure(w, h);
		CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
		GpuSampler linear = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
		GpuSampler nearest = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
		// The sky picture is fetched (and uploaded, if new) before any pass opens.
		GpuTextureView skyView = SkyImage.view();
		GpuSampler skySampler = SkyImage.sampler();
		copy(encoder, targets.copyView, color, linear);

		GpuBuffer buffer = targets.config.currentBuffer();
		try (GpuBufferSlice.MappedView view = buffer.map(false, true)) {
			write(Std140Builder.intoBuffer(view.data()), camera, projection, sky, (float) w / h, preview);
		}
		try (RenderPass pass = encoder.createRenderPass(() -> "Kairo void sky", color, Optional.empty())) {
			pass.setPipeline(RenderSystem.getCompiledPipeline(dev.mordo.kairo.render.VoidPipelines.VOID_SKY));
			RenderSystem.bindDefaultUniforms(pass);
			pass.setUniform("InSampler", targets.copyView, linear);
			pass.setUniform("DepthSampler", depth, nearest);
			pass.setUniform("SolidDepthSampler", solidDepth, nearest);
			pass.setUniform("SkyImage", skyView, skySampler);
			pass.setUniform("SkyConfig", buffer);
			pass.draw(3, 1, 0, 0);
		}
		targets.config.rotate();
	}

	private static void copy(CommandEncoder encoder, GpuTextureView copyView, GpuTextureView from, GpuSampler sampler) {
		try (RenderPass pass = encoder.createRenderPass(() -> "Kairo void sky copy", copyView, Optional.empty())) {
			pass.setPipeline(RenderSystem.getCompiledPipeline(KairoPipelines.FX_COPY));
			RenderSystem.bindDefaultUniforms(pass);
			pass.setUniform("InSampler", from, sampler);
			pass.draw(3, 1, 0, 0);
		}
	}

	private static void write(Std140Builder b, CameraRenderState camera, Matrix4f projection, SkyRenderState sky, float aspect, boolean preview) {
		VoidSettings s = VoidSettings.INSTANCE;
		// Clip space back to camera-relative world space (no translation: the camera sits at 0).
		// With the hurt tilt and view bobbing, so the sky moves with the world.
		Matrix4f inverse = projection.mul(camera.viewRotationMatrix).invert();
		b.putMat4f(inverse);
		boolean overworld = sky.skybox == DimensionType.Skybox.OVERWORLD;
		// Same rotations vanilla uses for the sun and stars.
		Vector3f sun = new Vector3f(0, 1, 0).rotateX(sky.sunAngle).rotateY((float) Math.toRadians(-90));
		float time = testTime >= 0 ? testTime : (System.nanoTime() - START) / 1e9f % 3600;
		b.putVec4(sun.x, sun.y, sun.z, time);
		Vector3f sc = sky.skyColor != null ? new Vector3f(sky.skyColor) : new Vector3f(0.5f, 0.7f, 1f);
		float night = overworld ? Math.clamp(sky.starBrightness * 2.2f, 0, 1) : 0;
		b.putVec4(sc.x, sc.y, sc.z, night);
		Vector4fc glow = sky.sunriseAndSunsetColor;
		if (glow != null && overworld) {
			b.putVec4(glow.x(), glow.y(), glow.z(), glow.w());
		} else {
			b.putVec4(0, 0, 0, 0);
		}
		var fog = camera.fogData;
		b.putVec4(fog.color.x, fog.color.y, fog.color.z, Math.max(16, fog.renderDistanceEnd));
		int accent = Theme.accent();
		b.putVec4(((accent >> 16) & 0xFF) / 255f, ((accent >> 8) & 0xFF) / 255f, (accent & 0xFF) / 255f, overworld ? sky.rainBrightness : 1);
		// Flags: cosmic, planet, shooting stars, aurora.
		b.putVec4(overworld && s.cosmicSky.isOn() ? 1 : 0, s.planet.isOn() ? 1 : 0, s.shootingStars.isOn() ? 1 : 0, overworld && s.aurora.isOn() ? 1 : 0);
		// Sunsets, depth fog, quality (0 low .. 3 insane), sky angle for the stars.
		int quality = switch (s.quality.get()) {
			case LOW -> 0;
			case MEDIUM -> 1;
			case HIGH, CUSTOM -> 2;
			case INSANE -> 3;
		};
		b.putVec4(overworld && s.sunsets.isOn() ? 1 : 0, s.depthFog.floatValue(), quality, sky.starAngle);
		b.putVec4((float) camera.pos.y, 0.05f, camera.depthFar, aspect);
		// Atmosphere: sky gradient, fog, colour grade and extras, all scaled by its strength.
		VoidSettings.Atmosphere atmosphere = preview && previewAtmosphere != null ? previewAtmosphere : Atmospheres.current();
		Atmospheres.Look look = Atmospheres.look(atmosphere);
		float k = atmosphere == VoidSettings.Atmosphere.NONE ? 0 : preview && previewAtmosphere != null ? 1 : Atmospheres.strength();
		b.putVec4(look.skyLow()[0], look.skyLow()[1], look.skyLow()[2], look.skyAmount() * k);
		b.putVec4(look.skyHigh()[0], look.skyHigh()[1], look.skyHigh()[2], look.cosmic() * k);
		b.putVec4(look.fog()[0], look.fog()[1], look.fog()[2], look.fogDensity() * k);
		b.putVec4(look.grade()[0], look.grade()[1], look.grade()[2], 1 + (look.saturation() - 1) * k);
		float snow = s.snowGround.isOn() ? look.snow() * k : 0;
		b.putVec4(snow, look.caustics() * k, look.feature(), (preview ? 0 : Atmospheres.flash()) * k);
		b.putVec4(k, (float) (camera.pos.x % 4096.0), (float) (camera.pos.z % 4096.0), 0);
		// Custom sky picture: how much shows (by time of day), brightness, turn, keep the sun / moon / stars on top.
		float picture = 0;
		if (overworld && s.customSky.isOn() && SkyImage.ready()) {
			picture = switch (s.skyTime.get()) {
				case ALWAYS -> 1;
				case NIGHT -> night;
				case DAY -> 1 - night;
			};
		}
		b.putVec4(picture, s.skyBrightness.floatValue(), time * 0.01f * s.skySpin.floatValue(), s.skyStars.isOn() ? 1 : 0);
		// Aurora: style (0 curtains, 1 ribbons), colour (0 classic, 1 yours, 2 rainbow, 3 sunset), brightness.
		b.putVec4(s.auroraStyle.get().ordinal(), s.auroraColor.get().ordinal(), s.auroraStrength.floatValue(), 0);
		Vector3f moon = new Vector3f(0, 1, 0).rotateX(sky.moonAngle).rotateY((float) Math.toRadians(-90));
		b.putVec4(moon.x, moon.y, moon.z, overworld ? s.moonStyle.get().ordinal() : 0);
		boolean stars = overworld && s.constellations.isOn();
		// The lines draw themselves while night falls.
		float drawn = !stars ? 0 : VoidComfort.still() ? 2 : Math.clamp((night - 0.45f) / 0.5f, 0.001f, 1);
		b.putVec4(s.moonSize.floatValue(), s.moonHalo.floatValue(), s.constellationGlow.floatValue(), drawn);
		if (!preview) {
			Constellations.sky(sky.starAngle, stars && picture < 0.5f ? night * sky.rainBrightness : 0);
		}
		if (preview) {
			SkyReact.writePreview(b, previewReact, previewYaw);
		} else {
			SkyReact.write(b);
		}
	}
}
