package dev.mordo.kairo.render.background;

import com.mojang.blaze3d.platform.NativeImage;
import dev.mordo.kairo.Kairo;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryUtil;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.Callable;

/** One picture or GIF on its way to the screen: read off the render thread, uploaded on it. */
final class PictureSlot {
	private static final int MAX_IMAGE = 2560;

	/** The file, or null for a picture made in code. */
	final @Nullable Path path;
	private @Nullable GifPlayer gif;
	private volatile int @Nullable [] pending;
	private volatile int pendingW;
	private volatile int pendingH;
	private volatile boolean failed;
	private volatile boolean notReady;
	/** How much a bright picture has to be darkened so white text on it stays readable. */
	private volatile float readableDim;
	private @Nullable DynamicTexture texture;
	private int width = 1;
	private int height = 1;
	private long version = -1;

	PictureSlot(Path path) {
		this.path = path;
		if (path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".gif")) {
			gif = new GifPlayer(path.toFile(), 1920, 1080);
		} else {
			read(() -> {
				BufferedImage image = ImageIO.read(path.toFile());
				if (image == null) {
					throw new IOException("not an image");
				}
				return image;
			}, true);
		}
	}

	/** A picture made in code, kept exactly as it is. */
	PictureSlot(Callable<@Nullable BufferedImage> maker) {
		this.path = null;
		read(maker, false);
	}

	private void read(Callable<@Nullable BufferedImage> source, boolean photo) {
		Util.ioPool().execute(() -> {
			try {
				BufferedImage image = source.call();
				if (image == null) {
					notReady = true;
					return;
				}
				int w = image.getWidth();
				int h = image.getHeight();
				if (photo) {
					float fit = Math.min(1, MAX_IMAGE / (float) Math.max(w, h));
					w = Math.max(1, Math.round(w * fit));
					h = Math.max(1, Math.round(h * fit));
					BufferedImage scaled = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
					Graphics2D g = scaled.createGraphics();
					g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
					g.drawImage(image, 0, 0, w, h, null);
					g.dispose();
					image = scaled;
					readableDim = WallpaperColors.dimFor(WallpaperColors.brightness(WallpaperColors.sample(scaled)));
				}
				int[] pixels = image.getRGB(0, 0, w, h, null, 0, w);
				for (int i = 0; i < pixels.length; i++) {
					int c = pixels[i];
					pixels[i] = (photo ? 0xFF000000 : c & 0xFF000000) | ((c & 0xFF) << 16) | (c & 0xFF00) | ((c >> 16) & 0xFF);
				}
				pendingW = w;
				pendingH = h;
				pending = pixels;
			} catch (Exception e) {
				failed = true;
				Kairo.LOGGER.warn("Couldn't load a background picture: {}", e.toString());
			}
		});
	}

	/** Render thread, every frame it is needed. True once there is something to draw. */
	boolean update() {
		if (gif != null) {
			gif.wanted();
			if (gif.failed()) {
				failed = true;
			} else {
				int[] frame = gif.latest();
				if (frame != null && gif.version() != version) {
					version = gif.version();
					upload(frame, gif.width(), gif.height());
				}
			}
		}
		int[] still = pending;
		if (still != null) {
			pending = null;
			upload(still, pendingW, pendingH);
		}
		return texture != null;
	}

	private void upload(int[] abgr, int w, int h) {
		if (texture == null || width != w || height != h) {
			if (texture != null) {
				texture.close();
			}
			texture = new DynamicTexture(() -> "Kairo backdrop picture", new NativeImage(w, h, false));
			width = w;
			height = h;
		}
		NativeImage pixels = texture.getPixels();
		if (pixels != null) {
			MemoryUtil.memIntBuffer(pixels.getPointer(), w * h).put(abgr, 0, w * h);
			texture.upload();
		}
	}

	@Nullable DynamicTexture texture() {
		return texture;
	}

	float aspect() {
		return width / (float) height;
	}

	float readableDim() {
		return readableDim;
	}

	boolean failed() {
		return failed;
	}

	/** A picture made in code wasn't ready: make a new slot a little later. */
	boolean notReady() {
		return notReady;
	}

	void close() {
		if (gif != null) {
			gif.stop();
			gif = null;
		}
		if (texture != null) {
			texture.close();
			texture = null;
		}
		pending = null;
	}
}
