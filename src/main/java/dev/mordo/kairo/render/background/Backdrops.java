package dev.mordo.kairo.render.background;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.api.Addons;
import dev.mordo.kairo.api.Backdrop;
import dev.mordo.kairo.core.MainMenuSettings;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.part.PartHooks;
import dev.mordo.kairo.port.Passes;
import dev.mordo.kairo.render.Animation;
import dev.mordo.kairo.render.KairoPipelines;
import dev.mordo.kairo.render.KairoTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MappableRingBuffer;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws the backdrops addons add ({@link Backdrop}): one full-screen shader pass right before the GUI, with the mouse,
 * the last clicks, the music and the backdrop's own numbers. Nothing here runs while no backdrop is on screen.
 */
public final class Backdrops {
	private static final int CLICKS = 12;
	private static final int TRAIL = 24;
	private static final int BYTES = (5 + CLICKS + TRAIL + 8 + Backdrop.DATA) * 16;
	private static final float FADE_SECONDS = 0.45f;
	private static final float MIX_SECONDS = 1.4f;
	/** With Reduce motion everything stands still at this moment. */
	private static final float STILL_AT = 20;
	/** How often the mouse leaves a point in the trail. */
	private static final float TRAIL_STEP = 0.05f;

	/** A click or trail point: where, and when (seconds of the backdrop's own clock). */
	private record Mark(float x, float y, float at) {
	}

	private static final Map<String, RenderPipeline> PIPELINES = new HashMap<>();
	private static @Nullable KairoTexture blank;

	/** The menus' own background, and the one inside Kairo's windows or over the world ({@link MenuBackdrop}). */
	static final Backdrops MENU = new Backdrops();
	static final Backdrops WINDOW = new Backdrops();

	private @Nullable MappableRingBuffer config;
	/** This frame's numbers, to draw the same moment once more into another target. */
	private @Nullable GpuBuffer lastBuffer;
	private boolean drawnNow;

	private @Nullable String shown;
	private long lastDrawn;
	private float time;
	private float fade;
	private final ArrayDeque<Mark> CLICKED = new ArrayDeque<>();
	private final ArrayDeque<Mark> MOVED = new ArrayDeque<>();
	private final List<float[]> FRESH = new ArrayList<>();
	private float mouseX = 0.5f;
	private float mouseY = 0.5f;
	private float moving;

	private @Nullable PictureSlot current;
	private @Nullable PictureSlot next;
	private @Nullable PictureSlot previous;
	private float mix = 1;
	private @Nullable Path badPicture;
	private long retryAt;

	/**
	 * For the tests: time the next draw (nanoseconds, in {@link #timed}). What's given here waits for the graphics card;
	 * the game may run on OpenGL or Vulkan, so nothing in Kairo itself may call either of them.
	 */
	public static volatile @Nullable Runnable timeNext;
	public static volatile long timed;

	private final FrameData FRAME = new FrameData();

	private Backdrops() {
	}

	/** The mouse went down somewhere on a menu. Costs nothing unless a backdrop was drawn just now. */
	public static void clicked() {
		MENU.click();
		WINDOW.click();
	}

	private void click() {
		if (shown == null || System.nanoTime() - lastDrawn > 200_000_000L || Animation.reduceMotion()) {
			return;
		}
		readMouse();
		FRESH.add(new float[]{mouseX, mouseY});
		CLICKED.addFirst(new Mark(mouseX, mouseY, time));
		while (CLICKED.size() > CLICKS) {
			CLICKED.removeLast();
		}
	}

	private void readMouse() {
		Minecraft mc = Minecraft.getInstance();
		var window = mc.getWindow();
		float w = Math.max(1, window.getGuiScaledWidth());
		float h = Math.max(1, window.getGuiScaledHeight());
		mouseX = Math.clamp((float) mc.mouseHandler.getScaledXPos(window) / w, 0, 1) * (w / h);
		mouseY = Math.clamp((float) mc.mouseHandler.getScaledYPos(window) / h, 0, 1);
	}

	private void start(String id) {
		shown = id;
		time = 0;
		fade = 0;
		moving = 0;
		CLICKED.clear();
		MOVED.clear();
		FRESH.clear();
		closePictures();
	}

	/** Every client tick: no backdrop on screen for a while (you're playing) means no pictures in memory. */
	public static void tick() {
		MENU.rest();
		WINDOW.rest();
	}

	private void rest() {
		if (shown != null && System.nanoTime() - lastDrawn > 5_000_000_000L) {
			stop();
		}
	}

	/** Another background is on screen: let go of the pictures. */
	void stop() {
		if (shown != null) {
			shown = null;
			closePictures();
		}
	}

	private void closePictures() {
		for (PictureSlot slot : new PictureSlot[]{current, next, previous}) {
			if (slot != null) {
				slot.close();
			}
		}
		current = null;
		next = null;
		previous = null;
		mix = 1;
		badPicture = null;
		retryAt = 0;
	}

	/** Draws the backdrop with this id into the main frame. One that fails is put away until the next start. */
	static void render(String id) {
		RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
		if (main.getColorTextureView() != null) {
			MENU.show(id, main.getColorTextureView(), main.width, main.height, false);
		}
	}

	/** How far the backdrop has faded in, from 0 to 1. */
	float shownNow() {
		return fade * fade * (3 - 2 * fade);
	}

	/** Whether this one drew {@code id} in the frame being made now. */
	boolean drewNow(String id) {
		return drawnNow && id.equals(shown);
	}

	void endFrame() {
		drawnNow = false;
	}

	/** Draws the same moment again into another target of the same size (nothing in the backdrop moves twice). */
	void again(String id, GpuTextureView target) {
		Backdrop backdrop = Addons.backdrop(id);
		if (backdrop != null && lastBuffer != null) {
			pass(id, backdrop, target, lastBuffer);
		}
	}

	/** {@code plain}: undimmed and without the fade from black (whoever shows the picture fades it). */
	void show(String id, GpuTextureView target, int width, int height, boolean plain) {
		Backdrop backdrop = Addons.backdrop(id);
		if (backdrop == null || !Minecraft.getInstance().isGameLoadFinished()) {
			return; // addons' shaders can only be read once the game has loaded
		}
		try {
			Runnable finish = timeNext;
			if (finish != null) {
				timeNext = null;
				finish.run();
				long start = System.nanoTime();
				draw(id, backdrop, target, width, height, plain);
				finish.run();
				timed = System.nanoTime() - start;
			} else {
				draw(id, backdrop, target, width, height, plain);
			}
		} catch (Throwable t) {
			Addons.backdropFailed(id, t);
			stop();
		}
	}

	private void draw(String id, Backdrop backdrop, GpuTextureView target, int width, int height, boolean plain) {
		if (!id.equals(shown)) {
			start(id);
			lastDrawn = System.nanoTime();
		}
		long now = System.nanoTime();
		float real = Math.clamp((now - lastDrawn) / 1e9f, 0, 0.1f);
		lastDrawn = now;
		boolean still = Animation.reduceMotion();
		float aspect = width / (float) Math.max(1, height);
		if (still) {
			time = STILL_AT;
			CLICKED.clear();
			MOVED.clear();
			FRESH.clear();
			moving = 0;
			mouseX = aspect / 2;
			mouseY = 0.5f;
		} else {
			time += real;
			float oldX = mouseX;
			float oldY = mouseY;
			readMouse();
			float moved = (float) Math.hypot(mouseX - oldX, mouseY - oldY);
			moving += (Math.min(1, moved / Math.max(0.001f, real) * 1.5f) - moving) * Math.min(1, real * 6);
			Mark last = MOVED.peekFirst();
			if (last == null || time - last.at > TRAIL_STEP && Math.hypot(mouseX - last.x, mouseY - last.y) > 0.012) {
				MOVED.addFirst(new Mark(mouseX, mouseY, time));
				while (MOVED.size() > TRAIL) {
					MOVED.removeLast();
				}
			}
		}

		FRAME.begin(still ? 0 : real, aspect, still);
		backdrop.frame(FRAME);
		FRESH.clear();
		boolean ready = pictures(backdrop, real);
		if (ready) {
			fade = Math.min(1, fade + Math.max(real, 0.001f) / FADE_SECONDS);
		}

		if (config == null) {
			config = new MappableRingBuffer(() -> "Kairo backdrop", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE, BYTES);
		}
		GpuBuffer buffer = config.currentBuffer();
		try (GpuBufferSlice.MappedView view = buffer.map(false, true)) {
			fill(Std140Builder.intoBuffer(view.data()), aspect, height, still, plain);
		}
		pass(id, backdrop, target, buffer);
		lastBuffer = buffer;
		drawnNow = true;
		config.rotate();
	}

	private void pass(String id, Backdrop backdrop, GpuTextureView target, GpuBuffer buffer) {
		RenderPipeline pipeline = PIPELINES.computeIfAbsent(id, key -> KairoPipelines.backdrop(Addons.backdropOwner(key), backdrop.shader()));
		var sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
		// Before the pass: making a texture isn't allowed inside one.
		GpuTextureView pictureA = view(current);
		GpuTextureView pictureB = view(previous);
		try (RenderPass pass = Passes.open(() -> "Kairo backdrop", target)) {
			Passes.use(pass, pipeline);
			RenderSystem.bindDefaultUniforms(pass);
			pass.setUniform("PictureA", pictureA, sampler);
			pass.setUniform("PictureB", pictureB, sampler);
			pass.setUniform("BackdropConfig", buffer);
			pass.draw(3, 1, 0, 0);
		}
	}

	/** Loads what the backdrop wants to draw with. False while its first picture isn't there yet. */
	private boolean pictures(Backdrop backdrop, float real) {
		Path want = backdrop.picture();
		if (want != null) {
			boolean loading = next != null && want.equals(next.path);
			boolean here = current != null && want.equals(current.path);
			if (!loading && !here && !want.equals(badPicture)) {
				if (next != null) {
					next.close();
				}
				next = new PictureSlot(want);
			}
		} else if (current == null && next == null && System.currentTimeMillis() >= retryAt) {
			next = new PictureSlot(backdrop::image);
		}
		if (next != null) {
			if (next.update()) {
				if (previous != null) {
					previous.close();
				}
				previous = current;
				current = next;
				next = null;
				mix = previous == null || Animation.reduceMotion() ? 1 : 0;
			} else if (next.failed() || next.notReady()) {
				badPicture = next.path;
				boolean none = next.notReady();
				next.close();
				next = null;
				retryAt = System.currentTimeMillis() + 1000;
				if (want == null && none) {
					return true; // it draws without a picture (or its picture comes later)
				}
			}
		}
		if (mix < 1) {
			mix = Math.min(1, mix + real / MIX_SECONDS);
		}
		if (mix >= 1 && previous != null) {
			previous.close();
			previous = null;
		}
		if (current != null) {
			current.update();
		}
		if (previous != null) {
			previous.update();
		}
		return want == null || current != null || want.equals(badPicture);
	}

	private static GpuTextureView view(@Nullable PictureSlot slot) {
		if (slot != null && slot.texture() != null) {
			return slot.texture().getTextureView();
		}
		if (blank == null) {
			NativeImage pixel = new NativeImage(1, 1, false);
			pixel.setPixel(0, 0, 0xFF000000);
			blank = new KairoTexture(() -> "Kairo backdrop blank", pixel);
		}
		return blank.getTextureView();
	}

	private void fill(Std140Builder out, float aspect, int height, boolean still, boolean plain) {
		float dim = plain ? 0 : MainMenuSettings.INSTANCE.backgroundDim.floatValue();
		if (current != null) {
			float before = previous == null ? current.readableDim() : previous.readableDim();
			dim = Math.max(dim, before + (current.readableDim() - before) * mix);
		}
		float shownNow = plain ? 1 : shownNow();
		int accent = Theme.accent();
		out.putVec4(time, aspect, 1 - (1 - dim) * shownNow, still ? 0 : 1);
		out.putVec4(mouseX, mouseY, moving, height);
		out.putVec4(((accent >> 16) & 0xFF) / 255f, ((accent >> 8) & 0xFF) / 255f, (accent & 0xFF) / 255f, 1);
		out.putVec4(FRAME.options[0], FRAME.options[1], FRAME.options[2], FRAME.options[3]);
		out.putVec4(current == null || current.texture() == null ? 0 : current.aspect(), previous == null ? 0 : previous.aspect(),
			mix * mix * (3 - 2 * mix), FRAME.fewerFlashes() ? 1 : 0);
		marks(out, CLICKED, CLICKS);
		marks(out, MOVED, TRAIL);
		float[] music = FRAME.heard;
		for (int i = 0; i < 32; i += 4) {
			if (music == null || music.length < 32) {
				out.putVec4(0, 0, 0, 0);
			} else {
				out.putVec4(music[i], music[i + 1], music[i + 2], music[i + 3]);
			}
		}
		for (int i = 0; i < Backdrop.DATA; i++) {
			out.putVec4(FRAME.data[i * 4], FRAME.data[i * 4 + 1], FRAME.data[i * 4 + 2], FRAME.data[i * 4 + 3]);
		}
	}

	/** x, y, age in seconds (-1: nothing here), and a number of its own from 0 to 1. */
	private void marks(Std140Builder out, ArrayDeque<Mark> marks, int count) {
		int n = 0;
		for (Mark mark : marks) {
			out.putVec4(mark.x, mark.y, time - mark.at, Math.abs(mark.at * 7.31f + mark.x * 3.17f) % 1);
			n++;
		}
		for (; n < count; n++) {
			out.putVec4(0, 0, -1, 0);
		}
	}

	private final class FrameData implements Backdrop.Frame {
		private final float[] options = new float[4];
		private final float[] data = new float[Backdrop.DATA * 4];
		private float delta;
		private float aspect = 1;
		private boolean still;
		private float @Nullable [] heard;

		void begin(float delta, float aspect, boolean still) {
			this.delta = delta;
			this.aspect = aspect;
			this.still = still;
			heard = null;
			java.util.Arrays.fill(options, 0);
			java.util.Arrays.fill(data, 0);
		}

		@Override
		public float time() {
			return time;
		}

		@Override
		public float delta() {
			return delta;
		}

		@Override
		public float aspect() {
			return aspect;
		}

		@Override
		public float mouseX() {
			return mouseX;
		}

		@Override
		public float mouseY() {
			return mouseY;
		}

		@Override
		public List<float[]> clicks() {
			return List.copyOf(FRESH);
		}

		@Override
		public boolean reduceMotion() {
			return still;
		}

		@Override
		public boolean fewerFlashes() {
			return dev.mordo.kairo.core.ClientSettings.INSTANCE.reduceFlashing.isOn();
		}

		@Override
		public float @Nullable [] music() {
			heard = still ? null : PartHooks.musicLevels.get();
			return heard;
		}

		@Override
		public void options(float x, float y, float z, float w) {
			options[0] = x;
			options[1] = y;
			options[2] = z;
			options[3] = w;
		}

		@Override
		public void data(int index, float x, float y, float z, float w) {
			data[index * 4] = x;
			data[index * 4 + 1] = y;
			data[index * 4 + 2] = z;
			data[index * 4 + 3] = w;
		}
	}
}
