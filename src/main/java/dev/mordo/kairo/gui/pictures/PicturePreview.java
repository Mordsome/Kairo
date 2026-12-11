package dev.mordo.kairo.gui.pictures;

import dev.mordo.kairo.gui.Previewable;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.function.Supplier;

/** A mod's preview that is a real picture (16:9, as big as fits), for mods that change the whole world. */
public final class PicturePreview implements Previewable {
	private final Supplier<String> key;

	public PicturePreview(String key) {
		this(() -> key);
	}

	public PicturePreview(Supplier<String> key) {
		this.key = key;
	}

	@Override
	public void drawPreview(GuiGraphicsExtractor g, float cx, float cy, float maxW, float maxH, float unit) {
		float w = Math.min(maxW, maxH * 16 / 9f);
		float h = w * 9 / 16f;
		Pictures.draw(g, key.get(), cx - w / 2, cy - h / 2, w, h, 8, 1);
	}

	@Override
	public float previewHeight() {
		return 170;
	}
}
