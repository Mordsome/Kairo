package dev.mordo.kairo.voidfx;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.mordo.kairo.core.SettingHolder;
import dev.mordo.kairo.core.VoidPresets;
import dev.mordo.kairo.core.VoidSettings;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.gui.Toasts;
import dev.mordo.kairo.gui.menu.MenuScreen;
import dev.mordo.kairo.gui.menu.Page;
import dev.mordo.kairo.gui.menu.VoidVisualsPage;
import dev.mordo.kairo.gui.widgets.VisualCard;
import dev.mordo.kairo.hud.HudStyle;
import dev.mordo.kairo.part.EditionStyle;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.KineticNumbers;
import dev.mordo.kairo.render.Shapes;
import dev.mordo.kairo.render.VoidFx;
import dev.mordo.kairo.render.VoidLook;
import dev.mordo.kairo.render.VoidWorldFx;
import dev.mordo.kairo.render.background.VoidPanorama;
import dev.mordo.kairo.sound.UiSounds;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Kairo Void's side of shared code: the master switch, the HUD style, its Visuals page and its first-run choices. */
final class VoidStyle implements EditionStyle {
	@Override
	public boolean visualsOn() {
		return VoidSettings.INSTANCE.master.isOn();
	}

	@Override
	public boolean visualsLive() {
		return VoidSettings.INSTANCE.master.isOn();
	}

	@Override
	public void toggleVisuals() {
		var master = VoidSettings.INSTANCE.master;
		master.set(!master.isOn());
		Toasts.show(master.isOn() ? "Visuals on" : "Visuals off  ·  plain Minecraft", master.isOn() ? Theme.accent() : 0xFF9AA3AD);
		UiSounds.toggle(master.isOn());
	}

	@Override
	public HudStyle hudStyle() {
		return VoidSettings.INSTANCE.hudStyle.get();
	}

	@Override
	public boolean keyRipples() {
		return VoidSettings.INSTANCE.keyRipples.isOn();
	}

	@Override
	public boolean lightParticles() {
		return VoidSettings.INSTANCE.lightParticles.isOn();
	}

	@Override
	public boolean outlineReplaced() {
		return VoidWorldFx.overlayReplacesOutline();
	}

	@Override
	public @Nullable Page visualsPage(MenuScreen menu) {
		return new VoidVisualsPage(menu);
	}

	@Override
	public List<dev.mordo.kairo.api.HomeMenu.Item> searchItems(dev.mordo.kairo.gui.menu.MenuScreen menu) {
		return ((VoidVisualsPage) menu.visualsPage()).searchItems();
	}

	@Override
	public List<SettingHolder> shareHolders() {
		return List.of(VoidSettings.INSTANCE);
	}

	@Override
	public boolean replacesPanorama() {
		return VoidPanorama.replaces();
	}

	@Override
	public void requestPanorama() {
		VoidPanorama.request();
	}

	@Override
	public boolean energyBlades() {
		return VoidFx.energyBlades();
	}

	@Override
	public float bladeSize() {
		return VoidFx.bladeSize();
	}

	@Override
	public float bladeBrightness() {
		return VoidFx.bladeBrightness();
	}

	@Override
	public boolean lastWasCrit() {
		return VoidFx.lastWasCrit();
	}

	@Override
	public boolean kineticDamage(Entity target, float amount) {
		if (!KineticNumbers.active()) {
			return false;
		}
		KineticNumbers.add(target, amount, VoidFx.lastWasCrit());
		return true;
	}

	@Override
	public void lightBurst(Vec3 at) {
		VoidFx.crystalPop(at);
	}

	@Override
	public void glowShell(PoseStack poseStack, SubmitNodeCollector collector, PlayerModel model, AvatarRenderState state, int light, int overlay) {
		VoidLook.glowShell(poseStack, collector, model, state, light, overlay);
	}

	/** Look → Themes: the colour half of the eleven presets (colour, HUD style and corners, as VoidPresets.apply sets them). */
	@Override
	public List<dev.mordo.kairo.gui.look.Themes.Theme> builtInThemes() {
		List<dev.mordo.kairo.gui.look.Themes.Theme> themes = new ArrayList<>();
		for (VoidPresets.Preset p : VoidPresets.ALL) {
			themes.add(dev.mordo.kairo.gui.look.Themes.builtIn(VoidPresets.themeId(p), p.name(), VoidPresets.themeValues(p), "theme/" + VoidPresets.themeId(p)));
		}
		return themes;
	}

	@Override
	public List<dev.mordo.kairo.core.settings.Setting<?>> lookHudSettings() {
		return List.of(VoidSettings.INSTANCE.hudStyle, VoidSettings.INSTANCE.keyRipples);
	}

	@Override
	public List<String> themeKeys() {
		return List.of("void_visuals:hud_style", dev.mordo.kairo.gui.look.Themes.HUD_CORNERS);
	}

	@Override
	public List<Pick> welcomePresets() {
		List<Pick> picks = new ArrayList<>();
		for (VoidPresets.Preset p : VoidPresets.ALL) {
			picks.add(new Pick(p.name(), p.description(), () -> VoidPresets.active(p), () -> VoidPresets.apply(p),
				(g, x, y, w, h, a) -> dev.mordo.kairo.gui.pictures.Pictures.draw(g, dev.mordo.kairo.gui.pictures.VoidPictures.preset(p), x, y, w, h, VisualCard.ART_RADIUS, a),
				p.accent(), null));
		}
		return picks;
	}

	@Override
	public List<Pick> welcomeQuality() {
		var vs = VoidSettings.INSTANCE;
		var levels = VoidSettings.Quality.values();
		String[] lines = {"Light touches: your colour, glows and trails.", "A balance of looks and speed.",
			"Most effects, as they were designed.", "Everything on, as much as it goes."};
		String[] tags = {"RUNS ON ANY PC", "MOST PCS", "GOOD PCS", "STRONG PCS"};
		List<Pick> picks = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			var level = levels[i];
			picks.add(new Pick(level.label(), lines[i], () -> vs.quality.get() == level, () -> vs.chooseQuality(level), null, 0, tags[i]));
		}
		return picks;
	}

	/** Real pictures of each level's effects: the plain sky, the cosmic sky, sky wonders, then the lights in the air. */
	private static final String[] LEVEL_PICTURES = {"sky/vanilla", "sky/cosmic", "row/sky_wonders", "row/ambient_lights"};
	private int shownLevel = -1;
	private int lastLevel = -1;
	private long changedAt;

	@Override
	public void welcomeBackdrop(GuiGraphicsExtractor g, float x, float y, float w, float h, float a) {
		int level = VoidSettings.INSTANCE.quality.get().ordinal();
		if (level != shownLevel) {
			lastLevel = shownLevel;
			shownLevel = level;
			changedAt = System.nanoTime();
		}
		float k = Math.clamp((System.nanoTime() - changedAt) / 4.5e8f, 0, 1);
		if (lastLevel >= 0 && k < 1) {
			dev.mordo.kairo.gui.pictures.Pictures.draw(g, dev.mordo.kairo.gui.pictures.VoidPictures.full(LEVEL_PICTURES[Math.min(3, lastLevel)]), x, y, w, h, 0, a * 0.55f);
		}
		dev.mordo.kairo.gui.pictures.Pictures.draw(g, dev.mordo.kairo.gui.pictures.VoidPictures.full(LEVEL_PICTURES[Math.min(3, level)]), x, y, w, h, 0, a * 0.55f * (lastLevel < 0 ? 1 : k));
		Shapes.gradientRect(g, x, y, w, h, 0, Colors.argb(0.55f * a, 0x0A0A0C), Colors.argb(0.8f * a, 0x0A0A0C));
	}

	@Override
	public dev.mordo.kairo.gui.welcome.Intro intro() {
		return new VoidIntro();
	}
}
