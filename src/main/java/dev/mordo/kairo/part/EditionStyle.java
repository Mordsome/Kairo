package dev.mordo.kairo.part;

import dev.mordo.kairo.core.SettingHolder;
import dev.mordo.kairo.gui.menu.MenuScreen;
import dev.mordo.kairo.gui.menu.Page;
import dev.mordo.kairo.hud.HudStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * What Kairo Void's part adds to shared code: its master switch, its HUD style, its Visuals page and a few looks.
 * Every default here is plain Kairo's, so shared code reads {@link PartHooks#style} without naming a Void class.
 */
public interface EditionStyle {
	/** A picture card on the first-run setup (a preset, a quality level). */
	record Pick(String name, String description, BooleanSupplier chosen, Runnable apply, @Nullable Art art, int color, @Nullable String tag) {
		public Pick(String name, String description, BooleanSupplier chosen, Runnable apply, @Nullable Art art) {
			this(name, description, chosen, apply, art, 0, null);
		}
	}

	@FunctionalInterface
	interface Art {
		void draw(GuiGraphicsExtractor g, float x, float y, float w, float h, float alpha);
	}

	/** True when Void's own visuals draw: its master switch (J) is on. Never in plain Kairo. */
	default boolean visualsOn() {
		return false;
	}

	/** True when the shared in-game visuals run: always in Kairo, unless switched off with Void's master switch. */
	default boolean visualsLive() {
		return true;
	}

	/** Void's master switch (J). */
	default void toggleVisuals() {
	}

	default HudStyle hudStyle() {
		return HudStyle.CLASSIC;
	}

	/** Keystrokes: keys pop and ripple when pressed. */
	default boolean keyRipples() {
		return false;
	}

	/** Light particles: some of Minecraft's particles drawn as light. */
	default boolean lightParticles() {
		return false;
	}

	/** Void's block overlay takes the place of the block outline. */
	default boolean outlineReplaced() {
		return false;
	}

	/** Void's own Visuals page, or null for Kairo's. */
	default @Nullable Page visualsPage(MenuScreen menu) {
		return null;
	}

	/** Things a home menu's search finds besides pages and mods (Void: every visual and its parts). */
	default List<dev.mordo.kairo.api.HomeMenu.Item> searchItems(MenuScreen menu) {
		return List.of();
	}

	/** Extra settings a share code ("look code") carries. */
	default List<SettingHolder> shareHolders() {
		return List.of();
	}

	/** Void's drawn space scene replaces the panorama (menus without a world). */
	default boolean replacesPanorama() {
		return false;
	}

	default void requestPanorama() {
	}

	/** Energy blades: Void's swing look, drawn by the hand animations. */
	default boolean energyBlades() {
		return false;
	}

	default float bladeSize() {
		return 1;
	}

	default float bladeBrightness() {
		return 1;
	}

	/** Whether the last hit was a critical hit (for damage numbers). */
	default boolean lastWasCrit() {
		return false;
	}

	/** Void's own damage numbers: true when they took this one. */
	default boolean kineticDamage(Entity target, float amount) {
		return false;
	}

	/** A burst of light, for effects that end in one (a pearl landing, an implosion). */
	default void lightBurst(Vec3 at) {
	}

	/** "Your look: Glow": a glowing shell round your own player. */
	default void glowShell(com.mojang.blaze3d.vertex.PoseStack poseStack, net.minecraft.client.renderer.SubmitNodeCollector collector,
						   net.minecraft.client.model.player.PlayerModel model, net.minecraft.client.renderer.entity.state.AvatarRenderState state,
						   int light, int overlay) {
	}

	/** First-run setup: whole looks to pick from. */
	/** Look → Themes: this edition's own themes (plain Kairo has one, Kairo's own look). */
	default List<dev.mordo.kairo.gui.look.Themes.Theme> builtInThemes() {
		return List.of(dev.mordo.kairo.gui.look.Themes.builtIn("kairo", "Kairo", java.util.Map.of(), "theme/kairo"));
	}

	/** Look → Colour: this edition's own colour settings (Kairo Void: none beyond the client's). */
	default List<dev.mordo.kairo.core.settings.Setting<?>> lookColourSettings() {
		return List.of();
	}

	/** Look → HUD: this edition's own HUD look settings (Kairo Void: Glowing HUD and Keystroke ripples). */
	default List<dev.mordo.kairo.core.settings.Setting<?>> lookHudSettings() {
		return List.of();
	}

	/** Theme values this edition adds to the client ones (Kairo Void: its HUD style and the HUD's corners). */
	default List<String> themeKeys() {
		return List.of();
	}

	default List<Pick> welcomePresets() {
		return List.of();
	}

	/** First-run setup: how much effect (art drawn by the setup). */
	default List<Pick> welcomeQuality() {
		return List.of();
	}

	/** The first-start intro: Kairo's, or Kairo Void's own. */
	default dev.mordo.kairo.gui.welcome.Intro intro() {
		return new dev.mordo.kairo.gui.welcome.KairoIntro();
	}

	/** First-run setup: what runs behind the "How much effect?" cards. */
	default void welcomeBackdrop(GuiGraphicsExtractor g, float x, float y, float w, float h, float alpha) {
	}
}
