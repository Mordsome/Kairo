package dev.mordo.kairo.core;

import dev.mordo.kairo.core.settings.BooleanSetting;
import dev.mordo.kairo.core.settings.EnumSetting;
import dev.mordo.kairo.core.settings.Setting;
import dev.mordo.kairo.core.settings.SliderSetting;

import java.util.List;

/**
 * Kairo Void's own effects: combat (energy slashes, impact shockwaves, hit-stop, totem blast), the sky (cosmic
 * sky, aurora, sunsets, depth fog) and a quality preset that sets them all at once. Every one can still be switched
 * on its own. All of it only changes what's drawn on your screen. Saved under "void_visuals".
 */
public final class VoidSettings extends SettingHolder {
	public static final VoidSettings INSTANCE = new VoidSettings();

	public enum Quality implements EnumSetting.Labeled {
		LOW("Low"),
		MEDIUM("Medium"),
		HIGH("High"),
		INSANE("Insane"),
		CUSTOM("Custom");

		private final String label;

		Quality(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public final EnumSetting<Quality> quality = add(new EnumSetting<>("quality", "Quality", Quality.CUSTOM)
		.description("Sets every effect below at once. Changing one yourself switches this to Custom"));

	// ---- combat ----
	public final BooleanSetting slashes = add(new BooleanSetting("energy_slashes", "Energy blades", false)
		.description("Your weapon leaves a blade of light when you swing; brighter and longer on critical hits"));
	public final SliderSetting slashSize = add(new SliderSetting("slash_size", "Blade reach", 1.0, 0.5, 1.5, 0.05).multiplier());
	public final SliderSetting slashGlow = add(new SliderSetting("slash_glow", "Blade brightness", 1.0, 0.2, 1.5, 0.05).percent());
	public final BooleanSetting shockwaves = add(new BooleanSetting("impact_shockwaves", "Impact shockwaves", false)
		.description("A ripple bends the screen where your hit lands"));
	public final BooleanSetting targetFlash = add(new BooleanSetting("target_flash", "White flash on hit", false)
		.description("What you hit flashes white for a moment"));
	public final BooleanSetting hitStop = add(new BooleanSetting("hit_stop", "Hit-stop", false)
		.description("The picture holds for a split second on strong hits (only the picture: the game keeps running)"));
	public final SliderSetting hitStopLength = add(new SliderSetting("hit_stop_length", "Hit-stop length", 55, 20, 120, 5).unit("ms"));
	public final BooleanSetting totemBlast = add(new BooleanSetting("totem_blast", "Totem pop blast", false)
		.description("Golden rays and a slow ripple when a totem saves you"));

	// ---- sky ----
	public final BooleanSetting cosmicSky = add(new BooleanSetting("cosmic_sky", "Cosmic sky", false)
		.description("At night: nebula clouds, a turning galaxy, a ringed planet and shooting stars"));
	public final BooleanSetting planet = add(new BooleanSetting("planet", "Ringed planet", true));
	public final BooleanSetting shootingStars = add(new BooleanSetting("shooting_stars", "Shooting stars", true));
	public final BooleanSetting aurora = add(new BooleanSetting("aurora", "Aurora", false)
		.description("Curtains of light over the night sky"));
	public final BooleanSetting sunsets = add(new BooleanSetting("sunsets", "Rich sunsets", false)
		.description("Deeper, warmer colours at sunrise and sunset"));
	public final SliderSetting depthFog = add(new SliderSetting("depth_fog", "Depth fog", 0.0, 0.0, 1.0, 0.05).percent()
		.description("Distant land fades into a soft, sky-coloured haze"));

	// ---- atmospheres ----

	/** A whole new look for the world: sky, fog, light, colour and weather particles. */
	public enum Atmosphere implements EnumSetting.Labeled {
		NONE("None"),
		BLIZZARD("Blizzard"),
		GALAXY("Galaxy"),
		BLOOD_MOON("Blood moon"),
		INFERNO("Inferno"),
		SAKURA("Sakura dream"),
		TOXIC("Toxic"),
		ABYSS("Abyss"),
		SYNTHWAVE("Synthwave"),
		STORM("Storm");

		private final String label;

		Atmosphere(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public final EnumSetting<Atmosphere> atmosphere = add(new EnumSetting<>("atmosphere", "Atmosphere", Atmosphere.NONE).hidden());
	public final SliderSetting atmosphereStrength = add(new SliderSetting("atmosphere_strength", "Atmosphere strength", 1.0, 0.2, 1.0, 0.05).percent()
		.description("How far the atmosphere takes over from the normal world"));
	public final BooleanSetting atmosphereParticles = add(new BooleanSetting("atmosphere_particles", "Weather particles", true)
		.description("Snow, ash, petals, spores or embers drifting around you"));
	public final BooleanSetting snowGround = add(new BooleanSetting("snow_ground", "Snow on the ground", true)
		.description("Blizzard covers the tops of blocks in snow (only the picture)"));

	// ---- more combat and world ----
	public final BooleanSetting hitColor = add(new BooleanSetting("hit_color", "Hit colour", false)
		.description("The red flash when something is hurt takes your colour instead"));
	public final dev.mordo.kairo.core.settings.ColorSetting hitColorValue = add(
		new dev.mordo.kairo.core.settings.ColorSetting("hit_color_value", "Hit colour", 0xFFFF3355, false).followsAccent());
	public final BooleanSetting fireflies = add(new BooleanSetting("fireflies", "Fireflies", false)
		.description("Little lights drift over grass and flowers at night"));
	public final SliderSetting particleBoost = add(new SliderSetting("particle_boost", "Crit particles", 1.0, 1.0, 4.0, 0.5).multiplier()
		.description("More crit and magic sparks when you hit"));

	// ---- end crystals ----

	public enum CrystalStyle implements EnumSetting.Labeled {
		VANILLA("Vanilla"),
		PRISM("Prism"),
		VOID("Void core"),
		PLASMA("Plasma"),
		HOLO("Hologram");

		private final String label;

		CrystalStyle(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public final EnumSetting<CrystalStyle> crystalStyle = add(new EnumSetting<>("crystal_style", "Crystal style", CrystalStyle.VANILLA)
		.description("Prism: glowing glass and orbiting rings. Void core: a dark heart with a bright rim. Plasma: crackling energy. Hologram: flickering light"));
	public final SliderSetting crystalGlow = add(new SliderSetting("crystal_glow", "Crystal glow", 1.0, 0.2, 1.5, 0.05).percent());
	public final BooleanSetting crystalPop = add(new BooleanSetting("crystal_pop", "Crystal pop", false)
		.description("A burst of light, a ring and a ripple when a crystal explodes"));

	// ---- the master switch ----

	public final BooleanSetting master = add(new BooleanSetting("visuals_on", "Visuals", true)
		.description("Turns every Kairo Void visual on or off at once (your choices are kept)").hidden());

	// ---- interface ----

	public final EnumSetting<dev.mordo.kairo.hud.HudStyle> hudStyle = add(new EnumSetting<>("hud_style", "HUD style", dev.mordo.kairo.hud.HudStyle.CLASSIC)
		.description("Glow: a soft light in your colour. Neon: bright edges. Pulse: a light that runs round each box"));
	public final BooleanSetting keyRipples = add(new BooleanSetting("key_ripples", "Keystroke ripples", false)
		.description("Keys pop and send out a ripple when you press them"));

	// ---- 0.3.0: intro, sky, you, combat, world ----

	/** Colours the new effects can use. */
	public enum FxColor implements EnumSetting.Labeled {
		ACCENT("Your colour"),
		RAINBOW("Rainbow"),
		DUO("Colour + white"),
		CUSTOM("Custom");

		private final String label;

		FxColor(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	/** The Visuals cards in Favourites, by name, separated by "|". */
	public final dev.mordo.kairo.core.settings.TextSetting favourites = add(new dev.mordo.kairo.core.settings.TextSetting("favourites",
		"Favourites", String.join("|", "Attack animation", "Mining animation", "Held item glow", "Energy blades", "Aura", "Line glyphs",
		"Light ribbons", "Floating motes", "Aurora", "Cosmic sky", "Block overlay", "Light particles", "Hit impact", "Damage markers",
		"Cinematic kill", "Player trail", "Starfall", "Sky crystals", "Footstep ripples", "Pulse grid", "Block shatter", "Weapon aura"), 2000).hidden());


	public enum AuroraStyle implements EnumSetting.Labeled {
		CURTAINS("Curtains"),
		RIBBONS("Living ribbons");

		private final String label;

		AuroraStyle(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public enum AuroraColor implements EnumSetting.Labeled {
		CLASSIC("Green and violet"),
		ACCENT("Your colour"),
		RAINBOW("Rainbow"),
		SUNSET("Sunset");

		private final String label;

		AuroraColor(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public final EnumSetting<AuroraStyle> auroraStyle = add(new EnumSetting<>("aurora_style", "Aurora style", AuroraStyle.RIBBONS)
		.description("Curtains hang in the north. Living ribbons twist and flow across the whole sky"));
	public final EnumSetting<AuroraColor> auroraColor = add(new EnumSetting<>("aurora_color", "Aurora colour", AuroraColor.CLASSIC));
	public final SliderSetting auroraStrength = add(new SliderSetting("aurora_strength", "Aurora brightness", 1.0, 0.3, 2.0, 0.05).percent());

	/** "image:&lt;file&gt;" from config/kairo-void/skies, or empty for none. */
	public final dev.mordo.kairo.core.settings.TextSetting skyImage = add(new dev.mordo.kairo.core.settings.TextSetting("sky_image",
		"Sky image", "", 200).hidden());
	public final BooleanSetting customSky = add(new BooleanSetting("custom_sky", "Custom sky", false)
		.description("Your own picture as the sky. A wide 2:1 panorama wraps all the way round; any other picture works too"));

	public enum SkyTime implements EnumSetting.Labeled {
		ALWAYS("Day and night"),
		NIGHT("Only at night"),
		DAY("Only by day");

		private final String label;

		SkyTime(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public final EnumSetting<SkyTime> skyTime = add(new EnumSetting<>("sky_time", "Show it", SkyTime.ALWAYS));
	public final SliderSetting skyBrightness = add(new SliderSetting("sky_brightness", "Sky brightness", 1.0, 0.2, 1.5, 0.05).percent()
		.description("Follows day and night: darker at night either way"));
	public final SliderSetting skySpin = add(new SliderSetting("sky_spin", "Sky turning", 0.2, 0.0, 2.0, 0.05).multiplier()
		.description("How fast the picture slowly turns round you (0 = still)"));
	public final BooleanSetting skyStars = add(new BooleanSetting("sky_stars", "Keep the sun, moon and stars", true)
		.description("Draws the sun, the moon, the cosmic sky and the aurora on top of your picture"));

	public enum AuraStyle implements EnumSetting.Labeled {
		NONE("None"),
		CUBES("Orbiting cubes"),
		RIBBONS("Light ribbons"),
		SHARDS("Prism shards"),
		HALO("Halo rings");

		private final String label;

		AuraStyle(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public final EnumSetting<AuraStyle> aura = add(new EnumSetting<>("aura", "Aura", AuraStyle.NONE)
		.description("Shapes of light floating around you. Only on your screen"));
	public final EnumSetting<FxColor> auraColor = add(new EnumSetting<>("aura_color", "Aura colour", FxColor.ACCENT));
	public final SliderSetting auraSize = add(new SliderSetting("aura_size", "Aura size", 1.0, 0.6, 1.6, 0.05).multiplier());
	public final SliderSetting auraSpeed = add(new SliderSetting("aura_speed", "Aura speed", 1.0, 0.3, 2.5, 0.05).multiplier());
	public final BooleanSetting glyphs = add(new BooleanSetting("line_glyphs", "Line glyphs", false)
		.description("Animated angular lines turning around you: rings of ticks, brackets and runes"));
	public final EnumSetting<FxColor> glyphColor = add(new EnumSetting<>("glyph_color", "Glyph colour", FxColor.DUO));
	public final BooleanSetting youInFirstPerson = add(new BooleanSetting("aura_first_person", "Also in first person", true)
		.description("Your aura and glyphs while you look through your own eyes too, spread wider so they never sit in your face"));

	// The world around you (first person too).
	public final BooleanSetting worldRibbons = add(new BooleanSetting("world_ribbons", "Light ribbons", false)
		.description("Long ribbons of light drifting through the air around you, like an aurora you can walk through"));
	public final EnumSetting<AuroraColor> ribbonColor = add(new EnumSetting<>("world_ribbon_color", "Colour", AuroraColor.CLASSIC));
	public final SliderSetting ribbonAmount = add(new SliderSetting("world_ribbon_amount", "How many ribbons", 0.6, 0.2, 1.0, 0.05).percent());
	public final BooleanSetting ribbonsByDay = add(new BooleanSetting("world_ribbons_day", "Also by day", true)
		.description("Fainter in daylight, brightest at night"));
	public final BooleanSetting motes = add(new BooleanSetting("world_motes", "Floating motes", false)
		.description("Small lights hanging in the air around you that drift, glow and fade"));
	public final SliderSetting moteAmount = add(new SliderSetting("world_mote_amount", "How many motes", 0.6, 0.2, 1.0, 0.05).percent());
	public final BooleanSetting starfall = add(new BooleanSetting("world_starfall", "Starfall", false)
		.description("Comets of light streak down from the sky all around you and land in rings of light rippling over the ground"));
	public final SliderSetting starfallAmount = add(new SliderSetting("world_starfall_amount", "How many comets", 0.6, 0.2, 1.0, 0.05).percent());
	public final BooleanSetting skyCrystals = add(new BooleanSetting("world_sky_crystals", "Sky crystals", false)
		.description("Huge crystals of light hovering over the land, slowly turning, with orbiting rings and a beam down to the ground"));
	public final BooleanSetting pulseGrid = add(new BooleanSetting("world_pulse_grid", "Pulse grid", false)
		.description("Waves of light sweep out from you over the land like a sonar scan, lighting the shape of the ground up as a mesh"));
	public final BooleanSetting lightRivers = add(new BooleanSetting("world_light_rivers", "Light rivers", false)
		.description("Streams of light flowing over the ground along winding paths, bending aside round your feet"));
	public final BooleanSetting skyShapes = add(new BooleanSetting("world_sky_shapes", "Sky shapes", false)
		.description("Vast shapes of light far up in the sky: tumbling wire polyhedra, gyroscopes of rings and great gates"));
	public final BooleanSetting rift = add(new BooleanSetting("world_rift", "Rift", false)
		.description("A tear in the sky at a few places in the world: a crack of light with a dark gap, rings leaning in and shards circling"));

	// What you do.
	public final EnumSetting<FxColor> actionColor = add(new EnumSetting<>("action_color", "Effect colour", FxColor.ACCENT));
	public final BooleanSetting footsteps = add(new BooleanSetting("footstep_ripples", "Footstep ripples", false)
		.description("Every step sends a ring of light over the ground; sprinting leaves a line of them and landing makes a big one"));
	public final BooleanSetting rushStreaks = add(new BooleanSetting("rush_streaks", "Rush streaks", false)
		.description("Lines of light stream past you when you sprint-jump or fall fast, and a ring bursts out when you break into a sprint"));
	public final BooleanSetting blockShatter = add(new BooleanSetting("block_shatter", "Block shatter", false)
		.description("Broken blocks burst into shards of light in their own colour, inside a frame of light flying apart"));
	public final BooleanSetting placePulse = add(new BooleanSetting("place_pulse", "Place pulse", false)
		.description("A block you place lights up along its edges and sends a frame of light outwards"));
	public final BooleanSetting weaponAura = add(new BooleanSetting("weapon_aura", "Weapon aura", false)
		.description("Rings of light and runes turn round your sword, axe or mace, drawing closed and warming up as your attack charges"));
	public final BooleanSetting killCrown = add(new BooleanSetting("kill_crown", "Kill streak crown", false)
		.description("Kills in a row build a crown of light over your head, one spike per kill; it fades 12 seconds after the last"));
	public final BooleanSetting hitEcho = add(new BooleanSetting("hit_echo", "Hit echo", false)
		.description("A ghost of what you hit, drawn in rings of light, slides back the way it was knocked"));
	public final BooleanSetting lightParticles = add(new BooleanSetting("light_particles", "Light particles", false)
		.description("Kairo's effects and Minecraft's combat, death, potion and explosion particles become sparks, shards and rings of light instead of pixel sprites"));

	public enum TrailStyle implements EnumSetting.Labeled {
		NONE("None"),
		RIBBON("Light ribbon"),
		COMET("Comet"),
		TWIN("Twin streaks"),
		PRISM("Prism"),
		AFTERIMAGE("Afterimage");

		private final String label;

		TrailStyle(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public final EnumSetting<TrailStyle> playerTrail = add(new EnumSetting<>("player_trail", "Player trail", TrailStyle.NONE)
		.description("A fading trail of light behind you as you move"));
	public final EnumSetting<FxColor> trailColor = add(new EnumSetting<>("trail_color", "Trail colour", FxColor.ACCENT));
	public final SliderSetting trailLength = add(new SliderSetting("trail_length", "Trail length", 0.8, 0.3, 2.0, 0.05).unit(" s"));

	public enum SelfLook implements EnumSetting.Labeled {
		NONE("Normal"),
		OUTLINE("Outline"),
		GLOW("Glow"),
		HOLOGRAM("Hologram");

		private final String label;

		SelfLook(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public final EnumSetting<SelfLook> selfLook = add(new EnumSetting<>("self_look", "Your look", SelfLook.NONE)
		.description("An outline, a glow or a hologram look on your own player (F5, the inventory, the menu). Never on other players"));
	public final dev.mordo.kairo.core.settings.ColorSetting fxCustomColor = add(
		new dev.mordo.kairo.core.settings.ColorSetting("fx_custom_color", "Custom colour", 0xFF59F0FF, false)
			.description("Used by everything set to Custom"));

	public enum HitImpact implements EnumSetting.Labeled {
		NONE("None"),
		SHARDS("Shards"),
		SIGIL("Sigil"),
		CROSS("Cross slash"),
		STAR("Star burst"),
		RINGS("Ring burst");

		private final String label;

		HitImpact(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public final EnumSetting<HitImpact> hitImpact = add(new EnumSetting<>("hit_impact", "Hit impact", HitImpact.NONE)
		.description("Light drawn where your hit lands: shards, a sigil, a cross slash, a star or rings. Bigger on crits"));
	public final EnumSetting<FxColor> hitImpactColor = add(new EnumSetting<>("hit_impact_color", "Impact colour", FxColor.DUO));
	public final BooleanSetting kineticNumbers = add(new BooleanSetting("kinetic_numbers", "Animated damage markers", false)
		.description("Damage numbers that punch in, slash, stack into combos and break apart (turn on Damage numbers too)"));

	public enum NoirStyle implements EnumSetting.Labeled {
		WHITE("White world, black lines"),
		INK("Black world, white lines"),
		DUOTONE("Your colour");

		private final String label;

		NoirStyle(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public final BooleanSetting noirKill = add(new BooleanSetting("noir_kill", "Cinematic kill", false)
		.description("When you get a kill, a white drawing with black outlines spreads out from it across the world, then draws back in"));
	public enum NoirSpeed implements EnumSetting.Labeled {
		SMOOTH("Slow and smooth"),
		SHARP("Sharp and quick");

		private final String label;

		NoirSpeed(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public final EnumSetting<NoirSpeed> noirSpeed = add(new EnumSetting<>("noir_speed", "Cinematic speed", NoirSpeed.SMOOTH)
		.description("How fast the drawing spreads out from the kill and draws back in. Fewer flashes always keeps it smooth"));
	public final EnumSetting<NoirStyle> noirStyle = add(new EnumSetting<>("noir_style", "Cinematic style", NoirStyle.WHITE));
	public final SliderSetting noirLength = add(new SliderSetting("noir_length", "Cinematic length", 1.2, 0.5, 3.0, 0.1).unit(" s"));

	public enum BlockOverlay implements EnumSetting.Labeled {
		NONE("None"),
		BRACKETS("Brackets"),
		SCAN("Scan"),
		HOLOGRAM("Hologram grid"),
		PULSE("Pulse frame");

		private final String label;

		BlockOverlay(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public final EnumSetting<BlockOverlay> blockOverlay = add(new EnumSetting<>("block_overlay", "Block overlay", BlockOverlay.NONE)
		.description("An animated overlay on the block you look at, in place of the outline"));
	public final EnumSetting<FxColor> blockOverlayColor = add(new EnumSetting<>("block_overlay_color", "Overlay colour", FxColor.ACCENT));
	public final BooleanSetting overlayGlide = add(new BooleanSetting("block_overlay_glide", "Glide between blocks", true)
		.description("The overlay slides and reshapes smoothly from one block to the next, and fades in and out"));

	public enum NametagStyle implements EnumSetting.Labeled {
		VANILLA("Vanilla"),
		GLASS("Glass"),
		NEON("Neon"),
		HOLOGRAM("Hologram"),
		SHIMMER("Shimmer");

		private final String label;

		NametagStyle(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public final EnumSetting<NametagStyle> nametags = add(new EnumSetting<>("nametags", "Nametags", NametagStyle.VANILLA)
		.description("Players' nametags with a style. They show exactly when Minecraft would show them, nothing more"));
	public final BooleanSetting ownNametag = add(new BooleanSetting("own_nametag", "Your own nametag in F5", false));

	// ---- 0.5.0: combat ----

	public final BooleanSetting shieldFlare = add(new BooleanSetting("shield_flare", "Shield flare", false)
		.description("Hexes of light on your raised shield that light up outward from where a hit lands"));
	public final EnumSetting<FxColor> shieldFlareColor = add(new EnumSetting<>("shield_flare_color", "Colour", FxColor.ACCENT));
	public final BooleanSetting shieldFlareRaised = add(new BooleanSetting("shield_flare_raised", "Show while raised", true)
		.description("A faint pattern while your shield is up. Off: it shows only when you block a hit"));
	public final BooleanSetting maceSlam = add(new BooleanSetting("mace_slam", "Mace slam", false)
		.description("Your mace smash cracks the ground in light, throws up shards and rolls a low shockwave out"));
	public final EnumSetting<FxColor> maceSlamColor = add(new EnumSetting<>("mace_slam_color", "Colour", FxColor.ACCENT));
	public final SliderSetting maceSlamShards = add(new SliderSetting("mace_slam_shards", "Shards", 1.0, 0.0, 2.0, 0.1).percent());
	public final BooleanSetting bowCharge = add(new BooleanSetting("bow_charge", "Bow charge", false)
		.description("Light gathers at the arrow tip while you draw a bow or load a crossbow"));
	public final BooleanSetting bowChargeFlash = add(new BooleanSetting("bow_charge_flash", "Full-charge flash", true)
		.description("A small flash and a ring when it's fully drawn"));
	public final BooleanSetting deathShatter = add(new BooleanSetting("death_shatter", "Shatter", false)
		.description("When you die, the picture holds for a moment and breaks into shards that fall away"));
	public final BooleanSetting deathScreen = add(new BooleanSetting("death_screen", "Restyled death screen", false)
		.description("The death screen in Kairo Void's style, with everything Minecraft's shows"));
	public final BooleanSetting respawnBeam = add(new BooleanSetting("respawn_beam", "Respawn beam", false)
		.description("You come back in a beam of light with rings sliding down around you"));
	public final EnumSetting<FxColor> deathColor = add(new EnumSetting<>("death_color", "Colour", FxColor.ACCENT));

	// ---- 0.5.0: world ----

	public enum XpStyle implements EnumSetting.Labeled {
		VANILLA("Vanilla"),
		MOTES("Motes"),
		STARS("Stars");

		private final String label;

		XpStyle(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public final EnumSetting<XpStyle> xpStyle = add(new EnumSetting<>("xp_style", "XP orbs", XpStyle.VANILLA)
		.description("XP orbs as soft lights with a short trail, in the same green-gold"));
	public final BooleanSetting xpLevelRing = add(new BooleanSetting("xp_level_ring", "Level-up ring", false)
		.description("A ring of light goes out from you when you level up"));
	public final BooleanSetting netherGlow = add(new BooleanSetting("nether_portal_glow", "Nether portals", false)
		.description("Nether portals swirl like a slow vortex, with motes of light drifting out"));
	public final BooleanSetting endGlow = add(new BooleanSetting("end_portal_glow", "End portals", false)
		.description("End portals and gateways show a deeper, slowly turning starfield, with light rising from them"));
	public final SliderSetting portalStrength = add(new SliderSetting("portal_glow_strength", "Strength", 0.8, 0.2, 1.0, 0.05).percent());

	// ---- 0.5.0: sky ----

	public enum MoonStyle implements EnumSetting.Labeled {
		VANILLA("Vanilla"),
		CRESCENT("Glowing crescent"),
		RINGED("Ringed moon"),
		ECLIPSE("Eclipse"),
		BLOOD("Blood moon");

		private final String label;

		MoonStyle(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public final EnumSetting<MoonStyle> moonStyle = add(new EnumSetting<>("moon_style", "Moon", MoonStyle.VANILLA));
	public final SliderSetting moonSize = add(new SliderSetting("moon_size", "Moon size", 1.0, 0.5, 2.5, 0.05).multiplier());
	public final SliderSetting moonHalo = add(new SliderSetting("moon_halo", "Halo strength", 1.0, 0.0, 2.0, 0.05).percent());

	public enum CloudStyle implements EnumSetting.Labeled {
		VANILLA("Vanilla"),
		GLOW("Soft glow"),
		NEON("Neon edges");

		private final String label;

		CloudStyle(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public final EnumSetting<CloudStyle> cloudStyle = add(new EnumSetting<>("cloud_style", "Clouds", CloudStyle.VANILLA)
		.description("Follows Minecraft's own cloud setting: with clouds off there are none"));
	public final EnumSetting<FxColor> cloudColor = add(new EnumSetting<>("cloud_color", "Cloud colour", FxColor.ACCENT));
	public final SliderSetting cloudGlow = add(new SliderSetting("cloud_glow", "Cloud brightness", 1.0, 0.2, 1.5, 0.05).percent());
	public final BooleanSetting constellations = add(new BooleanSetting("constellations", "Constellations", false)
		.description("At night some stars brighten and thin lines draw Kairo's own constellations between them"));
	public final SliderSetting constellationGlow = add(new SliderSetting("constellation_glow", "Line brightness", 0.7, 0.2, 1.5, 0.05).percent());
	public final BooleanSetting constellationNames = add(new BooleanSetting("constellation_names", "Show names", false)
		.description("A constellation's name fades in when you look straight at it"));
	public final BooleanSetting skyKillRipple = add(new BooleanSetting("sky_kill_ripple", "Kill ripple", false)
		.description("Your kills send a ripple of light across the sky from where they happened"));
	public final BooleanSetting skyTotemGlow = add(new BooleanSetting("sky_totem_glow", "Totem glow", false)
		.description("Your totem pops light the sky gold for a moment"));
	public final EnumSetting<FxColor> skyReactColor = add(new EnumSetting<>("sky_react_color", "Ripple colour", FxColor.ACCENT));

	// ---- 0.5.0: you ----

	public enum ElytraTrail implements EnumSetting.Labeled {
		NONE("None"),
		RIBBONS("Ribbons"),
		CONTRAILS("Contrails"),
		SPARKS("Sparks");

		private final String label;

		ElytraTrail(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public final EnumSetting<ElytraTrail> elytraTrail = add(new EnumSetting<>("elytra_trail", "Elytra trails", ElytraTrail.NONE)
		.description("Light streams from your wingtips while you glide, longer the faster you fly"));
	public final SliderSetting elytraTrailLength = add(new SliderSetting("elytra_trail_length", "Trail length", 1.2, 0.4, 3.0, 0.1).unit(" s"));
	public final BooleanSetting elytraOnlyMe = add(new BooleanSetting("elytra_only_me", "Only me", true)
		.description("Off: other players' wings leave trails too"));
	public final BooleanSetting teleportWarp = add(new BooleanSetting("teleport_warp", "Teleport warp", false)
		.description("When your ender pearl lands, the spot you left collapses into a ring and light bursts out where you land"));
	public final EnumSetting<FxColor> teleportColor = add(new EnumSetting<>("teleport_color", "Colour", FxColor.ACCENT));
	public final BooleanSetting teleportScreen = add(new BooleanSetting("teleport_screen", "Screen warp", true)
		.description("In first person the picture bends for a moment. Never with Reduce motion or in PvP mode"));

	public enum CompanionStyle implements EnumSetting.Labeled {
		NONE("None"),
		ORB("Orb"),
		CRYSTAL("Crystal"),
		WISP("Wisp");

		private final String label;

		CompanionStyle(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public final EnumSetting<CompanionStyle> companion = add(new EnumSetting<>("companion", "Companion", CompanionStyle.NONE)
		.description("A small light that floats by your shoulder. Only you see it. Hidden in PvP mode"));
	public final EnumSetting<FxColor> companionColor = add(new EnumSetting<>("companion_color", "Colour", FxColor.ACCENT));
	public final SliderSetting companionSize = add(new SliderSetting("companion_size", "Size", 1.0, 0.5, 2.0, 0.05).multiplier());
	public final BooleanSetting companionFirstPerson = add(new BooleanSetting("companion_first_person", "Show in first person", false));

	/**
	 * A click on a level (Visuals or the setup): the level's own effects, then the visuals 0.5.0 added. Those only ever
	 * change here: a saved level is applied again whenever settings load, and must not switch on what an older config
	 * never had. A moon, trail or companion you picked yourself stays when the level would turn that visual on.
	 */
	public void chooseQuality(Quality q) {
		choosing = true;
		quality.set(q);
		boolean medium = q.ordinal() >= Quality.MEDIUM.ordinal();
		boolean high = q.ordinal() >= Quality.HIGH.ordinal();
		boolean insane = q == Quality.INSANE;
		shieldFlare.set(medium);
		bowCharge.set(medium);
		xpStyle.set(!medium ? XpStyle.VANILLA : insane ? XpStyle.STARS : XpStyle.MOTES);
		xpLevelRing.set(medium);
		maceSlam.set(high);
		netherGlow.set(high);
		endGlow.set(high);
		style(moonStyle, MoonStyle.VANILLA, MoonStyle.CRESCENT, high);
		cloudStyle.set(!high ? CloudStyle.VANILLA : insane ? CloudStyle.NEON : CloudStyle.GLOW);
		constellations.set(high);
		skyKillRipple.set(high);
		skyTotemGlow.set(high);
		style(elytraTrail, ElytraTrail.NONE, ElytraTrail.RIBBONS, high);
		teleportWarp.set(high);
		deathShatter.set(insane);
		deathScreen.set(insane);
		respawnBeam.set(insane);
		style(companion, CompanionStyle.NONE, CompanionStyle.ORB, insane);
		if (insane && playerTrail.get() == TrailStyle.NONE) {
			playerTrail.set(TrailStyle.AFTERIMAGE);
		} else if (!insane && playerTrail.get() == TrailStyle.AFTERIMAGE) {
			playerTrail.set(TrailStyle.NONE);
		}
		choosing = false;
	}

	private static <E extends Enum<E> & EnumSetting.Labeled> void style(EnumSetting<E> setting, E off, E on, boolean wanted) {
		if (!wanted) {
			setting.set(off);
		} else if (setting.get() == off) {
			setting.set(on);
		}
	}

	/** The effects a preset sets, in order: see {@link #applyPreset}. */
	private List<Setting<?>> presetControlled() {
		return List.of(slashes, shockwaves, targetFlash, hitStop, totemBlast, cosmicSky, planet, shootingStars, aurora, sunsets, depthFog,
			slashGlow);
	}

	private boolean applying;

	private VoidSettings() {
		super("void_visuals");
		quality.onChange(q -> applyPreset(q));
		for (Setting<?> s : presetControlled()) {
			s.onChange(value -> {
				if (!applying && quality.get() != Quality.CUSTOM && !matchesPreset(quality.get())) {
					applying = true;
					quality.set(Quality.CUSTOM);
					applying = false;
				}
			});
		}
		for (Setting<?> s : chosenByLevel()) {
			Object[] last = {s.getNormal()};
			s.onChange(value -> {
				boolean changed = !s.getNormal().equals(last[0]);
				last[0] = s.getNormal();
				if (changed && !choosing && !applying && quality.get() != Quality.CUSTOM && !dev.mordo.kairo.core.config.ConfigManager.isNotifyingLoad()) {
					applying = true;
					quality.set(Quality.CUSTOM);
					applying = false;
				}
			});
		}
	}

	/** What {@link #chooseQuality} sets: changing one of these yourself makes the level Custom too. */
	private List<Setting<?>> chosenByLevel() {
		return List.of(shieldFlare, bowCharge, xpStyle, xpLevelRing, maceSlam, netherGlow, endGlow, moonStyle, cloudStyle, constellations,
			skyKillRipple, skyTotemGlow, elytraTrail, teleportWarp, deathShatter, deathScreen, respawnBeam, companion);
	}

	private boolean choosing;

	private void applyPreset(Quality q) {
		if (applying || q == Quality.CUSTOM) {
			return;
		}
		applying = true;
		boolean medium = q.ordinal() >= Quality.MEDIUM.ordinal();
		boolean high = q.ordinal() >= Quality.HIGH.ordinal();
		boolean insane = q == Quality.INSANE;
		slashes.set(true);
		shockwaves.set(medium);
		targetFlash.set(true);
		hitStop.set(medium);
		totemBlast.set(true);
		cosmicSky.set(medium);
		planet.set(high);
		shootingStars.set(high);
		aurora.set(high);
		sunsets.set(true);
		depthFog.set(q == Quality.LOW ? 0.0 : insane ? 0.75 : high ? 0.5 : 0.3);
		slashGlow.set(insane ? 1.3 : q == Quality.LOW ? 0.7 : 1.0);
		applying = false;
	}

	private boolean matchesPreset(Quality q) {
		boolean medium = q.ordinal() >= Quality.MEDIUM.ordinal();
		boolean high = q.ordinal() >= Quality.HIGH.ordinal();
		boolean insane = q == Quality.INSANE;
		return slashes.isOn() && shockwaves.isOn() == medium && targetFlash.isOn() && hitStop.isOn() == medium
			&& totemBlast.isOn() && cosmicSky.isOn() == medium && planet.isOn() == high && shootingStars.isOn() == high && aurora.isOn() == high
			&& sunsets.isOn()
			&& Math.abs(depthFog.floatValue() - (q == Quality.LOW ? 0.0f : insane ? 0.75f : high ? 0.5f : 0.3f)) < 0.01f
			&& Math.abs(slashGlow.floatValue() - (insane ? 1.3f : q == Quality.LOW ? 0.7f : 1.0f)) < 0.01f;
	}

}
