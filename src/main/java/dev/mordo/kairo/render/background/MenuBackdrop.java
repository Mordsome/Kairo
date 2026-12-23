package dev.mordo.kairo.render.background;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.api.Addons;
import dev.mordo.kairo.api.MenuBackdrops;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.KairoPipelines;
import dev.mordo.kairo.render.Shapes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.MappableRingBuffer;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * A background on a menu that normally shows the world: drawn once a frame into a picture the size of the screen, which a
 * window wears (like looking through it) or which covers the whole screen. Nothing here runs unless an addon asks for it
 * ({@link MenuBackdrops}) and such a menu is open.
 */
public final class MenuBackdrop {
	private static final float FADE_SECONDS = 0.35f;

	private static @Nullable TextureTarget sheet;
	/** What the sheet shows, and what the menus of this frame asked for. */
	private static @Nullable String drawn;
	private static @Nullable String wanted;
	private static float whole;
	private static long lastDrawn;
	private static float fade;
	private static @Nullable PictureSlot picture;
	private static @Nullable MappableRingBuffer blend;
	private static boolean failed;

	private MenuBackdrop() {
	}

	/** The background for a page of Kairo's menu, or null. */
	public static @Nullable String page(String page) {
		return resolve(Addons.menuBackdrop(m -> m.page(page)));
	}

	public static @Nullable String inWorld(Screen screen) {
		return Minecraft.getInstance().level == null ? null : resolve(Addons.menuBackdrop(m -> m.inWorld(screen)));
	}

	public static boolean wholeScreen() {
		return Boolean.TRUE.equals(Addons.menuBackdrop(MenuBackdrops::wholeScreen));
	}

	/** Only what can be drawn at any moment: an addon's background, or a picture or GIF of the player's. */
	private static @Nullable String resolve(@Nullable String id) {
		if (id == null || failed) {
			return null;
		}
		String real = id.equals(MenuBackdrops.MAIN) ? MenuBackground.mainChoice() : id;
		return real.startsWith("image:") || Addons.backdrop(real) != null ? real : null;
	}

	/** Asks for {@code id} this frame; returns how far it has faded in (0: nothing to show yet). */
	private static float request(String id) {
		RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
		if (sheet == null) {
			sheet = new TextureTarget("Kairo menu backdrop", main.width, main.height, GpuFormat.RGBA8_UNORM, null);
			drawn = null;
		} else if (sheet.width != main.width || sheet.height != main.height) {
			sheet.resize(main.width, main.height);
			drawn = null;
		}
		wanted = id;
		return id.equals(drawn) ? fade * fade * (3 - 2 * fade) : 0;
	}

	/** Over the whole screen, under the menu: covers the world and the HUD. GUI space. */
	public static void whole(GuiGraphicsExtractor g, String id, float opacity) {
		float a = request(id) * opacity;
		whole = Math.max(whole, a);
		if (a <= 0.002f) {
			return;
		}
		Shapes.screenImage(g, sheet.getColorTextureView(), 0, 0, g.guiWidth(), g.guiHeight(), 0, a, false);
		g.fill(0, 0, g.guiWidth(), g.guiHeight(), Colors.argb(ClientSettings.INSTANCE.backgroundDim.floatValue() * a, 0));
	}

	/** On a window: the background as if the window were clear, with the window's own colour over it. */
	public static void window(GuiGraphicsExtractor g, String id, float x, float y, float w, float h, float radius, float opacity) {
		float a = request(id) * opacity;
		if (a <= 0.002f) {
			return;
		}
		Float clear = Addons.menuBackdrop(MenuBackdrops::clearness);
		Shapes.screenImage(g, sheet.getColorTextureView(), x, y, w, h, radius, a, true);
		float tint = 1 - Math.clamp(clear == null ? 0.5f : clear, 0f, 1f);
		int colour = Theme.glassTint();
		int text = Theme.text(1, 1);
		if (((text >> 16 & 0xFF) * 3 + (text >> 8 & 0xFF) * 6 + (text & 0xFF)) / 10 < 110) {
			// A look with dark text (Kairo 98): a light window, and never clear enough to lose the text.
			colour = 0xFFD0D0D0;
			tint = Math.max(tint, 0.62f);
		}
		Shapes.rect(g, x, y, w, h, radius, Colors.withAlpha(colour, tint * a), 0, 0);
	}

	// ---- drawing (render thread, right before the GUI) ----

	public static void renderIfRequested() {
		String id = wanted;
		float cover = whole;
		wanted = null;
		whole = 0;
		if (id != null && sheet != null) {
			try {
				render(id, sheet.getColorTextureView());
				if (cover > 0.002f) {
					cover(cover); // so glass on top of it blurs the background, not the world
				}
			} catch (Throwable t) {
				failed = true;
				Kairo.LOGGER.error("Backgrounds on menus failed; they are off until the next start", t);
			}
		}
		Backdrops.MENU.endFrame();
		Backdrops.WINDOW.endFrame();
	}

	private static void render(String id, GpuTextureView target) {
		long now = System.nanoTime();
		float real = Math.clamp((now - lastDrawn) / 1e9f, 0.001f, 0.1f);
		if (!id.equals(drawn) || now - lastDrawn > 1_000_000_000L) {
			drawn = id;
			fade = 0;
			closePicture();
		}
		lastDrawn = now;
		boolean ready;
		if (id.startsWith("image:")) {
			if (picture == null) {
				picture = new PictureSlot(MenuBackground.folder().resolve(id.substring(6)));
			}
			ready = picture.update();
			if (ready) {
				MenuBackground.drawPicture(target, sheet.width / (float) sheet.height, picture.texture().getTextureView(), picture.aspect(), picture.readableDim());
			}
		} else if (Backdrops.MENU.drewNow(id)) {
			Backdrops.MENU.again(id, target); // the main menu shows the same one behind: one moment, drawn twice
			ready = Backdrops.MENU.shownNow() > 0.9f;
		} else {
			Backdrops.WINDOW.show(id, target, sheet.width, sheet.height, true);
			ready = Backdrops.WINDOW.shownNow() > 0;
		}
		if (ready) {
			fade = Math.min(1, fade + real / FADE_SECONDS);
		}
	}

	private static void cover(float opacity) {
		GpuTextureView main = Minecraft.getInstance().gameRenderer.mainRenderTarget().getColorTextureView();
		if (main == null) {
			return;
		}
		if (blend == null) {
			blend = new MappableRingBuffer(() -> "Kairo menu backdrop blend", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE, 16);
		}
		GpuBuffer buffer = blend.currentBuffer();
		try (GpuBufferSlice.MappedView view = buffer.map(false, true)) {
			Std140Builder.intoBuffer(view.data()).putVec4(opacity, 0, 0, 0);
		}
		try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Kairo menu backdrop", main, Optional.empty())) {
			pass.setPipeline(RenderSystem.getCompiledPipeline(KairoPipelines.FX_BLEND));
			RenderSystem.bindDefaultUniforms(pass);
			pass.setUniform("InSampler", sheet.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
			pass.setUniform("BlendConfig", buffer);
			pass.draw(3, 1, 0, 0);
		}
		blend.rotate();
	}

	/** Every client tick: a while without such a menu (you're playing) means nothing kept in memory. */
	public static void tick() {
		if (sheet != null && System.nanoTime() - lastDrawn > 5_000_000_000L && wanted == null) {
			sheet.destroyBuffers();
			sheet = null;
			drawn = null;
			closePicture();
		}
	}

	private static void closePicture() {
		if (picture != null) {
			picture.close();
			picture = null;
		}
	}
}
