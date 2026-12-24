package dev.mordo.kairo.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.function.Supplier;

/**
 * A texture made from an image Kairo holds, that can be painted on and uploaded again. Each Minecraft version has its
 * own: this is 26.3's, a {@link DynamicTexture}. Both have the same methods, so shared code can't tell them apart.
 */
public final class KairoTexture extends DynamicTexture {
	/** Takes the image: it's closed together with the texture. */
	public KairoTexture(Supplier<String> label, NativeImage image) {
		super(label, image);
	}

	/** Smooth when it's drawn smaller or larger than it is, instead of Minecraft's sharp pixels. */
	public KairoTexture smooth() {
		this.sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
		return this;
	}

	/** Puts it into the game's textures under this name. One that was there is closed. */
	public void register(Identifier id) {
		Minecraft.getInstance().getTextureManager().register(id, this);
	}

	/** Takes the texture with this name out of the game's textures and closes it. */
	public static void release(Identifier id) {
		Minecraft.getInstance().getTextureManager().release(id);
	}

	/** What the game has under this name now: the same object until the texture is replaced. */
	public static Object current(Identifier id) {
		return Minecraft.getInstance().getTextureManager().getTexture(id);
	}

	/** The image behind a texture (a downloaded skin, say), or null if there is none to read. Don't close it. */
	public static @Nullable NativeImage pixels(Identifier id, Object texture) {
		return texture instanceof DynamicTexture dynamic ? dynamic.getPixels() : null;
	}

	public static GpuTexture gpu(Identifier id) {
		return Minecraft.getInstance().getTextureManager().getTexture(id).getTexture();
	}

	public static GpuTexture gpu(TextureAtlas atlas) {
		return atlas.getTexture();
	}

	/** Copies the whole image into a texture, with its top left corner at (x, y). */
	public static void write(NativeImage image, GpuTexture texture, int x, int y) {
		RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, image, 0, 0, x, y);
	}
}
