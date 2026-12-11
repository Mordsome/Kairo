package dev.mordo.kairo.gui.menu;

import dev.mordo.kairo.core.GameVisuals;
import dev.mordo.kairo.core.settings.EnumSetting;
import dev.mordo.kairo.gui.Icon;
import dev.mordo.kairo.gui.pictures.Pictures;
import dev.mordo.kairo.gui.widgets.PickTile;

import java.util.ArrayList;
import java.util.List;

/**
 * The choice tiles of Visuals' in-game sections (Kairo's sections and Kairo Void's rows). Each tile is a real
 * picture of that choice in game, taken by the picture test; sound packs are sounds, so they get an icon.
 */
public final class VisualsArt {
	private VisualsArt() {
	}

	/** One picture tile per value of an enum setting. */
	private static <E extends Enum<E> & EnumSetting.Labeled> List<PickTile> pictures(String kind, EnumSetting<E> setting, E[] values) {
		List<PickTile> tiles = new ArrayList<>();
		for (E value : values) {
			tiles.add(PickTile.picture(value.label(), Pictures.key(kind, value), () -> setting.get() == value, () -> setting.set(value)));
		}
		return tiles;
	}

	public static List<PickTile> swingTiles() {
		return pictures("swing", GameVisuals.INSTANCE.swingStyle, GameVisuals.SwingStyle.values());
	}

	public static List<PickTile> inspectTiles() {
		return pictures("inspect", GameVisuals.INSTANCE.inspectStyle, GameVisuals.InspectStyle.values());
	}

	public static List<PickTile> miningTiles() {
		return pictures("mining", GameVisuals.INSTANCE.miningStyle, GameVisuals.MiningStyle.values());
	}

	public static List<PickTile> filterTiles() {
		return pictures("filter", GameVisuals.INSTANCE.filter, GameVisuals.Filter.values());
	}

	public static List<PickTile> hitTiles() {
		return pictures("hit", GameVisuals.INSTANCE.hitBurst, GameVisuals.HitBurst.values());
	}

	public static List<PickTile> projectileTiles() {
		return pictures("projectile", GameVisuals.INSTANCE.projectileTrail, GameVisuals.ProjectileTrail.values());
	}

	public static List<PickTile> soundPackTiles() {
		List<PickTile> tiles = new ArrayList<>();
		var hits = dev.mordo.kairo.core.ModuleManager.get(dev.mordo.kairo.mods.HitSounds.class);
		for (dev.mordo.kairo.mods.HitSounds.Pack p : dev.mordo.kairo.mods.HitSounds.Pack.values()) {
			tiles.add(PickTile.icon(p.label(), p == dev.mordo.kairo.mods.HitSounds.Pack.NONE ? Icon.CLOSE : Icon.VOLUME, 0xFFE6EEF6,
				() -> hits.pack.get() == p, () -> hits.pack.set(p)));
		}
		return tiles;
	}

	public static List<PickTile> killTiles() {
		return pictures("kill", GameVisuals.INSTANCE.killEffect, GameVisuals.KillEffect.values());
	}

	public static List<PickTile> shineTiles() {
		return pictures("shine", GameVisuals.INSTANCE.heldShine, GameVisuals.HeldShine.values());
	}

	public static List<PickTile> glintTiles() {
		return pictures("glint", GameVisuals.INSTANCE.glintColor, GameVisuals.GlintColor.values());
	}

	public static List<PickTile> jumpTiles() {
		return pictures("jump", GameVisuals.INSTANCE.jumpEffect, GameVisuals.JumpEffect.values());
	}

	public static List<PickTile> explosionTiles() {
		return pictures("explosion", GameVisuals.INSTANCE.explosionStyle, GameVisuals.ExplosionStyle.values());
	}
}
