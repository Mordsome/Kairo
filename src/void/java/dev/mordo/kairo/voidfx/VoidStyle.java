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

	@Override
	public List<Pick> welcomePresets() {
		List<Pick> picks = new ArrayList<>();
		String[] names = {"Void", "Frostbite", "Hellfire", "Nebula", "Sakura", "Retrowave", "Abyssal", "Clean"};
		for (String name : names) {
			for (VoidPresets.Preset p : VoidPresets.ALL) {
				if (p.name().equals(name)) {
					picks.add(new Pick(p.name(), p.description(), () -> VoidPresets.active(p), () -> VoidPresets.apply(p),
						(g, x, y, w, h, a) -> dev.mordo.kairo.gui.pictures.Pictures.draw(g, dev.mordo.kairo.gui.pictures.VoidPictures.preset(p), x, y, w, h, VisualCard.ART_RADIUS, a)));
				}
			}
		}
		return picks;
	}

	@Override
	public List<Pick> welcomeQuality() {
		var vs = VoidSettings.INSTANCE;
		var levels = VoidSettings.Quality.values();
		String[] lines = {"Blades and flashes, a light sky. For older PCs", "Shockwaves, hit-stop and the cosmic sky",
			"Adds the planet, aurora and shooting stars", "Everything, turned up: deeper fog, brighter blades"};
		List<Pick> picks = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			var level = levels[i];
			picks.add(new Pick(level.label(), lines[i], () -> vs.quality.get() == level, () -> vs.quality.set(level), null));
		}
		return picks;
	}

	/** A dimmed atmosphere scene that changes every few seconds. */
	@Override
	public void welcomeBackdrop(GuiGraphicsExtractor g, float x, float y, float w, float h, float a) {
		var all = VoidSettings.Atmosphere.values();
		double t = System.currentTimeMillis() / 3500.0;
		int i = (int) Math.floor(t) % (all.length - 1) + 1;
		int next = i % (all.length - 1) + 1;
		float k = (float) Math.clamp((t - Math.floor(t) - 0.8) / 0.2, 0, 1);
		dev.mordo.kairo.gui.pictures.Pictures.draw(g, dev.mordo.kairo.gui.pictures.Pictures.key("atmosphere", all[i]), x, y, w, h, VisualCard.ART_RADIUS, a * 0.6f * (1 - k));
		if (k > 0) {
			dev.mordo.kairo.gui.pictures.Pictures.draw(g, dev.mordo.kairo.gui.pictures.Pictures.key("atmosphere", all[next]), x, y, w, h, VisualCard.ART_RADIUS, a * 0.6f * k);
		}
		Shapes.rect(g, x, y, w, h, VisualCard.ART_RADIUS, Colors.argb(0.45f * a, 0x000000));
	}
}
