package dev.mordo.kairo.gui.pictures;

import com.mojang.blaze3d.platform.NativeImage;
import dev.mordo.kairo.core.ClientInfo;
import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.Shapes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jspecify.annotations.Nullable;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Real in-game pictures of the choices (presets, atmospheres, filters, styles, menus, HUDs), taken by the picture test
 * ({@code ./gradlew pictures}) and shipped as small JPEGs in {@code assets/kairo/pictures/<key>.jpg}. Pictures only
 * Kairo Void uses are in the Void jar. A picture loads the first time it is shown, never at start-up; until then (or if
 * one is missing) a dark tile stands in.
 */
public final class Pictures {
	private static final String ROOT = "/assets/kairo/pictures/";
	private static final ExecutorService LOADER = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "Kairo pictures");
		t.setDaemon(true);
		t.setPriority(Thread.MIN_PRIORITY);
		return t;
	});
	private static final Map<String, BufferedImage> SOURCES = new HashMap<>();
	private static final Map<String, Texture> READY = new HashMap<>();
	private static final Set<String> LOADING = new HashSet<>();
	private static final Set<String> MISSING = new HashSet<>();

	/** The picture test: no crosshair, hotbar or chat, your hand still drawn (F1 hides both). Never set in play. */
	public static volatile boolean hideHud;

	private record Texture(Identifier id, int w, int h) {
	}

	private Pictures() {
	}

	/** A key from a choice's name: "filter", NOIR → "filter/noir". */
	public static String key(String kind, String id) {
		return kind + "/" + id.toLowerCase(Locale.ROOT).replace(' ', '_').replace("'", "");
	}

	public static String key(String kind, Enum<?> choice) {
		return key(kind, choice.name());
	}

	/** Whether the picture ships in a loaded jar. */
	public static boolean exists(String key) {
		return Pictures.class.getResource(ROOT + key + ".jpg") != null;
	}

	/**
	 * The picture, cropped to fill (x, y, w, h) with rounded corners of {@code radius}. Anything missing or still loading
	 * draws as a dark tile, so a page never waits.
	 */
	public static void draw(GuiGraphicsExtractor g, String key, float x, float y, float w, float h, float radius, float alpha) {
		draw(g, key, x, y, w, h, radius, alpha, focus(key));
	}

	/**
	 * Where the subject is (0..1 across and down), so a crop to another shape keeps it: the hand sits low on the right,
	 * the dummy, the jumper and the blasts low in the middle.
	 */
	private static float[] focus(String key) {
		String kind = key.substring(0, Math.max(0, key.indexOf('/')));
		return switch (kind) {
			case "swing", "inspect", "shine", "glint" -> new float[]{0.8f, 0.72f, 0.6f};
			case "mining" -> new float[]{0.82f, 0.62f, 0.6f};
			case "hit", "kill", "explosion", "crystal" -> new float[]{0.5f, 0.68f, 0.6f};
			case "jump" -> new float[]{0.55f, 0.6f, 0.6f};
			case "xp" -> new float[]{0.5f, 0.6f, 0.6f};
			case "trail", "companion", "elytra" -> new float[]{0.5f, 0.55f, 0.75f};
			case "moon" -> new float[]{0.5f, 0.5f, 0.75f};
			case "projectile" -> new float[]{0.45f, 0.62f, 0.7f};
			default -> new float[]{0.5f, 0.5f, 1};
		};
	}

	/** Starts loading the picture for a (w, h, radius) draw now, so it's ready when it's first drawn. */
	public static void warm(String key, float w, float h, float radius) {
		float[] focus = focus(key);
		float aspect = Math.round(w / h * 20) / 20f;
		int corner = Math.round(radius / Math.max(1, h) * 64);
		float zoom = aspect < 1.2f ? focus[2] : 1;
		float[] crop = {focus[0], focus[1], zoom};
		String variant = key + "|" + aspect + "|" + corner + "|" + focus[0] + "," + focus[1] + "," + zoom;
		if (!READY.containsKey(variant)) {
			load(key, variant, aspect, corner / 64f, crop);
		}
	}

	public static void draw(GuiGraphicsExtractor g, String key, float x, float y, float w, float h, float radius, float alpha, float[] focus) {
		if (w < 2 || h < 2 || alpha <= 0.01f) {
			return;
		}
		// One texture per shape: the crop and the corners are baked in, so each looks clean at any size.
		float aspect = Math.round(w / h * 20) / 20f;
		int corner = Math.round(radius / Math.max(1, h) * 64);
		// Small square tiles zoom in on the subject; wide pictures show the whole scene.
		float zoom = aspect < 1.2f ? focus[2] : 1;
		float[] crop = {focus[0], focus[1], zoom};
		String variant = key + "|" + aspect + "|" + corner + "|" + focus[0] + "," + focus[1] + "," + zoom;
		Texture texture = READY.get(variant);
		if (texture == null) {
			Shapes.rect(g, x, y, w, h, radius, Colors.argb(0.55f * alpha, 0x101014));
			load(key, variant, aspect, corner / 64f, crop);
			return;
		}
		// A blit only takes whole numbers: the pose carries the rest, so the picture fills exactly its place.
		int rw = Math.max(1, Math.round(w));
		int rh = Math.max(1, Math.round(h));
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(w / rw, h / rh);
		g.blit(RenderPipelines.GUI_TEXTURED, texture.id(), 0, 0, 0, 0, rw, rh,
			texture.w(), texture.h(), texture.w(), texture.h(), ARGB.white(alpha));
		g.pose().popMatrix();
	}

	private static void load(String key, String variant, float aspect, float cornerOfHeight, float[] focus) {
		if (MISSING.contains(key) || !LOADING.add(variant)) {
			return;
		}
		LOADER.execute(() -> {
			int[] pixels = null;
			int tw = 0;
			int th = 0;
			BufferedImage source = source(key);
			if (source != null) {
				// Crop to the asked shape, round the subject.
				int sw = source.getWidth();
				int sh = source.getHeight();
				int cw = sw;
				int ch = sh;
				if (sw / (float) sh > aspect) {
					cw = Math.round(sh * aspect);
				} else {
					ch = Math.round(sw / aspect);
				}
				cw = Math.round(cw * focus[2]);
				ch = Math.round(ch * focus[2]);
				int ox = Math.clamp(Math.round(focus[0] * sw - cw / 2f), 0, sw - cw);
				int oy = Math.clamp(Math.round(focus[1] * sh - ch / 2f), 0, sh - ch);
				tw = cw;
				th = ch;
				pixels = new int[tw * th];
				float r = cornerOfHeight * th;
				for (int py = 0; py < th; py++) {
					for (int px = 0; px < tw; px++) {
						int argb = source.getRGB(ox + px, oy + py) | 0xFF000000;
						float cover = corner(px + 0.5f, py + 0.5f, tw, th, r);
						if (cover < 1) {
							argb = (Math.round(cover * 255) << 24) | (argb & 0xFFFFFF);
						}
						// The texture's pixel order is ABGR.
						pixels[py * tw + px] = (argb & 0xFF00FF00) | ((argb & 0xFF) << 16) | ((argb >> 16) & 0xFF);
					}
				}
			}
			int[] done = pixels;
			int dw = tw;
			int dh = th;
			Minecraft.getInstance().execute(() -> {
				LOADING.remove(variant);
				if (done == null) {
					MISSING.add(key);
					return;
				}
				NativeImage image = new NativeImage(dw, dh, false);
				org.lwjgl.system.MemoryUtil.memIntBuffer(image.getPointer(), dw * dh).put(done);
				Identifier id = ClientInfo.id("picture/" + Integer.toHexString(variant.hashCode()));
				Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "Kairo picture " + key, image));
				READY.put(variant, new Texture(id, dw, dh));
			});
		});
	}

	private static @Nullable BufferedImage source(String key) {
		synchronized (SOURCES) {
			BufferedImage cached = SOURCES.get(key);
			if (cached != null) {
				return cached;
			}
		}
		try (InputStream in = Pictures.class.getResourceAsStream(ROOT + key + ".jpg")) {
			if (in == null) {
				return null;
			}
			BufferedImage image = ImageIO.read(in);
			if (image != null) {
				synchronized (SOURCES) {
					SOURCES.put(key, image);
				}
			}
			return image;
		} catch (IOException e) {
			Kairo.LOGGER.warn("Kairo: couldn't read picture {}", key, e);
			return null;
		}
	}

	/** How much of a pixel lies inside the rounded rectangle (1 away from the corners). */
	private static float corner(float px, float py, int w, int h, float r) {
		if (r <= 0) {
			return 1;
		}
		float cx = px < r ? r : px > w - r ? w - r : px;
		float cy = py < r ? r : py > h - r ? h - r : py;
		float dx = px - cx;
		float dy = py - cy;
		if (dx == 0 && dy == 0) {
			return 1;
		}
		float d = (float) Math.sqrt(dx * dx + dy * dy);
		return Math.clamp(r - d + 0.5f, 0, 1);
	}
}
