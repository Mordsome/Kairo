package dev.mordo.kairo.api;

import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.Edition;
import dev.mordo.kairo.core.GameVisuals;
import dev.mordo.kairo.core.ModuleManager;
import dev.mordo.kairo.core.keybinds.Keybind;
import dev.mordo.kairo.mods.HitSounds;
import dev.mordo.kairo.part.Parts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Parts of Kairo that plain Kairo only has with an addon (since 0.4.0). Since 0.5.0 the code itself is in the addon
 * (see {@link dev.mordo.kairo.part.KairoPart}); while it's missing, its settings are locked to "off" and hidden. The
 * player's own choices are kept, so they come back as they were once the addon is installed. Kairo Void has
 * Animations and Combat Effects built in; Music is an addon in both editions.
 */
public enum Features {
	/** Attack, mining and inspect animations, the swing trail, held item looks and the shimmer colour. */
	ANIMATIONS("animations", "Animations addon"),
	/** Hit particles, kill effects, the edge flash, damage numbers and the sound packs. */
	COMBAT_EFFECTS("combat-effects", "Combat Effects addon"),
	/** Now Playing, the Music Visualiser and the music emotes. */
	MUSIC("music", "Music addon");

	public final String id;
	public final String addonName;

	Features(String id, String addonName) {
		this.id = id;
		this.addonName = addonName;
	}

	/** True when this part's code is loaded (built into Kairo Void, or its addon is installed). */
	public boolean has() {
		return Parts.has(id);
	}

	/**
	 * An old unlock-only addon (Animations 1.0.0, Combat Effects 1.0.0) asked to turn this on. Since 0.5.0 that needs the
	 * addon's code, so nothing is turned on: it's ignored, and one toast asks to update the addon.
	 */
	static void unlock(String id) {
		for (Features feature : values()) {
			if (feature.id.equals(id.toLowerCase(Locale.ROOT))) {
				if (!feature.has()) {
					Parts.outdated(feature.addonName);
				}
				return;
			}
		}
		throw new IllegalArgumentException("Unknown Kairo feature '" + id + "'");
	}

	/** Locks the settings of each feature to "off" unless it's there. Called once while Kairo starts, before addons load. */
	public static void lockSettings() {
		GameVisuals v = GameVisuals.INSTANCE;
		v.swingStyle.lockedUnless(ANIMATIONS::has, GameVisuals.SwingStyle.VANILLA);
		v.miningStyle.lockedUnless(ANIMATIONS::has, GameVisuals.MiningStyle.VANILLA);
		v.inspectStyle.lockedUnless(ANIMATIONS::has, v.inspectStyle.getDefault());
		v.inspectKey.lockedUnless(ANIMATIONS::has, Keybind.NONE);
		v.swingDuration.lockedUnless(ANIMATIONS::has, v.swingDuration.getDefault());
		v.miningDuration.lockedUnless(ANIMATIONS::has, v.miningDuration.getDefault());
		v.swingTrail.lockedUnless(ANIMATIONS::has, false);
		v.swingTrailRainbow.lockedUnless(ANIMATIONS::has, false);
		v.heldShine.lockedUnless(ANIMATIONS::has, GameVisuals.HeldShine.NONE);
		v.glintColor.lockedUnless(ANIMATIONS::has, GameVisuals.GlintColor.VANILLA);
		v.glintCustom.lockedUnless(ANIMATIONS::has, v.glintCustom.getDefault());

		v.hitBurst.lockedUnless(COMBAT_EFFECTS::has, GameVisuals.HitBurst.NONE);
		v.hitAmount.lockedUnless(COMBAT_EFFECTS::has, v.hitAmount.getDefault());
		v.killEffect.lockedUnless(COMBAT_EFFECTS::has, GameVisuals.KillEffect.NONE);
		v.killSound.lockedUnless(COMBAT_EFFECTS::has, false);
		v.hitFlash.lockedUnless(COMBAT_EFFECTS::has, false);
		v.damageNumbers.lockedUnless(COMBAT_EFFECTS::has, false);
		HitSounds sounds = ModuleManager.get(HitSounds.class);
		sounds.pack.lockedUnless(COMBAT_EFFECTS::has, HitSounds.Pack.NONE);
		sounds.packVolume.lockedUnless(COMBAT_EFFECTS::has, sounds.packVolume.getDefault());
	}

	/**
	 * Once: a pop-up saying what became an addon and isn't installed (plain Kairo: Animations, Combat Effects and Music;
	 * Kairo Void: Music). Players who never used them lose nothing; players who did get them back as they were by
	 * installing the addon. Players who saw 0.4's notice only hear about Music.
	 */
	public static void noticeOnce() {
		ClientSettings s = ClientSettings.INSTANCE;
		if (s.musicNoticeShown.isOn()) {
			return;
		}
		if (!s.onboarded.isOn()) {
			// A brand-new player had nothing to lose (and it would cover the first start).
			s.musicNoticeShown.set(true);
			s.addonsNoticeShown.set(true);
			return;
		}
		boolean oldNotice = Edition.isVoid() || s.addonsNoticeShown.isOn();
		boolean effects = !oldNotice && (!ANIMATIONS.has() || !COMBAT_EFFECTS.has());
		boolean music = !MUSIC.has();
		if (!effects && !music) {
			return;
		}
		s.musicNoticeShown.set(true);
		s.addonsNoticeShown.set(true);
		Minecraft mc = Minecraft.getInstance();
		String title = effects && music ? "Animations, kill effects and music are addons now"
			: effects ? "Animations and kill effects are addons now" : "Music is an addon now";
		String line = effects && music ? "Get Animations, Combat Effects and Music in the Kairo Launcher (Addons)"
			: effects ? "Get the Animations and Combat Effects addons in the Kairo Launcher (Addons)"
			: "Now Playing, Music Visualiser and music emotes: get the Music addon in the Kairo Launcher (Addons)";
		SystemToast.add(mc.gui.toastManager(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION, Component.literal(title), Component.literal(line));
	}
}
