package dev.mordo.kairo.render;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.core.VoidSettings;
import dev.mordo.kairo.gui.pictures.Pictures;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.MoonPhase;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A live sky for Kairo Void's Visuals: Minecraft's own sky drawn for a camera of its own at a set time of day, then
 * Kairo Void's sky pass over it, the same code the world uses. It draws into a texture of its own, at most 30 times a
 * second and only while it is on screen; {@link #freeAll} lets go of every texture when the page closes. If anything
 * fails it logs once and shows the picture test's still instead.
 */
public final class SkyPreview {
	/** What a preview looks at: time of day (0 noon, 0.25 sunset, 0.5 midnight, 0.75 sunrise), where it looks, its mood. */
	public record Shot(float day, float yaw, float pitch, VoidSettings.@Nullable Atmosphere atmosphere, boolean react) {
		public static final Shot NIGHT = new Shot(0.5f, 160, -32, null);
		public static final Shot SUNSET = new Shot(0.235f, 90, -8, null);
		/** Reactive sky: the night, with a kill ripple and the totem's glow playing on a loop. */
		public static final Shot REACT = new Shot(0.5f, 160, -24, null, true);

		public Shot(float day, float yaw, float pitch, VoidSettings.@Nullable Atmosphere atmosphere) {
			this(day, yaw, pitch, atmosphere, false);
		}

		public Shot with(VoidSettings.@Nullable Atmosphere atmosphere) {
			return new Shot(day, yaw, pitch, atmosphere, react);
		}
	}

	private static final List<SkyPreview> ALL = new ArrayList<>();
	private static final long FRAME_NS = 1_000_000_000L / 30;
	private static final int MAX_W = 960;
	private static boolean failed;

	private @Nullable TextureTarget target;
	private @Nullable SkyRenderer sky;
	private @Nullable FogRenderer fog;
	private @Nullable ProjectionMatrixBuffer projectionBuffer;
	private net.minecraft.client.renderer.@Nullable SubmitNodeStorage storage;
	private net.minecraft.client.renderer.@Nullable CloudRenderer clouds;
	private final VoidSky.Targets fx = new VoidSky.Targets("Kairo sky preview");
	private final Projection projection = new Projection();
	private final SkyRenderState state = new SkyRenderState();
	private long lastFrame;
	private long lastDrawn;
	private @Nullable Shot lastShot;
	/** A still: drawn once for a shot and size, then kept (tiles). */
	private final boolean still;
	private final PreviewAir air = new PreviewAir();

	public SkyPreview() {
		this(false);
	}

	public SkyPreview(boolean still) {
		this.still = still;
		ALL.add(this);
	}

	/** Every tick: a preview not drawn for a second lets go of its textures (the page or the menu closed). */
	public static void tick() {
		long now = System.nanoTime();
		for (SkyPreview p : ALL) {
			if (p.target != null && now - p.lastDrawn > 1_000_000_000L) {
				p.free();
			} else if (p.target != null && !p.still && p.lastShot != null) {
				// The air moves with the game's ticks, like the world's.
				p.air.tick(p.lastShot.atmosphere() != null ? p.lastShot.atmosphere() : Atmospheres.current());
			}
		}
	}

	/** Whether previews can draw (false after a failure: the stills are used). */
	public static boolean works() {
		return !failed;
	}

	/**
	 * Draws the sky for {@code shot} into (x, y, w, h) with rounded corners. {@code fallback} is the picture used when the
	 * preview can't draw.
	 */
	public void draw(GuiGraphicsExtractor g, Shot shot, float x, float y, float w, float h, float radius, float alpha, String fallback) {
		if (w < 2 || h < 2 || alpha <= 0.01f) {
			return;
		}
		if (failed) {
			Pictures.draw(g, fallback, x, y, w, h, radius, alpha);
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		float scale = (float) Math.hypot(g.pose().m00(), g.pose().m01()) * mc.getWindow().getGuiScale();
		float quality = switch (VoidSettings.INSTANCE.quality.get()) {
			case LOW -> 0.5f;
			case MEDIUM -> 0.75f;
			default -> 1;
		};
		int pw = Math.max(16, Math.min(MAX_W, Math.round(w * scale * quality)));
		int ph = Math.max(16, Math.round(pw * h / w));
		try {
			long now = System.nanoTime();
			lastDrawn = now;
			boolean sized = target != null && target.width == pw && target.height == ph;
			if (!sized || !shot.equals(lastShot) || !still && now - lastFrame >= FRAME_NS) {
				render(mc, shot, pw, ph);
				lastFrame = now;
				lastShot = shot;
			}
			Shapes.image(g, target.getColorTextureView(), x, y, w, h, radius, alpha, true);
		} catch (RuntimeException e) {
			failed = true;
			Kairo.LOGGER.error("Sky preview failed: the pictures are shown instead", e);
			free();
			Pictures.draw(g, fallback, x, y, w, h, radius, alpha);
		}
	}

	private void render(Minecraft mc, Shot shot, int w, int h) {
		if (target == null) {
			target = new TextureTarget("Kairo sky preview", w, h, GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT);
			sky = new SkyRenderer(mc.getTextureManager(), mc.getAtlasManager(), target);
			fog = new FogRenderer();
			projectionBuffer = new ProjectionMatrixBuffer("Kairo sky preview");
		} else if (target.width != w || target.height != h) {
			target.resize(w, h);
		}
		fill(state, shot);
		Vector3f skyColor = new Vector3f(state.skyColor);
		RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(target.getColorTexture(), new Vector4f(skyColor, 1), target.getDepthTexture(), 0);

		float far = 1024;
		projection.setupPerspective(0.05f, far, 75, w, h);
		Matrix4f projectionMatrix = projection.getMatrix(new Matrix4f());
		Quaternionf orientation = new Quaternionf().rotationYXZ((float) Math.PI - (float) Math.toRadians(shot.yaw()), -(float) Math.toRadians(shot.pitch()), 0);
		Matrix4f view = new Matrix4f().rotation(new Quaternionf(orientation).conjugate());

		RenderSystem.backupProjectionMatrix();
		Matrix4fStack modelView = RenderSystem.getModelViewStack();
		modelView.pushMatrix();
		try {
			RenderSystem.setProjectionMatrix(projectionBuffer.getBuffer(projection), ProjectionType.PERSPECTIVE);
			modelView.identity();
			modelView.mul(view);
			sky.render(fog.getBuffer(FogRenderer.FogMode.NONE), state);

			CameraRenderState camera = new CameraRenderState();
			camera.fogType = FogType.NONE;
			camera.pos = new Vec3(0, 120, 0);
			camera.viewRotationMatrix = view;
			camera.projectionMatrix = projectionMatrix;
			camera.depthFar = far;
			camera.fogData = new FogData();
			camera.fogData.color = new Vector4f(skyColor, 1);
			camera.fogData.renderDistanceEnd = 256;
			VoidSky.previewAtmosphere = shot.atmosphere();
			VoidSky.previewReact = shot.react();
			VoidSky.previewYaw = shot.yaw();
			try {
				VoidSky.draw(fx, target.getColorTextureView(), target.getDepthTextureView(), target.getDepthTextureView(), w, h, camera,
					new Matrix4f(projectionMatrix), state, true);
			} finally {
				VoidSky.previewAtmosphere = null;
				VoidSky.previewReact = false;
			}
			clouds(mc, shot, camera.pos);
			wonders(mc, camera.pos, shot, view, projectionMatrix);
		} finally {
			modelView.popMatrix();
			RenderSystem.restoreProjectionMatrix();
		}
	}

	/**
	 * Minecraft's clouds for this camera, with Kairo Void's cloud style (its mixin colours every cloud renderer). The
	 * preview has a cloud renderer of its own, so the world's clouds aren't disturbed; it borrows the game's texture.
	 */
	private void clouds(Minecraft mc, Shot shot, Vec3 cam) {
		var texture = ((dev.mordo.kairo.voidfx.mixin.CloudTextureAccess) mc.levelRenderer.cloudRenderer()).kairo$texture();
		if (texture == null || mc.options.cloudStatus().get() == net.minecraft.client.CloudStatus.OFF) {
			return;
		}
		if (clouds == null) {
			clouds = new net.minecraft.client.renderer.CloudRenderer();
		}
		((dev.mordo.kairo.voidfx.mixin.CloudTextureAccess) clouds).kairo$setTexture(texture);
		// The colour clouds take at this time of day: white by day, dark grey at night.
		float light = Math.clamp((float) Math.cos(shot.day() * Math.PI * 2) * 2 + 0.5f, 0, 1);
		int grey = Math.round(255 * (0.1f + 0.9f * light));
		int color = 0xCC000000 | grey << 16 | grey << 8 | grey;
		long time = (System.nanoTime() / 50_000_000L);
		// A fog that leaves the clouds clear out to the horizon ("no fog" would hide them).
		FogData data = new FogData();
		data.color = new Vector4f(state.skyColor, 1);
		data.environmentalStart = 1024;
		data.environmentalEnd = 2048;
		data.renderDistanceStart = 1024;
		data.renderDistanceEnd = 2048;
		data.skyEnd = 2048;
		data.cloudEnd = 2048;
		fog.updateBuffer(data);
		RenderSystem.setShaderFog(fog.getBuffer(FogRenderer.FogMode.WORLD));
		clouds.prepare(color, mc.options.cloudStatus().get(), 192.33f, 128, cam, time, 0);
		try (com.mojang.renderpearl.api.commands.RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
			() -> "Kairo sky preview clouds", target.getColorTextureView(), java.util.Optional.empty(), target.getDepthTextureView(),
			java.util.OptionalDouble.empty())) {
			clouds.render(mc.options.cloudStatus().get(), pass);
		}
		clouds.endFrame();
	}

	/** The things high in the sky (crystals, wire shapes, rifts, starfall), drawn by their own code for this camera. */
	private void wonders(Minecraft mc, Vec3 cam, Shot shot, Matrix4f view, Matrix4f projection) {
		VoidSettings s = VoidSettings.INSTANCE;
		boolean sky = Visuals.on() && (s.starfall.isOn() || s.skyCrystals.isOn() || s.skyShapes.isOn() || s.rift.isOn());
		boolean airborne = !still && air.any();
		if (!sky && !airborne) {
			return;
		}
		if (storage == null) {
			storage = new net.minecraft.client.renderer.SubmitNodeStorage();
		}
		if (sky) {
			float t = VoidWorldFx.now();
			storage.submitCustomGeometry(new com.mojang.blaze3d.vertex.PoseStack(), dev.mordo.kairo.cosmetics.Geo.glowType(),
				(pose, b) -> VoidAmbient.drawSky(pose, b, cam, state, t, s));
		}
		if (airborne) {
			air.submit(storage, shot.yaw(), shot.pitch(), view, projection);
		}
		net.minecraft.client.renderer.feature.FeatureRenderDispatcher dispatcher = mc.gameRenderer.featureRenderDispatcher();
		try (net.minecraft.client.renderer.feature.FeatureRenderDispatcher.PreparedFrame frame = dispatcher.prepareFrame(storage);
			 com.mojang.renderpearl.api.commands.RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
				 () -> "Kairo sky preview wonders", target.getColorTextureView(), java.util.Optional.empty(), target.getDepthTextureView(),
				 java.util.OptionalDouble.empty())) {
			RenderSystem.bindDefaultUniforms(pass);
			net.minecraft.client.renderer.feature.FeatureRenderDispatcher.renderAllFeatures(pass, frame);
		}
	}

	/** Minecraft's sky at a time of day with clear weather (the same maths the game uses for the sun, stars and glow). */
	static void fill(SkyRenderState s, Shot shot) {
		float angle = (float) (shot.day() * Math.PI * 2);
		float cos = (float) Math.cos(angle);
		s.skybox = DimensionType.Skybox.OVERWORLD;
		s.shouldRenderDarkDisc = false;
		s.sunAngle = angle;
		s.moonAngle = angle;
		s.starAngle = angle;
		s.rainBrightness = 1;
		float dark = Math.clamp(1 - (cos * 2 + 0.25f), 0, 1);
		s.starBrightness = dark * dark * 0.5f;
		float light = Math.clamp(cos * 2 + 0.5f, 0, 1);
		s.skyColor = new Vector3f(0.47f * light + 0.01f, 0.65f * light + 0.01f, 1.0f * light + 0.03f);
		if (Math.abs(cos) < 0.4f) {
			float f = cos / 0.4f * 0.5f + 0.5f;
			float a = 1 - (1 - (float) Math.sin(f * Math.PI)) * 0.99f;
			s.sunriseAndSunsetColor = new Vector4f(f * 0.3f + 0.7f, f * f * 0.7f + 0.2f, 0.2f, a * a);
		} else {
			s.sunriseAndSunsetColor = new Vector4f(0, 0, 0, 0);
		}
		s.moonPhase = MoonPhase.WAXING_GIBBOUS;
		s.endFlashIntensity = 0;
	}

	/** Lets go of this preview's textures (it makes them again when next drawn). */
	public void free() {
		if (target != null) {
			target.destroyBuffers();
			target = null;
		}
		if (sky != null) {
			sky.close();
			sky = null;
		}
		if (fog != null) {
			fog.close();
			fog = null;
		}
		if (projectionBuffer != null) {
			projectionBuffer.close();
			projectionBuffer = null;
		}
		if (clouds != null) {
			clouds.close();
			clouds = null;
		}
		air.free();
		fx.close();
		lastShot = null;
	}

	/** Every preview lets go of its textures (the page closed). */
	public static void freeAll() {
		for (SkyPreview p : ALL) {
			p.free();
		}
	}

	/** How many previews hold textures now (the GPU memory test). */
	public static int holding() {
		int n = 0;
		for (SkyPreview p : ALL) {
			if (p.target != null) {
				n++;
			}
		}
		return n;
	}
}
