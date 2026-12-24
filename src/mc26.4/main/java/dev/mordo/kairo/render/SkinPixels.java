package dev.mordo.kairo.render;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Copies of the skins that were downloaded, for 3D skin layers. 26.3 keeps them itself. Skins come in on another
 * thread; about 16 KB each, and the ones that weren't used for longest go first.
 */
public final class SkinPixels {
	private static final int LIMIT = 512;
	private static final Map<Identifier, int[]> KEPT = new LinkedHashMap<>(64, 0.75f, true);
	private static @Nullable NativeImage last;

	private SkinPixels() {
	}

	public static void keep(Identifier id, NativeImage image) {
		int w = image.getWidth();
		int h = image.getHeight();
		if (w > 1024 || h > 1024) {
			return;
		}
		int[] argb = new int[w * h + 1];
		argb[0] = w;
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				argb[1 + y * w + x] = image.getPixel(x, y);
			}
		}
		synchronized (KEPT) {
			KEPT.put(id, argb);
			if (KEPT.size() > LIMIT) {
				var oldest = KEPT.keySet().iterator();
				oldest.next();
				oldest.remove();
			}
		}
	}

	/** Only good until the next call (render thread): the image is built for the caller and closed here. */
	static @Nullable NativeImage get(Identifier id) {
		int[] argb;
		synchronized (KEPT) {
			argb = KEPT.get(id);
		}
		if (argb == null) {
			return null;
		}
		if (last != null) {
			last.close();
		}
		int w = argb[0];
		int h = (argb.length - 1) / w;
		last = new NativeImage(w, h, false);
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				last.setPixel(x, y, argb[1 + y * w + x]);
			}
		}
		return last;
	}
}
