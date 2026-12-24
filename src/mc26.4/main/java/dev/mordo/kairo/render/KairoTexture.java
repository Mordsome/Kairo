package dev.mordo.kairo.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * A texture made from an image Kairo holds, that can be painted on and uploaded again. Each Minecraft version has its
 * own: 26.4 has no DynamicTexture any more, so this keeps the image next to the game's {@link TextureResources}. Both
 * have the same methods, so shared code can't tell them apart.
 */
public final class KairoTexture implements TextureHandle, AutoCloseable {
	/** The game never closes a texture that was handed to it, so the ones that are in use are kept here. */
	private static final Map<Identifier, KairoTexture> REGISTERED = new HashMap<>();

	private final NativeImage pixels;
	private final TextureResources resources;
	private GpuSampler sampler;
	private boolean closed;

	/** Takes the image: it's closed together with the texture. */
	public KairoTexture(Supplier<String> label, NativeImage image) {
		this.pixels = image;
		this.resources = TextureResources.from2dImage(label, image);
		this.sampler = this.resources.sampler();
	}

	/** Smooth when it's drawn smaller or larger than it is, instead of Minecraft's sharp pixels. */
	public KairoTexture smooth() {
		this.sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
		return this;
	}

	public NativeImage getPixels() {
		return this.pixels;
	}

	/** Sends the image to the graphics card again, after painting on it. */
	public void upload() {
		if (!this.closed) {
			write(this.pixels, this.resources.texture(), 0, 0);
		}
	}

	public GpuTextureView getTextureView() {
		return this.resources.textureView();
	}

	@Override
	public GpuTextureView textureView() {
		return this.resources.textureView();
	}

	@Override
	public GpuSampler sampler() {
		return this.sampler;
	}

	@Override
	public void close() {
		if (!this.closed) {
			this.closed = true;
			this.pixels.close();
			this.resources.close();
		}
	}

	/** Puts it into the game's textures under this name. One that was there is closed. */
	public void register(Identifier id) {
		Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(this, this.resources::dumpContents));
		KairoTexture old = REGISTERED.put(id, this);
		if (old != null && old != this) {
			old.close();
		}
	}

	/** Takes the texture with this name out of the game's textures and closes it. */
	public static void release(Identifier id) {
		Minecraft.getInstance().getTextureManager().release(id);
		KairoTexture old = REGISTERED.remove(id);
		if (old != null) {
			old.close();
		}
	}

	/** What the game has under this name now: the same object until the texture is replaced. */
	public static Object current(Identifier id) {
		return Minecraft.getInstance().getTextureManager().getTexture(id);
	}

	/** The image behind a texture (a downloaded skin, say), or null if there is none to read. Don't close it. */
	public static @Nullable NativeImage pixels(Identifier id, Object texture) {
		return texture instanceof KairoTexture ours ? ours.pixels : SkinPixels.get(id);
	}

	public static GpuTexture gpu(Identifier id) {
		return Minecraft.getInstance().getTextureManager().getTexture(id).textureView().texture();
	}

	public static GpuTexture gpu(TextureAtlas atlas) {
		return atlas.getTexture().texture();
	}

	/** Copies the whole image into a texture, with its top left corner at (x, y). */
	public static void write(NativeImage image, GpuTexture texture, int x, int y) {
		image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture, 0, 0, x, y);
	}
}
