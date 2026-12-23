package dev.mordo.kairo.core;

import dev.mordo.kairo.core.VoidSettings.CloudStyle;
import dev.mordo.kairo.core.VoidSettings.CompanionStyle;
import dev.mordo.kairo.core.VoidSettings.ElytraTrail;
import dev.mordo.kairo.core.VoidSettings.MoonStyle;
import dev.mordo.kairo.core.VoidSettings.Quality;
import dev.mordo.kairo.core.VoidSettings.TrailStyle;
import dev.mordo.kairo.core.VoidSettings.XpStyle;
import dev.mordo.kairo.core.settings.Setting;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * Kairo Void's effect levels (Low, Medium, High, Insane): what each one sets, in one list. The quick buttons at the top
 * of Visuals, the check that tells whether your settings still match the level, and the Presets page all read it, so
 * they can't disagree.
 *
 * <p>Two kinds of entry. <b>Core</b> ones are what the level is: change one yourself and the level turns Custom.
 * <b>Extra</b> ones are set when you pick the level (with the buttons or the Presets page), and changing one turns the
 * level Custom too, but they aren't checked against it.
 */
public final class VoidLevels {
	/** How one setting follows the level. */
	public enum Kind {
		/** Set to the level's value. */
		SET,
		/** A style: back to {@code off} when the level doesn't want it; when it does, your own style stays, or {@code on}. */
		STYLE,
		/** Insane's own visuals: put on by it, and taken off by another level if Insane had put them on (yours stay). */
		INSANE_ONLY,
		/** Only one style is the level's: it's set when wanted and taken away again when not, any other style stays. */
		OWN_STYLE
	}

	/**
	 * One setting and its value at each level. {@code core}: part of what the level is (checked). For a style,
	 * {@code value} is the style it puts on, {@code off} the one for "none", and {@code wanted} says at which levels.
	 */
	public record Entry<T>(Setting<T> setting, boolean core, Kind kind, Function<Quality, T> value, @Nullable T off,
						   java.util.function.Predicate<Quality> wanted) {
		/** What picking the level does to this setting now ({@code null}: it leaves it as you have it). */
		public @Nullable T result(Quality q) {
			T now = setting.getNormal();
			return switch (kind) {
				case SET -> value.apply(q);
				case STYLE -> !wanted.test(q) ? off : now.equals(off) ? value.apply(q) : null;
				case INSANE_ONLY -> wanted.test(q) ? value.apply(q) : fromInsane().contains(setting.id()) ? off : null;
				case OWN_STYLE -> wanted.test(q) ? now.equals(off) ? value.apply(q) : null : now.equals(value.apply(q)) ? off : null;
			};
		}

		void apply(Quality q) {
			T v = result(q);
			if (v != null) {
				setting.set(v);
			}
		}

		boolean matches(Quality q) {
			T want = value.apply(q);
			T now = setting.getNormal();
			if (want instanceof Double d && now instanceof Double n) {
				return Math.abs(d - n) < 0.01;
			}
			return want.equals(now);
		}
	}

	private static @Nullable List<Entry<?>> all;
	private VoidLevels() {
	}

	private static Entry<Boolean> insaneOnly(Setting<Boolean> setting) {
		return new Entry<>(setting, false, Kind.INSANE_ONLY, q -> true, false, VoidLevels::insane);
	}

	/** The visuals Insane put on that weren't on before, remembered with the settings (also once the level is Custom). */
	private static Set<String> fromInsane() {
		return new LinkedHashSet<>(List.of(VoidSettings.INSTANCE.insaneAdded.get().split(",")));
	}

	private static void remember(Set<String> ids) {
		ids.remove("");
		VoidSettings.INSTANCE.insaneAdded.set(String.join(",", ids));
	}

	/** You changed this one yourself: it's yours now, and no level takes it off. */
	static void changedByPlayer(Setting<?> setting) {
		Set<String> ids = fromInsane();
		if (ids.remove(setting.id())) {
			remember(ids);
		}
	}

	private static boolean medium(Quality q) {
		return q.ordinal() >= Quality.MEDIUM.ordinal() && q != Quality.CUSTOM;
	}

	private static boolean high(Quality q) {
		return q.ordinal() >= Quality.HIGH.ordinal() && q != Quality.CUSTOM;
	}

	private static boolean insane(Quality q) {
		return q == Quality.INSANE;
	}

	private static <T> Entry<T> core(Setting<T> setting, Function<Quality, T> value) {
		return new Entry<>(setting, true, Kind.SET, value, null, q -> true);
	}

	private static <T> Entry<T> extra(Setting<T> setting, Function<Quality, T> value) {
		return new Entry<>(setting, false, Kind.SET, value, null, q -> true);
	}

	private static <T> Entry<T> style(Setting<T> setting, T off, T on, java.util.function.Predicate<Quality> wanted) {
		return new Entry<>(setting, false, Kind.STYLE, q -> on, off, wanted);
	}

	/** Every entry, in the order they're set. */
	public static List<Entry<?>> entries() {
		return entries(VoidSettings.INSTANCE);
	}

	/** The same, for VoidSettings while it is still being made (INSTANCE isn't set yet). */
	static List<Entry<?>> entries(VoidSettings s) {
		if (all == null) {
			List<Entry<?>> list = new ArrayList<>();
			// Core: what the level is.
			list.add(core(s.slashes, q -> true));
			list.add(core(s.shockwaves, VoidLevels::medium));
			list.add(core(s.targetFlash, q -> true));
			list.add(core(s.hitStop, VoidLevels::medium));
			list.add(core(s.totemBlast, q -> true));
			list.add(core(s.cosmicSky, VoidLevels::medium));
			list.add(core(s.planet, VoidLevels::high));
			list.add(core(s.shootingStars, VoidLevels::high));
			list.add(core(s.aurora, VoidLevels::high));
			list.add(core(s.sunsets, q -> true));
			list.add(core(s.depthFog, q -> q == Quality.LOW ? 0.0 : insane(q) ? 0.75 : high(q) ? 0.5 : 0.3));
			list.add(core(s.slashGlow, q -> insane(q) ? 1.3 : q == Quality.LOW ? 0.7 : 1.0));
			// Extra: set when you pick the level.
			list.add(extra(s.shieldFlare, VoidLevels::medium));
			list.add(extra(s.bowCharge, VoidLevels::medium));
			list.add(extra(s.xpStyle, q -> !medium(q) ? XpStyle.VANILLA : insane(q) ? XpStyle.STARS : XpStyle.MOTES));
			list.add(extra(s.xpLevelRing, VoidLevels::medium));
			list.add(extra(s.maceSlam, VoidLevels::high));
			list.add(extra(s.netherGlow, VoidLevels::high));
			list.add(extra(s.endGlow, VoidLevels::high));
			list.add(style(s.moonStyle, MoonStyle.VANILLA, MoonStyle.CRESCENT, VoidLevels::high));
			list.add(extra(s.cloudStyle, q -> !high(q) ? CloudStyle.VANILLA : insane(q) ? CloudStyle.NEON : CloudStyle.GLOW));
			list.add(extra(s.constellations, VoidLevels::high));
			list.add(extra(s.skyKillRipple, VoidLevels::high));
			list.add(extra(s.skyTotemGlow, VoidLevels::high));
			list.add(style(s.elytraTrail, ElytraTrail.NONE, ElytraTrail.RIBBONS, VoidLevels::high));
			list.add(extra(s.teleportWarp, VoidLevels::high));
			list.add(extra(s.deathShatter, VoidLevels::insane));
			list.add(extra(s.deathScreen, VoidLevels::insane));
			list.add(extra(s.respawnBeam, VoidLevels::insane));
			list.add(insaneOnly(s.worldRibbons));
			list.add(insaneOnly(s.motes));
			list.add(insaneOnly(s.starfall));
			list.add(insaneOnly(s.skyCrystals));
			list.add(insaneOnly(s.weaponAura));
			list.add(insaneOnly(s.footsteps));
			list.add(style(s.companion, CompanionStyle.NONE, CompanionStyle.ORB, VoidLevels::insane));
			list.add(new Entry<>(s.playerTrail, false, Kind.OWN_STYLE, q -> TrailStyle.AFTERIMAGE, TrailStyle.NONE, VoidLevels::insane));
			all = List.copyOf(list);
		}
		return all;
	}

	static List<Entry<?>> core(VoidSettings s) {
		return entries(s).stream().filter(Entry::core).toList();
	}

	static List<Entry<?>> extra(VoidSettings s) {
		return entries(s).stream().filter(e -> !e.core()).toList();
	}

	/** The core entries (the matching check). */
	public static List<Entry<?>> core() {
		return entries().stream().filter(Entry::core).toList();
	}

	/** The extra entries (set when you pick a level). */
	public static List<Entry<?>> extra() {
		return entries().stream().filter(e -> !e.core()).toList();
	}

	static void applyCore(Quality q) {
		for (Entry<?> e : core()) {
			e.apply(q);
		}
	}

	static void applyExtra(Quality q) {
		Set<String> ids = fromInsane();
		for (Entry<?> e : extra()) {
			if (e.kind() == Kind.INSANE_ONLY && insane(q) && Boolean.FALSE.equals(e.setting().getNormal())) {
				ids.add(e.setting().id());
			}
			e.apply(q);
		}
		if (!insane(q)) {
			ids.clear();
		}
		remember(ids);
	}

	/** Whether your settings still are this level (its core entries). */
	public static boolean matches(Quality q) {
		for (Entry<?> e : core()) {
			if (!e.matches(q)) {
				return false;
			}
		}
		return true;
	}

	/** The levels you can pick, in order. */
	public static final List<Quality> LEVELS = List.of(Quality.LOW, Quality.MEDIUM, Quality.HIGH, Quality.INSANE);

	/** The line under a level on its card: which PCs it suits. */
	public static String suits(Quality q) {
		return switch (q) {
			case LOW -> "Runs on any PC";
			case MEDIUM -> "Most PCs";
			case HIGH -> "Good PCs";
			default -> "Strong PCs";
		};
	}
}
