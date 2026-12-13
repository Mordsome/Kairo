package dev.mordo.kairo.gui.menu;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.GameVisuals;
import dev.mordo.kairo.core.VoidPresets;
import dev.mordo.kairo.core.VoidSettings;
import dev.mordo.kairo.core.VoidSettings.Atmosphere;
import dev.mordo.kairo.core.keybinds.Keybind;
import dev.mordo.kairo.core.settings.BooleanSetting;
import dev.mordo.kairo.core.settings.EnumSetting;
import dev.mordo.kairo.core.settings.Setting;
import dev.mordo.kairo.core.settings.SliderSetting;
import dev.mordo.kairo.gui.Icon;
import dev.mordo.kairo.gui.IconRenderer;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.gui.widgets.Binding;
import dev.mordo.kairo.gui.widgets.Button;
import dev.mordo.kairo.gui.widgets.NavItem;
import dev.mordo.kairo.gui.widgets.PickTile;
import dev.mordo.kairo.gui.widgets.ScrollState;
import dev.mordo.kairo.gui.widgets.SettingsList;
import dev.mordo.kairo.gui.widgets.TextField;
import dev.mordo.kairo.gui.widgets.ToggleSwitch;
import dev.mordo.kairo.gui.widgets.VisualCard;
import dev.mordo.kairo.gui.widgets.VisualRow;
import dev.mordo.kairo.gui.preview.ArrowScene;
import dev.mordo.kairo.gui.preview.CrystalScene;
import dev.mordo.kairo.gui.preview.DropScene;
import dev.mordo.kairo.gui.preview.DummyScene;
import dev.mordo.kairo.gui.preview.VoidCrystalPreview;
import dev.mordo.kairo.gui.preview.VoidOverlayPreview;
import dev.mordo.kairo.gui.preview.BlockScene;
import dev.mordo.kairo.gui.preview.HandScene;
import dev.mordo.kairo.gui.preview.VoidHandPreview;
import dev.mordo.kairo.part.HandPreview;
import dev.mordo.kairo.gui.preview.PlayerScene;
import dev.mordo.kairo.gui.preview.VoidDummyPreview;
import dev.mordo.kairo.gui.preview.PreviewShow;
import dev.mordo.kairo.gui.preview.VoidPlayerPreview;
import dev.mordo.kairo.gui.preview.VoidScenes;
import dev.mordo.kairo.gui.widgets.Widget;
import dev.mordo.kairo.render.Animation;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.Easing;
import dev.mordo.kairo.render.Shapes;
import dev.mordo.kairo.render.font.Fonts;
import dev.mordo.kairo.render.font.Typeface;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Kairo Void's Visuals: a list of every visual beside its detail. Groups on the left, then a list of compact rows (icon,
 * name, switch, heart); the row you pick shows its preview, its whole description and its options on the right.
 * Presets are a gallery of pictures; Interface is one settings page with sections.
 */
public final class VoidVisualsPage extends PanelPage {
	public enum Group {
		FAVOURITES("Favourites", Icon.HEART),
		PRESETS("Presets", Icon.SPARKLE),
		COMBAT("Combat", Icon.SWORD),
		HAND("Hand", Icon.MOUSE),
		WORLD("World", Icon.CUBE),
		SKY("Sky", Icon.GLOBE),
		YOU("You", Icon.USER),
		SCREEN("Screen", Icon.EYE),
		/** Under "Client": one settings page with sections. */
		INTERFACE("Interface", Icon.LAYOUT);

		final String label;
		final Icon icon;

		Group(String label, Icon icon) {
			this.label = label;
			this.icon = icon;
		}

		boolean inGame() {
			return this != FAVOURITES && this != PRESETS && this != INTERFACE;
		}
	}

	/** One row: its switch (null: nothing to switch), its options, its picker and, for a merged row, its parts. */
	private static final class Visual {
		private final String name;
		private final String description;
		private final Icon icon;
		private final Group group;
		private final @Nullable Binding<Boolean> on;
		private final List<SettingsList.Entry> options;
		private final List<Part> parts;
		private final SettingsList.@Nullable Section header;
		private VisualCard.@Nullable Art art;
		/** A live 3D preview in place of the picture. */
		private dev.mordo.kairo.gui.preview.@Nullable PreviewScene scene;
		/** Peek and ▶ buttons under the preview. */
		private dev.mordo.kairo.gui.preview.@Nullable PreviewTools tools;
		private final VisualRow row;

		Visual(String name, String description, Icon icon, Group group, @Nullable Binding<Boolean> on, List<SettingsList.Entry> options, List<Part> parts,
			   SettingsList.@Nullable Section header, VisualCard.@Nullable Art art, VisualRow row) {
			this.name = name;
			this.description = description;
			this.icon = icon;
			this.group = group;
			this.on = on;
			this.options = options;
			this.parts = parts;
			this.header = header;
			this.art = art;
			this.row = row;
		}

		String name() {
			return name;
		}

		String description() {
			return description;
		}

		Icon icon() {
			return icon;
		}

		Group group() {
			return group;
		}

		@Nullable Binding<Boolean> on() {
			return on;
		}

		List<SettingsList.Entry> options() {
			return options;
		}

		List<Part> parts() {
			return parts;
		}

		SettingsList.@Nullable Section header() {
			return header;
		}

		VisualCard.@Nullable Art art() {
			return art;
		}

		VisualRow row() {
			return row;
		}

		/** Every setting of the row and its parts, once each (Reset, search). */
		List<Setting<?>> settings() {
			Set<Setting<?>> all = new LinkedHashSet<>();
			options.forEach(e -> all.add(e.setting()));
			for (Part part : parts) {
				part.options().forEach(e -> all.add(e.setting()));
			}
			return new ArrayList<>(all);
		}
	}

	/**
	 * One piece of a merged row: its name, what it does, its switch ({@code on}; shown when {@code hasSwitch}), a picker
	 * and its own options. {@code visible} false hides it (it still counts for the row's switch).
	 */
	private record Part(String name, @Nullable String description, @Nullable Binding<Boolean> on, boolean hasSwitch,
						java.util.function.BooleanSupplier visible, SettingsList.@Nullable Section header, List<SettingsList.Entry> options) {
	}

	/** One section of the Interface page; also found by search. */
	private record Section(String title, Icon icon, SettingsList.@Nullable Section header, List<Setting<?>> settings) {
	}

	private static final float GAP = 14;
	private static final float PILL_W = 150;

	private final ToggleSwitch master = new ToggleSwitch(Binding.normal(VoidSettings.INSTANCE.master));
	private final List<Visual> visuals = new ArrayList<>();
	private final List<Visual> presetCards = new ArrayList<>();
	private final Map<Visual, VisualCard> cards = new HashMap<>();
	private final List<Section> sections = new ArrayList<>();
	private final List<Object> shown = new ArrayList<>(); // Visual rows and Group headings
	private final List<NavItem> nav = new ArrayList<>();
	private final TextField search;
	private final ScrollState listScroll = new ScrollState();
	private final ScrollState galleryScroll = new ScrollState();
	private final Button[] presets = new Button[4];
	private final Button copyLook;
	private final Button pasteLook;
	private final Button reset;
	private final Map<Visual, SettingsList> lists = new HashMap<>();
	private final Map<Visual, ToggleSwitch> toggles = new HashMap<>();
	private final Map<Visual, Button> wear = new HashMap<>();
	private final Animation swap = new Animation(1);
	private @Nullable SettingsList interfaceList;
	private Group group;
	private boolean onlyOn;
	private @Nullable Visual open;
	private float listTop;
	private float listBottom;
	private float listX;
	private float listW;

	public VoidVisualsPage(MenuScreen menu) {
		super(menu);
		search = new TextField("Search visuals", Icon.SEARCH).maxLength(32).onChange(text -> refresh());
		build();
		for (Group g : Group.values()) {
			if (g == Group.INTERFACE) {
				nav.add(NavItem.header("CLIENT"));
				nav.add(new NavItem(g.label, g.icon, null, () -> group == g && !searching(), () -> selectGroup(g)));
				continue;
			}
			nav.add(new NavItem(g.label, g.icon, () -> Long.toString(count(g)), () -> group == g && !onlyOn && !searching(), () -> selectGroup(g)));
		}
		VoidSettings.Quality[] levels = {VoidSettings.Quality.LOW, VoidSettings.Quality.MEDIUM, VoidSettings.Quality.HIGH, VoidSettings.Quality.INSANE};
		for (int i = 0; i < levels.length; i++) {
			VoidSettings.Quality level = levels[i];
			presets[i] = new Button(level.label(), null, Button.Style.GHOST, () -> {
				VoidSettings.INSTANCE.chooseQuality(level);
				dev.mordo.kairo.sound.UiSounds.click();
			}).textSize(11.5f);
		}
		copyLook = new Button("Copy my look", Icon.COPY, Button.Style.SUBTLE, LookShare::copy).textSize(11.5f);
		pasteLook = new Button("Paste a look", Icon.LINK, Button.Style.SUBTLE, LookShare::paste).textSize(11.5f);
		reset = new Button("Reset", null, Button.Style.SUBTLE, () -> {
			if (open != null) {
				for (Setting<?> s : open.settings()) {
					s.reset();
				}
			}
		}).textSize(11.5f);
		group = favourites().isEmpty() ? Group.COMBAT : Group.FAVOURITES;
	}

	// ---- the catalogue ----

	private void build() {
		VoidSettings vs = VoidSettings.INSTANCE;
		GameVisuals v = GameVisuals.INSTANCE;
		ClientSettings cs = ClientSettings.INSTANCE;

		// Presets: a whole look in one click, as a gallery of pictures.
		for (VoidPresets.Preset preset : VoidPresets.ALL) {
			Binding<Boolean> pick = new Binding<>() {
				@Override
				public Boolean get() {
					return VoidPresets.active(preset);
				}

				@Override
				public void set(Boolean value) {
					if (value) {
						VoidPresets.apply(preset);
					}
				}
			};
			VisualCard.Art art = (g, x, y, w, h, a) -> dev.mordo.kairo.gui.pictures.Pictures.draw(g, dev.mordo.kairo.gui.pictures.VoidPictures.preset(preset), x, y, w, h, VisualCard.ART_RADIUS, a);
			// As a row (in Favourites and search) a preset has no switch: its detail has a button to wear it.
			Visual p = new Visual(preset.name(), preset.description(), Icon.SPARKLE, Group.PRESETS, null, List.of(), List.of(), null, art,
				row(preset.name(), Icon.SPARKLE, null));
			wear.put(p, new Button("Wear this look", Icon.CHECK, Button.Style.PRIMARY, () -> {
				VoidPresets.apply(preset);
				dev.mordo.kairo.sound.UiSounds.click();
			}).textSize(12));
			presetCards.add(p);
			cards.put(p, new VisualCard(p.name(), p.description(), p.icon(), pick, false, () -> {
			}).pickOnly().art(art).favourite(() -> isFavourite(p.name()), () -> toggleFavourite(p.name())));
		}

		// Combat
		merged("Hit effects", "Light and sparks on what you hit: a burst of particles, more crit sparks, an impact drawn where it lands "
				+ "and an echo knocked back", Icon.FLAME, Group.COMBAT, List.of(),
			part("Hit particles", "A burst on whatever you hit", choice(v.hitBurst, GameVisuals.HitBurst.NONE, GameVisuals.HitBurst.SPARKS),
				grid("STYLE", VisualsArt.hitTiles()), opt(v.hitAmount, "Amount", "")),
			part("Crit sparks", "More crit and magic sparks when you hit", slider(vs.particleBoost, 1.0, 2.5), null,
				opt(vs.particleBoost, "Amount", "How many sparks each hit throws")),
			part("Hit impact", "Light drawn where your hit lands: shards, a sigil, a cross slash, a star or rings. Bigger on crits",
				choice(vs.hitImpact, VoidSettings.HitImpact.NONE, VoidSettings.HitImpact.SHARDS),
				grid("STYLE", tiles(vs.hitImpact, VoidSettings.HitImpact.NONE, Icon.CROSSHAIR)), opt(vs.hitImpactColor), opt(vs.fxCustomColor)),
			part("Hit echo", "A ghost of what you hit, in rings of light, slides back the way it was knocked", bool(vs.hitEcho), null,
				opt(vs.actionColor)));
		visuals.getLast().scene = dummy(new PreviewShow().mine(v.hitBurst, GameVisuals.HitBurst.NONE, GameVisuals.HitBurst.SPARKS)
			.mine(vs.particleBoost, 1.0, 2.5).mine(vs.hitImpact, VoidSettings.HitImpact.NONE, VoidSettings.HitImpact.SHARDS).mine(vs.hitEcho));
		merged("Hit feel", "How a hit lands on screen: a ripple, a white flash, a split-second hold, the edges lighting up and hurt mobs "
				+ "in your colour", Icon.SIGNAL, Group.COMBAT, List.of(),
			part("Impact shockwaves", "A ripple bends the picture where your hit lands", bool(vs.shockwaves), null),
			part("White hit flash", "What you hit flashes white for a moment", bool(vs.targetFlash), null),
			part("Hit-stop", "The picture holds for a split second on strong hits", bool(vs.hitStop), null, opt(vs.hitStopLength, "Length", "")),
			part("Edge flash", "The screen edges flash in your colour when you land a hit", bool(v.hitFlash), null),
			part("Hit colour", "Hurt mobs and players flash in your colour instead of red", bool(vs.hitColor), null, opt(vs.hitColorValue, "Colour", "")));
		visuals.getLast().scene = dummy(new PreviewShow().mine(vs.shockwaves).mine(vs.targetFlash).mine(vs.hitStop).mine(v.hitFlash).mine(vs.hitColor));
		// The ripple bends the whole picture: Peek shows it on the world.
		visuals.getLast().tools = new dev.mordo.kairo.gui.preview.PreviewTools().peek(visuals.getLast().settings(),
			dev.mordo.kairo.render.VoidFx::peekShockwave);
		List<PickTile> numberStyles = List.of(
			PickTile.icon("Simple", Icon.INFO, 0xFFE6EEF6, () -> !vs.kineticNumbers.getNormal(), () -> {
				vs.kineticNumbers.set(false);
				v.damageNumbers.set(true);
			}),
			PickTile.icon("Markers", Icon.SPARKLE, 0xFFE6EEF6, () -> vs.kineticNumbers.getNormal(), () -> {
				vs.kineticNumbers.set(true);
				v.damageNumbers.set(true);
			}));
		add("Damage numbers", "Floating numbers for the damage you deal. Simple numbers rise and fade; markers punch in, slash, stack into "
			+ "combos and break apart, and crits get spikes and a tag", Icon.INFO, Group.COMBAT, bool(v.damageNumbers), List.of(), grid("STYLE", numberStyles));
		visuals.getLast().scene = dummy(new PreviewShow().mine(v.damageNumbers));
		formerly("Damage numbers", "Damage markers");
		merged("Kills", "What happens when your target falls: an effect where it dies, the world turning into a drawing, and a crown "
				+ "that grows with every kill in a row", Icon.SKULL, Group.COMBAT, List.of(),
			part("Kill effects", "Lightning, fireworks, a vortex and more where your target falls",
				choice(v.killEffect, GameVisuals.KillEffect.NONE, GameVisuals.KillEffect.VORTEX), grid("EFFECT", VisualsArt.killTiles()), opt(v.killSound)),
			part("Cinematic kill", "When you get a kill, the world becomes a drawing for a moment, then fades back", bool(vs.noirKill), null,
				opt(vs.noirSpeed), opt(vs.noirStyle), opt(vs.noirLength)),
			part("Kill streak crown", "Kills in a row build a crown of light over your head, one spike per kill", bool(vs.killCrown), null,
				opt(vs.actionColor), opt(vs.youInFirstPerson, "Also in first person", "Show the crown at the top of your view while you look "
					+ "through your own eyes"), opt(vs.fxCustomColor)));
		visuals.getLast().scene = dummy(new PreviewShow().mine(v.killEffect, GameVisuals.KillEffect.NONE, GameVisuals.KillEffect.VORTEX)
			.mine(vs.noirKill).mine(vs.killCrown));
		// Cinematic kill turns the whole world into a drawing: Peek shows it.
		visuals.getLast().tools = new dev.mordo.kairo.gui.preview.PreviewTools().peek(List.of(vs.noirKill, vs.noirSpeed, vs.noirStyle, vs.noirLength),
			dev.mordo.kairo.render.VoidNoir::peek);
		List<PictureTile> crystalTiles = new ArrayList<>();
		for (VoidSettings.CrystalStyle which : VoidSettings.CrystalStyle.values()) {
			crystalTiles.add(new PictureTile(which.label(), (g, x, y, w, h, a) -> dev.mordo.kairo.gui.pictures.Pictures.draw(g, dev.mordo.kairo.gui.pictures.Pictures.key("crystal", which), x, y, w, h, VisualCard.ART_RADIUS, a),
				() -> vs.crystalStyle.get() == which, () -> vs.crystalStyle.set(which)));
		}
		merged("Crystals", "End crystals as glowing glass with orbiting rings, a dark core with a blazing rim, white-hot plasma or a "
				+ "flickering hologram, and a burst of light when one explodes", Icon.CUBE, Group.COMBAT, List.of(),
			part("Crystal style", "How end crystals look", choice(vs.crystalStyle, VoidSettings.CrystalStyle.VANILLA, VoidSettings.CrystalStyle.PRISM),
				pictures("LOOK", crystalTiles), opt(vs.crystalGlow)),
			part("Crystal pop", "A burst of light, a ring and a ripple when a crystal explodes", bool(vs.crystalPop), null));
		visuals.getLast().scene = new CrystalScene(new VoidCrystalPreview(new PreviewShow()
			.mine(vs.crystalStyle, VoidSettings.CrystalStyle.VANILLA, VoidSettings.CrystalStyle.PRISM).mine(vs.crystalPop)));
		formerly("Crystals", "Prism", "Void core", "Plasma", "Hologram");
		add("Shield flare", "A pattern of light on your shield while you hold it up, lit outwards from where you block a hit", Icon.SHIELD, Group.COMBAT,
			bool(vs.shieldFlare), List.of(vs.shieldFlareColor, vs.shieldFlareRaised, vs.fxCustomColor), null);
		visuals.getLast().scene = VoidScenes.shield(new PreviewShow().mine(vs.shieldFlare));
		add("Mace slam", "A mace smash cracks the ground with light: shards fly up and a wave rolls out, bigger the further you fell", Icon.DROP,
			Group.COMBAT, bool(vs.maceSlam), List.of(vs.maceSlamColor, vs.maceSlamShards, vs.fxCustomColor), null);
		visuals.getLast().scene = VoidScenes.smash(new PreviewShow().mine(vs.maceSlam));
		visuals.getLast().tools = new dev.mordo.kairo.gui.preview.PreviewTools().tryIt(dev.mordo.kairo.render.MaceSlam::sample, 2.2f);
		merged("Death and respawn", "When you die the last picture breaks into shards, the death screen gets Kairo's look, and you come back in a "
				+ "beam of light", Icon.SKULL, Group.COMBAT, List.of(opt(vs.deathColor), opt(vs.fxCustomColor)),
			part("Shatter", "The last thing you saw cracks and falls away in shards", bool(vs.deathShatter), shot("row/death_shatter")),
			part("Restyled death screen", "The same message, score and buttons, in Kairo's look", bool(vs.deathScreen), shot("row/death_screen")),
			part("Respawn beam", "You come back in a short beam of light, with rings sliding down around you", bool(vs.respawnBeam), null));
		visuals.getLast().scene = VoidScenes.respawn(new PreviewShow().mine(vs.respawnBeam));
		visuals.getLast().tools = new dev.mordo.kairo.gui.preview.PreviewTools().tryIt(dev.mordo.kairo.render.DeathFx::sample, 3.1f);
		var hitSounds = dev.mordo.kairo.core.ModuleManager.get(dev.mordo.kairo.mods.HitSounds.class);
		add("Sound pack", "A matching hit, critical hit and kill sound", Icon.VOLUME, Group.COMBAT,
			choice(hitSounds.pack, dev.mordo.kairo.mods.HitSounds.Pack.NONE, dev.mordo.kairo.mods.HitSounds.Pack.VOID), List.of(hitSounds.packVolume),
			grid("PACK (CLICK TO HEAR IT)", VisualsArt.soundPackTiles()));
		add("Totem blast", "Golden rays and a slow ripple when a totem saves you", Icon.TOTEM, Group.COMBAT, bool(vs.totemBlast), List.of(), null);
		visuals.getLast().tools = new dev.mordo.kairo.gui.preview.PreviewTools().peek(List.of(vs.totemBlast),
			dev.mordo.kairo.render.VoidFx::peekTotemBlast);
		visuals.getLast().scene = new dev.mordo.kairo.gui.preview.PlayerScene(net.minecraft.world.level.block.Blocks.POLISHED_DEEPSLATE,
			new dev.mordo.kairo.gui.preview.TotemPopEffects(), false);
		add("Light particles", "Effects become sparks, shards and rings of light instead of Minecraft's pixel particles", Icon.SPARKLE,
			Group.COMBAT, bool(vs.lightParticles), List.of(), null);

		// Hand
		add("Attack animation", "How your weapon moves when you swing", Icon.SWORD, Group.HAND,
			choice(v.swingStyle, GameVisuals.SwingStyle.VANILLA, GameVisuals.SwingStyle.SLASH), List.of(v.swingDuration), grid("STYLE", VisualsArt.swingTiles()));
		visuals.getLast().scene = hand(HandPreview.Mode.ATTACK, new PreviewShow().mine(v.swingStyle, GameVisuals.SwingStyle.VANILLA, GameVisuals.SwingStyle.SLASH));
		add("Mining animation", "How your tool moves while you break blocks", Icon.CUBE, Group.HAND,
			choice(v.miningStyle, GameVisuals.MiningStyle.VANILLA, GameVisuals.MiningStyle.SMOOTH), List.of(v.miningDuration), grid("STYLE", VisualsArt.miningTiles()));
		visuals.getLast().scene = hand(HandPreview.Mode.MINING, new PreviewShow().mine(v.miningStyle, GameVisuals.MiningStyle.VANILLA, GameVisuals.MiningStyle.SMOOTH));
		add("Inspect", "Show off the item in your hand with a key, like in shooters", Icon.KEYBOARD, Group.HAND, inspectBinding(v),
			List.of(v.inspectKey), grid("STYLE", VisualsArt.inspectTiles()));
		visuals.getLast().scene = hand(HandPreview.Mode.INSPECT, new PreviewShow());
		merged("Weapon light", "Light on your weapon: a streak behind the blade, a blade of light when you swing, rings that fill as your "
				+ "attack charges and light at the tip of your arrow", Icon.SPARKLE, Group.HAND, List.of(),
			part("Swing trail", "A glowing streak follows the blade", bool(v.swingTrail), null, opt(v.swingTrailRainbow)),
			part("Energy blades", "Your weapon leaves a blade of light when you swing, brighter on critical hits", bool(vs.slashes), null,
				opt(vs.slashSize), opt(vs.slashGlow)),
			part("Weapon aura", "Rings of light and runes round your sword, axe or mace that fill as your attack charges", bool(vs.weaponAura), null,
				opt(vs.actionColor), opt(vs.fxCustomColor)),
			part("Bow charge", "Light gathers at the arrow's tip as you draw a bow or load a crossbow, and bursts when you let go", bool(vs.bowCharge), null,
				opt(vs.bowChargeFlash), opt(vs.actionColor), opt(vs.fxCustomColor)));
		visuals.getLast().scene = new VoidScenes.InTurn()
			.add(hand(HandPreview.Mode.ATTACK, new PreviewShow().mine(v.swingTrail).mine(vs.slashes).mine(vs.weaponAura)), 3.9f,
				() -> v.swingTrail.getNormal() || vs.slashes.getNormal() || vs.weaponAura.getNormal())
			.add(VoidScenes.bow(new PreviewShow().mine(vs.bowCharge)), 5.4f, vs.bowCharge::getNormal);
		merged("Held item", "A shimmer or a glowing outline on what you hold, and the enchantment shine in another colour", Icon.SUN, Group.HAND,
			List.of(),
			part("Held item glow", "A shimmer or a glowing outline on what you hold", choice(v.heldShine, GameVisuals.HeldShine.NONE,
				GameVisuals.HeldShine.OUTLINE), grid("LOOK", VisualsArt.shineTiles())),
			part("Enchant colour", "Recolour the enchantment shine on every item", choice(v.glintColor, GameVisuals.GlintColor.VANILLA,
				GameVisuals.GlintColor.ACCENT), grid("COLOUR", VisualsArt.glintTiles()), opt(v.glintCustom)));
		visuals.getLast().scene = hand(HandPreview.Mode.ATTACK, new PreviewShow().mine(v.heldShine, GameVisuals.HeldShine.NONE, GameVisuals.HeldShine.BOTH)
			.mine(v.glintColor, GameVisuals.GlintColor.VANILLA, GameVisuals.GlintColor.RAINBOW));

		// World
		merged("Ambient lights", "Light hanging in the air around you: drifting ribbons, small motes, waves sweeping over the land, "
				+ "streams on the ground and fireflies at night", Icon.SPARKLE, Group.WORLD, List.of(opt(vs.ribbonColor)),
			part("Light ribbons", "Long ribbons of light drifting through the air around you, like an aurora you walk through", bool(vs.worldRibbons),
				null, opt(vs.ribbonAmount, "Amount", ""), opt(vs.ribbonsByDay)),
			part("Floating motes", "Small lights hanging in the air around you that drift, glow and fade", bool(vs.motes), null,
				opt(vs.moteAmount, "Amount", "")),
			part("Pulse grid", "Waves of light sweep out from you over the land, lighting its shape up as a mesh", bool(vs.pulseGrid), null),
			part("Light rivers", "Streams of light flowing over the ground that bend aside round your feet", bool(vs.lightRivers), null),
			part("Fireflies", "Little lights drift over grass and flowers at night", bool(vs.fireflies), null));
		merged("Block effects", "Broken blocks burst into shards of light, and a block you place lights up along its edges", Icon.BOX, Group.WORLD,
			List.of(),
			part("Block shatter", "Broken blocks burst into shards of light in their own colour", bool(vs.blockShatter), null),
			part("Place pulse", "A block you place lights up along its edges and sends a frame of light outwards", bool(vs.placePulse), null,
				opt(vs.actionColor), opt(vs.fxCustomColor)));
		visuals.getLast().scene = new dev.mordo.kairo.gui.preview.BlockScene(new dev.mordo.kairo.gui.preview.VoidBlockPreview());
		add("Block overlay", "An animated overlay on the block you look at: brackets, a scan, a hologram grid or a pulse", Icon.CROSSHAIR, Group.WORLD,
			choice(vs.blockOverlay, VoidSettings.BlockOverlay.NONE, VoidSettings.BlockOverlay.BRACKETS), List.of(vs.blockOverlayColor, vs.overlayGlide, vs.fxCustomColor),
			grid("STYLE", tiles(vs.blockOverlay, VoidSettings.BlockOverlay.NONE, Icon.CUBE)));
		visuals.getLast().scene = new BlockScene(new VoidOverlayPreview(new PreviewShow()
			.mine(vs.blockOverlay, VoidSettings.BlockOverlay.NONE, VoidSettings.BlockOverlay.BRACKETS)));
		merged("XP glow", "XP orbs as soft lights or little stars that trail behind as they fly to you, and a ring of light when you level up",
				Icon.PLUS, Group.WORLD, List.of(),
			part("XP orbs", "In the same green and gold as Minecraft's", choice(vs.xpStyle, VoidSettings.XpStyle.VANILLA, VoidSettings.XpStyle.MOTES),
				grid("STYLE", shots(vs.xpStyle, "xp"))),
			part("Level-up ring", "A ring of light goes out from you when you level up", bool(vs.xpLevelRing), null));
		visuals.getLast().scene = VoidScenes.orbs(new PreviewShow().mine(vs.xpStyle, VoidSettings.XpStyle.VANILLA, VoidSettings.XpStyle.MOTES).mine(vs.xpLevelRing));
		merged("Portal glow", "Nether portals turn like a slow vortex, and End portals open onto a deeper field of stars with light rising from them",
				Icon.GLOBE, Group.WORLD, List.of(opt(vs.portalStrength)),
			part("Nether portals", "A slow vortex, with motes of light drifting out", bool(vs.netherGlow), shot("row/nether_portal")),
			part("End portals", "A deeper starfield and light rising, on End portals and gateways", bool(vs.endGlow), shot("row/end_portal")));
		visuals.getLast().art = (g, x, y, w, h, a) -> dev.mordo.kairo.gui.pictures.Pictures.draw(g, !vs.netherGlow.getNormal() && vs.endGlow.getNormal()
			? "row/end_portal" : "row/nether_portal", x, y, w, h, VisualCard.ART_RADIUS, a);
		visuals.getLast().tools = new dev.mordo.kairo.gui.preview.PreviewTools().peek(visuals.getLast().settings());
		add("Projectile trails", "Arrows, pearls, tridents and snowballs leave a trail", Icon.ARROW_RIGHT, Group.WORLD,
			choice(v.projectileTrail, GameVisuals.ProjectileTrail.NONE, GameVisuals.ProjectileTrail.ACCENT), List.of(v.trailOnlyMine),
			grid("TRAIL", VisualsArt.projectileTiles()));
		visuals.getLast().scene = new ArrowScene(new PreviewShow().mine(v.projectileTrail, GameVisuals.ProjectileTrail.NONE, GameVisuals.ProjectileTrail.ACCENT));
		add("Item physics", "Dropped items lie flat and tumble as they fall", Icon.DROP, Group.WORLD, bool(v.itemPhysics), List.of(v.rareItemGlow), null);
		visuals.getLast().scene = new DropScene(new PreviewShow().mine(v.itemPhysics).mine(v.rareItemGlow));
		add("Explosions", "Bigger blasts, camera shake and a flash", Icon.FLAME, Group.WORLD,
			choice(v.explosionStyle, GameVisuals.ExplosionStyle.VANILLA, GameVisuals.ExplosionStyle.SHOCKWAVE), List.of(v.explosionShake, v.explosionFlash),
			grid("STYLE", VisualsArt.explosionTiles()));
		add("Nametags", "Players' names with a style: glass, neon, hologram or a shimmer. They show only when Minecraft would show them",
			Icon.USER, Group.WORLD, choice(vs.nametags, VoidSettings.NametagStyle.VANILLA, VoidSettings.NametagStyle.GLASS), List.of(vs.ownNametag),
			grid("STYLE", tiles(vs.nametags, VoidSettings.NametagStyle.VANILLA, Icon.USER)));

		// Sky
		sky();
		merged("Sky wonders", "Things far up in the sky: ribbons of aurora, falling comets, huge crystals, wire shapes, a tear of light and constellations",
				Icon.SPARKLE, Group.SKY, List.of(opt(vs.ribbonColor)),
			part("Aurora", "Living ribbons of light winding across the night sky, or curtains in the north", bool(vs.aurora),
				grid("STYLE", tiles(vs.auroraStyle, null, Icon.SPARKLE)), opt(vs.auroraColor), opt(vs.auroraStrength)),
			part("Starfall", "Comets of light streak down all around you and land in rings of light on the ground", bool(vs.starfall), null,
				opt(vs.starfallAmount, "Amount", "")),
			part("Sky crystals", "Huge turning crystals of light hovering over the land, with orbiting rings and a beam", bool(vs.skyCrystals), null),
			part("Sky shapes", "Vast wire shapes, gyroscopes and gates of light far up in the sky", bool(vs.skyShapes), null),
			part("Rift", "A tear in the sky: a crack of light with a dark gap, rings leaning in and shards circling", bool(vs.rift), null),
			part("Constellations", "Star pictures of Minecraft's own creatures and tools, drawn in thin lines at night", bool(vs.constellations), null,
				opt(vs.constellationGlow), opt(vs.constellationNames)));
		merged("Reactive sky", "The sky answers you: a ripple of light when you get a kill, and a slow golden glow when a totem saves you", Icon.SIGNAL,
				Group.SKY, List.of(opt(vs.skyReactColor), opt(vs.fxCustomColor)),
			part("Kill ripple", "Light runs across the sky from where your target fell", bool(vs.skyKillRipple), null),
			part("Totem glow", "The sky glows gold for a moment when a totem saves you", bool(vs.skyTotemGlow), null));
		visuals.getLast().tools = new dev.mordo.kairo.gui.preview.PreviewTools().tryIt(dev.mordo.kairo.render.SkyReact::sample, 4f);
		atmosphere();

		// You: only ever around and on your own player.
		merged("Aura", "Light around you: shapes floating round you, and angular lines and runes turning about you", Icon.SPARKLE, Group.YOU,
			List.of(opt(vs.auraSize), opt(vs.youInFirstPerson)),
			part("Aura", "Shapes of light floating around you: orbiting cubes, ribbons, prism shards or halo rings",
				choice(vs.aura, VoidSettings.AuraStyle.NONE, VoidSettings.AuraStyle.CUBES), grid("STYLE", tiles(vs.aura, VoidSettings.AuraStyle.NONE, Icon.SPARKLE)),
				opt(vs.auraColor, "Colour", ""), opt(vs.auraSpeed, "Speed", ""), opt(vs.fxCustomColor)),
			part("Line glyphs", "Animated angular lines turning around you: ticks, brackets and runes", bool(vs.glyphs), null,
				opt(vs.glyphColor, "Colour", "")));
		visuals.getLast().scene = player(new PreviewShow().mine(vs.aura, VoidSettings.AuraStyle.NONE, VoidSettings.AuraStyle.CUBES).mine(vs.glyphs));
		add("Player trail", "A fading trail of light behind you as you move", Icon.TRAIL, Group.YOU,
			choice(vs.playerTrail, VoidSettings.TrailStyle.NONE, VoidSettings.TrailStyle.RIBBON), List.of(vs.trailColor, vs.trailLength, vs.fxCustomColor),
			grid("STYLE", shots(vs.playerTrail, "trail")));
		visuals.getLast().scene = player(new PreviewShow().mine(vs.playerTrail, VoidSettings.TrailStyle.NONE, VoidSettings.TrailStyle.RIBBON));
		add("Your look", "An outline, a glow or a hologram look on your own player (never on others)", Icon.USER, Group.YOU,
			choice(vs.selfLook, VoidSettings.SelfLook.NONE, VoidSettings.SelfLook.HOLOGRAM), List.of(opt(vs.auraColor, "Colour", "")),
			grid("LOOK", tiles(vs.selfLook, VoidSettings.SelfLook.NONE, Icon.USER)), List.of());
		visuals.getLast().scene = player(new PreviewShow().mine(vs.selfLook, VoidSettings.SelfLook.NONE, VoidSettings.SelfLook.HOLOGRAM));
		merged("Movement effects", "Light as you move: rings when you jump, ripples where you step, streaks when you rush, trails from your "
				+ "elytra and a burst where your ender pearl lands", Icon.JUMP, Group.YOU, List.of(),
			part("Jump effects", "A puff, ring or sparkles when you jump and land", choice(v.jumpEffect, GameVisuals.JumpEffect.NONE,
				GameVisuals.JumpEffect.RING), grid("STYLE", VisualsArt.jumpTiles()), opt(v.landingEffect)),
			part("Footstep ripples", "Every step sends a ring of light over the ground; landing makes a big one", bool(vs.footsteps), null,
				opt(vs.actionColor)),
			part("Rush streaks", "Lines of light stream past when you sprint-jump or fall fast, and a ring when you start sprinting",
				bool(vs.rushStreaks), null, opt(vs.actionColor), opt(vs.fxCustomColor)),
			part("Elytra trails", "Light streams from your wingtips while you glide, and bursts when a firework pushes you on",
				choice(vs.elytraTrail, VoidSettings.ElytraTrail.NONE, VoidSettings.ElytraTrail.RIBBONS), grid("STYLE", shots(vs.elytraTrail, "elytra")),
				opt(vs.elytraTrailLength), opt(vs.elytraOnlyMe), opt(vs.actionColor)),
			part("Teleport warp", "When your ender pearl lands, the spot you left falls in on itself and light bursts out where you arrive",
				bool(vs.teleportWarp), null, opt(vs.teleportColor), opt(vs.teleportScreen),
				opt(v.pearlRipple, "Landing ring", "A ring of particles where any ender pearl lands"), opt(vs.fxCustomColor)));
		visuals.getLast().scene = new VoidScenes.InTurn()
			.add(player(new PreviewShow().mine(v.jumpEffect, GameVisuals.JumpEffect.NONE, GameVisuals.JumpEffect.RING)
				.mine(v.landingEffect).mine(vs.footsteps).mine(vs.rushStreaks)), 5.2f,
				() -> v.jumpEffect.getNormal() != GameVisuals.JumpEffect.NONE || vs.footsteps.getNormal() || vs.rushStreaks.getNormal())
			.add(VoidScenes.glide(new PreviewShow().mine(vs.elytraTrail, VoidSettings.ElytraTrail.NONE, VoidSettings.ElytraTrail.RIBBONS)), 4.5f,
				() -> vs.elytraTrail.getNormal() != VoidSettings.ElytraTrail.NONE)
			.add(VoidScenes.teleport(new PreviewShow().mine(vs.teleportWarp)), 3.8f, vs.teleportWarp::getNormal);
		visuals.getLast().tools = new dev.mordo.kairo.gui.preview.PreviewTools().tryIt("Try the teleport", dev.mordo.kairo.render.TeleportFx::sample, 1.4f);
		add("Companion", "A small light that floats by your shoulder, answers your hits and turns gold when a totem saves you. Only you see it",
			Icon.SPARKLE, Group.YOU, choice(vs.companion, VoidSettings.CompanionStyle.NONE, VoidSettings.CompanionStyle.ORB),
			List.of(vs.companionColor, vs.companionSize, vs.companionFirstPerson, vs.fxCustomColor), grid("STYLE", shots(vs.companion, "companion")));
		visuals.getLast().scene = new PlayerScene(net.minecraft.world.level.block.Blocks.POLISHED_DEEPSLATE, new VoidPlayerPreview(new PreviewShow()
			.mine(vs.companion, VoidSettings.CompanionStyle.NONE, VoidSettings.CompanionStyle.ORB)), false).span(4.7f);

		// Screen
		add("Colour filter", "Cinematic, neon, noir, vaporwave and more", Icon.IMAGE, Group.SCREEN,
			choice(v.filter, GameVisuals.Filter.NONE, GameVisuals.Filter.CINEMATIC), List.of(v.filterStrength, v.saturation, v.contrast),
			grid("FILTER", VisualsArt.filterTiles()));
		// Lens: five sliders on one page; each counts as "on" above zero.
		merged("Lens", "The camera's own look: bright things glowing, darker corners, colour fringes, a fine grain and cinema bars", Icon.CAMERA,
			Group.SCREEN, List.of(opt(v.glow, "Bloom", "Bright things glow: the sky, fire, lava, your blades"), opt(v.vignette, "Vignette",
				"Darker corners"), opt(v.accentVignette), opt(v.chromatic, "Colour fringes", "Colour fringes towards the edges"),
				opt(v.grain, "Film grain", "A fine moving grain"), opt(v.letterbox, "Cinema bars", "Black bars top and bottom")),
			hidden("Bloom", slider(v.glow, 0, 0.5)), hidden("Vignette", slider(v.vignette, 0, 0.5)), hidden("Colour fringes", slider(v.chromatic, 0, 0.4)),
			hidden("Film grain", slider(v.grain, 0, 0.4)), hidden("Cinema bars", slider(v.letterbox, 0, 0.6)));
		merged("Motion", "The picture smears as you turn, and streaks run past the edges when you move fast", Icon.REFRESH, Group.SCREEN, List.of(),
			part("Motion blur", "Smears the picture as you turn", slider(v.motionBlur, 0, 0.5), null, opt(v.motionBlur, "Strength", ""),
				opt(v.motionBlurTurning)),
			part("Speed lines", "Streaks at the edges when you move fast", slider(v.speedLines, 0, 0.6), null, opt(v.speedLines, "Strength", "")));
		add("Low health", "The edges beat red when you're about to die", Icon.HEART, Group.SCREEN, bool(v.lowHealthPulse), List.of(), null);
		// Rows that change the whole picture: a real picture of it, and Peek to see it on your world.
		java.util.Map<String, String> rowPictures = java.util.Map.of("Light particles", "light_particles", "Ambient lights", "ambient_lights",
			"Explosions", "explosions", "Reactive sky", "reactive_sky", "Sky wonders", "sky_wonders", "Lens", "lens", "Motion", "motion", "Low health", "low_health");
		for (Visual sv : visuals) {
			String key = rowPictures.get(sv.name());
			if (key != null && sv.scene == null) {
				String picture = dev.mordo.kairo.gui.pictures.VoidPictures.row(key);
				sv.art = (g, x, y, w, h, a) -> dev.mordo.kairo.gui.pictures.Pictures.draw(g, picture, x, y, w, h, VisualCard.ART_RADIUS, a);
			}
			if (sv.name().equals("Colour filter")) {
				sv.art = (g, x, y, w, h, a) -> dev.mordo.kairo.gui.pictures.Pictures.draw(g, dev.mordo.kairo.gui.pictures.Pictures.key("filter", v.filter.get()), x, y, w, h, VisualCard.ART_RADIUS, a);
			}
			if (sv.group() == Group.SKY || sv.name().equals("Ambient lights")) {
				sv.tools = (sv.tools == null ? new dev.mordo.kairo.gui.preview.PreviewTools() : sv.tools).peek(sv.settings());
			}
		}
		// Screen effects: Peek fades the menu out to show them on the world.
		for (Visual sv : visuals) {
			if (sv.group() == Group.SCREEN) {
				sv.tools = new dev.mordo.kairo.gui.preview.PreviewTools().peek(sv.settings(),
					sv.name().equals("Low health") ? dev.mordo.kairo.render.ScreenFx::peekLowHealth : () -> {
					});
			}
		}

		buildInterface(vs, cs);
	}

	/** Client → Interface: one page, a section per part of the client. */
	private void buildInterface(VoidSettings vs, ClientSettings cs) {
		boolean themes = dev.mordo.kairo.gui.widgets.ThemePicker.available();
		List<Setting<?>> theme = new ArrayList<>();
		if (themes) {
			theme.addAll(dev.mordo.kairo.api.Addons.menuLookSettings());
			theme.addAll(dev.mordo.kairo.api.Addons.hudLookSettings());
		}
		theme.addAll(List.of(cs.wallpaperColors, cs.accent, cs.tintBackgrounds, cs.backgroundTint, cs.tintText, cs.textTint, cs.accentEverywhere));
		SettingsList.Section swatches = new dev.mordo.kairo.gui.widgets.WallpaperSwatches(true).section();
		SettingsList.Section picker = dev.mordo.kairo.gui.widgets.ThemePicker.section();
		sections.add(new Section(themes ? "Theme" : "Colours", Icon.SPARKLE, !themes ? swatches : (g, x, y, w, mx, my, fade, put) -> {
			float h = picker.render(g, x, y, w, mx, my, fade, put);
			return h + swatches.render(g, x, y + h, w, mx, my, fade, put);
		}, theme));

		List<PickTile> ringTiles = new ArrayList<>();
		for (RingSection rs : RingSection.values()) {
			if (!rs.available()) {
				continue;
			}
			ringTiles.add(PickTile.icon(rs.title, rs.icon, 0xFFE6EEF6, () -> RingSection.isShown(rs), () -> {
				if (!RingSection.toggle(rs)) {
					dev.mordo.kairo.gui.Toasts.show("The ring holds 3 to 8 segments", Theme.accent());
				}
			}));
		}
		List<Setting<?>> ring = new ArrayList<>();
		if (dev.mordo.kairo.api.Addons.hasHomeMenus()) {
			// Only with an addon that adds a home menu: what Right Shift opens instead of the ring.
			ring.add(cs.homeMenu);
			ring.addAll(dev.mordo.kairo.api.Addons.homeMenuSettings());
		}
		ring.add(cs.livingRing);
		sections.add(new Section("Ring", Icon.GRID, grid("SEGMENTS (3 TO 8)", ringTiles), ring));
		sections.add(new Section("HUD", Icon.LAYOUT, previewSection(WHOLE_HUD, 230), List.of(vs.hudStyle, vs.keyRipples)));
		sections.add(new Section("Menus", Icon.WORLD, null, List.of(cs.menuFx, cs.backgroundDim, cs.panelEdgeLight, cs.pauseKairoButton,
			cs.pauseModsButton, cs.pauseVisualsButton, cs.pauseCosmeticsButton, cs.inventoryCosmeticsButton)));
		sections.add(new Section("Size", Icon.VIEW_LARGE, previewSection(WHOLE_HUD, 230), List.of(cs.menuScale, cs.menusFollowGuiScale, cs.mainMenuScale, cs.hudScale)));
		sections.add(new Section("Motion", Icon.GAUGE, motionSample(), List.of(cs.reduceMotion, cs.reduceFlashing, cs.animationSpeed)));
		for (dev.mordo.kairo.api.Addons.Tab tab : dev.mordo.kairo.api.Addons.visualsTabs()) {
			// An addon's own tab becomes a section.
			var tabPreview = dev.mordo.kairo.api.Addons.tabPreview(tab.name());
			sections.add(new Section(tab.name(), tab.icon(), tabPreview == null ? null : previewSection(tabPreview, tabPreview.previewHeight()),
				tab.settings()));
		}
	}

	/** Your whole HUD, small: the real one, as in game. */
	private static final dev.mordo.kairo.gui.preview.HudSlice WHOLE_HUD = new dev.mordo.kairo.gui.preview.HudSlice(0, 0, 0, 0, -1, -1, 1);

	/** A preview box {@code h} tall at the top of a section. */
	private SettingsList.Section previewSection(dev.mordo.kairo.gui.Previewable preview, float h) {
		return (g, x, y, w, mx, my, fade, put) -> {
			dev.mordo.kairo.gui.preview.PreviewBox.frame(g, x, y, w, h, fade);
			if (fade > 0.6f) {
				g.enableScissor(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h));
				preview.drawPreview(g, x + w / 2, y + h / 2, w - 16, h - 16, menu.unit());
				g.disableScissor();
			}
			return h + 12;
		};
	}

	/** Motion: real switches flipping now and then, at your animation speed (still with Reduce motion). */
	private SettingsList.Section motionSample() {
		List<dev.mordo.kairo.gui.widgets.ToggleSwitch> toggles = new ArrayList<>();
		for (int i = 0; i < 3; i++) {
			int k = i;
			toggles.add(new dev.mordo.kairo.gui.widgets.ToggleSwitch(new Binding<>() {
				@Override
				public Boolean get() {
					return (System.currentTimeMillis() / 1400 + k) % 2 == 0;
				}

				@Override
				public void set(Boolean value) {
				}
			}));
		}
		return (g, x, y, w, mx, my, fade, put) -> {
			float h = 64;
			Shapes.rect(g, x, y, w, h, 14, Colors.multiplyAlpha(dev.mordo.kairo.gui.preview.PreviewRenderer.BACKDROP, fade),
				Colors.multiplyAlpha(Theme.BORDER, fade), 1);
			Fonts.draw(g, Typeface.MONO_BOLD, "PREVIEW", x + 14, y + 12, 8, Theme.text(0.4f, fade), Fonts.Align.LEFT, 1.6f, false);
			float tw = dev.mordo.kairo.gui.widgets.ToggleSwitch.WIDTH;
			float gap = 26;
			float start = x + w / 2 - (tw * 3 + gap * 2) / 2;
			for (int i = 0; i < toggles.size(); i++) {
				var t = toggles.get(i);
				t.bounds(start + i * (tw + gap), y + h / 2 - dev.mordo.kairo.gui.widgets.ToggleSwitch.HEIGHT / 2f + 4, tw,
					dev.mordo.kairo.gui.widgets.ToggleSwitch.HEIGHT);
				t.render(g, -1, -1, fade, false);
			}
			return h + 12;
		};
	}

	private void add(String name, String description, Icon icon, Group group, @Nullable Binding<Boolean> on, List<Setting<?>> settings,
					 SettingsList.@Nullable Section header) {
		add(name, description, icon, group, on, settings, header, (VisualCard.Art) null);
	}

	private void add(String name, String description, Icon icon, Group group, @Nullable Binding<Boolean> on, List<Setting<?>> settings,
					 SettingsList.@Nullable Section header, VisualCard.@Nullable Art art) {
		List<SettingsList.Entry> options = new ArrayList<>();
		for (Setting<?> setting : settings) {
			options.add(SettingsList.Entry.of(setting));
		}
		visuals.add(new Visual(name, description, icon, group, on, options, List.of(), header, art, row(name, icon, on)));
	}

	private void add(String name, String description, Icon icon, Group group, @Nullable Binding<Boolean> on, List<SettingsList.Entry> options,
					 SettingsList.@Nullable Section header, List<Part> parts) {
		visuals.add(new Visual(name, description, icon, group, on, options, parts, header, null, row(name, icon, on)));
	}

	/**
	 * A row made of several visuals: one switch for all of them (on while any part is on; off and on again brings
	 * back the same parts), and a block per part in its detail. A star on a part's old row moves here.
	 */
	private void merged(String name, String description, Icon icon, Group group, List<SettingsList.Entry> shared, Part... parts) {
		List<Binding<Boolean>> ons = new ArrayList<>();
		for (Part part : parts) {
			if (part.on() != null) {
				ons.add(part.on());
			}
			if (!part.name().isEmpty() && !part.name().equals(name)) {
				formerly(name, part.name());
			}
		}
		visuals.add(new Visual(name, description, icon, group, all(ons), shared, List.of(parts), null, null, row(name, icon, all(ons))));
	}

	/**
	 * One switch per row: a part with a style picker has no switch of its own; its picker's "None" or "Vanilla" turns it
	 * off (the same saved value as the old switch). Parts that are only on or off keep theirs.
	 */
	private static Part part(String name, String description, Binding<Boolean> on, SettingsList.@Nullable Section header, SettingsList.Entry... options) {
		boolean picker = header != null && CHOICES.containsKey(on);
		return new Part(name, description, on, !picker, () -> true, header, List.of(options));
	}

	/** A part with no block of its own: it only counts for the row's switch (Lens: each slider is the part). */
	private static Part hidden(String name, Binding<Boolean> on) {
		return new Part(name, null, on, false, () -> false, null, List.of());
	}

	private static SettingsList.Entry opt(Setting<?> setting) {
		return SettingsList.Entry.of(setting);
	}

	private static SettingsList.Entry opt(Setting<?> setting, String label, String description) {
		return new SettingsList.Entry(setting, label, description);
	}

	/** The switch of a merged row. */
	private final Map<List<Binding<Boolean>>, Binding<Boolean>> mergedOns = new HashMap<>();

	private Binding<Boolean> all(List<Binding<Boolean>> parts) {
		return mergedOns.computeIfAbsent(parts, k -> {
			boolean[] remembered = new boolean[parts.size()];
			boolean[] known = {false};
			return new Binding<>() {
				@Override
				public Boolean get() {
					for (Binding<Boolean> part : parts) {
						if (part.get()) {
							return true;
						}
					}
					return false;
				}

				@Override
				public void set(Boolean value) {
					if (value) {
						boolean any = false;
						for (int i = 0; known[0] && i < parts.size(); i++) {
							if (remembered[i]) {
								parts.get(i).set(true);
								any = true;
							}
						}
						if (!any) {
							parts.getFirst().set(true);
						}
					} else {
						for (int i = 0; i < parts.size(); i++) {
							remembered[i] = parts.get(i).get();
							if (remembered[i]) {
								parts.get(i).set(false);
							}
						}
						known[0] = true;
					}
				}
			};
		});
	}

	/** Old row names (0.4.x and earlier 0.5.0 builds) that now live in {@code row}: favourites and search follow them. */
	private static void formerly(String row, String... names) {
		List<String> list = FORMERLY.computeIfAbsent(row, k -> new ArrayList<>());
		for (String name : names) {
			if (!list.contains(name)) {
				list.add(name);
			}
		}
	}

	/** Sky: Minecraft's, cosmic or your picture, with rich sunsets and depth fog for every choice. */
	private void sky() {
		VoidSettings vs = VoidSettings.INSTANCE;
		int[] last = {1};
		Binding<Boolean> picked = new Binding<>() {
			@Override
			public Boolean get() {
				return vs.cosmicSky.getNormal() || vs.customSky.getNormal();
			}

			@Override
			public void set(Boolean value) {
				if (value) {
					vs.cosmicSky.set(last[0] == 1);
					vs.customSky.set(last[0] == 2);
				} else {
					last[0] = vs.customSky.getNormal() ? 2 : 1;
					vs.cosmicSky.set(false);
					vs.customSky.set(false);
				}
			}
		};
		List<PickTile> skies = List.of(
			PickTile.picture("Normal", "sky/vanilla", () -> !picked.get(), () -> picked.set(false)),
			PickTile.picture("Cosmic", "sky/cosmic", () -> vs.cosmicSky.getNormal() && !vs.customSky.getNormal(), () -> {
				vs.customSky.set(false);
				vs.cosmicSky.set(true);
			}),
			PickTile.icon("Your picture", Icon.IMAGE, 0xFFE6EEF6, vs.customSky::getNormal, () -> {
				vs.cosmicSky.set(false);
				vs.customSky.set(true);
			}));
		merged("Sky", "Minecraft's own sky, a cosmic night with a turning galaxy and a ringed planet, or your own picture, with another moon, "
				+ "glowing clouds, deeper sunsets and a haze on distant land", Icon.SUN, Group.SKY, List.of(),
			new Part("", null, picked, false, () -> true, grid("SKY", skies), List.of()),
			new Part("Cosmic sky", null, null, false, () -> vs.cosmicSky.getNormal() && !vs.customSky.getNormal(), null,
				List.of(opt(vs.planet), opt(vs.shootingStars))),
			new Part("Your picture", null, null, false, vs.customSky::getNormal, skyPictures(),
				List.of(opt(vs.skyTime), opt(vs.skyBrightness), opt(vs.skySpin), opt(vs.skyStars))),
			part("Moon", "Another moon in place of Minecraft's. It still shows the moon's phase", choice(vs.moonStyle, VoidSettings.MoonStyle.VANILLA,
				VoidSettings.MoonStyle.CRESCENT), grid("MOON", shots(vs.moonStyle, "moon")), opt(vs.moonSize), opt(vs.moonHalo)),
			part("Clouds", "Minecraft's clouds with a soft glow inside, or a line of light along their edges", choice(vs.cloudStyle,
				VoidSettings.CloudStyle.VANILLA, VoidSettings.CloudStyle.GLOW), grid("CLOUDS", shots(vs.cloudStyle, "cloud")), opt(vs.cloudColor),
				opt(vs.cloudGlow), opt(vs.fxCustomColor)),
			part("Rich sunsets", "Deeper, warmer colours at sunrise and sunset", bool(vs.sunsets), null),
			part("Depth fog", "Distant land fades into a sky-coloured haze", slider(vs.depthFog, 0, 0.5), null, opt(vs.depthFog, "Strength", "")));
		visuals.getLast().art = (g, x, y, w, h, a) -> dev.mordo.kairo.gui.pictures.Pictures.draw(g, vs.cosmicSky.getNormal() ? "sky/cosmic" : "sky/vanilla", x, y, w, h,
			VisualCard.ART_RADIUS, a);
		formerly("Sky", "Custom sky");
	}

	private VisualRow row(String name, Icon icon, @Nullable Binding<Boolean> on) {
		return new VisualRow(name, icon, on, () -> open != null && open.name().equals(name), () -> {
			for (Visual v : visuals) {
				if (v.name().equals(name)) {
					select(v);
				}
			}
			for (Visual v : presetCards) {
				if (v.name().equals(name)) {
					select(v);
				}
			}
		}, () -> isFavourite(name), () -> toggleFavourite(name));
	}

	/** One row for the atmosphere: its detail shows every atmosphere's picture to pick from. */
	private void atmosphere() {
		VoidSettings vs = VoidSettings.INSTANCE;
		List<PictureTile> tiles = new ArrayList<>();
		tiles.add(new PictureTile("None", (g, x, y, w, h, a) -> dev.mordo.kairo.gui.pictures.Pictures.draw(g, dev.mordo.kairo.gui.pictures.Pictures.key("atmosphere", Atmosphere.NONE), x, y, w, h, VisualCard.ART_RADIUS, a),
			() -> vs.atmosphere.get() == Atmosphere.NONE, () -> vs.atmosphere.set(Atmosphere.NONE)));
		for (Atmosphere which : Atmosphere.values()) {
			if (which == Atmosphere.NONE) {
				continue;
			}
			tiles.add(new PictureTile(which.label(), (g, x, y, w, h, a) -> dev.mordo.kairo.gui.pictures.Pictures.draw(g, dev.mordo.kairo.gui.pictures.Pictures.key("atmosphere", which), x, y, w, h, VisualCard.ART_RADIUS, a),
				() -> vs.atmosphere.get() == which, () -> vs.atmosphere.set(which)));
		}
		List<Setting<?>> settings = List.of(vs.atmosphereStrength, vs.atmosphereParticles, vs.snowGround);
		add("Atmosphere", "The whole world in one mood: a blizzard, open space, a blood moon, an inferno, sakura, toxic fog, the deep sea, "
				+ "synthwave or a storm. Pick one below", Icon.GLOBE, Group.SKY,
			choice(vs.atmosphere, Atmosphere.NONE, Atmosphere.GALAXY), settings, pictures("ATMOSPHERE", tiles),
			(g, x, y, w, h, a) -> dev.mordo.kairo.gui.pictures.Pictures.draw(g, dev.mordo.kairo.gui.pictures.Pictures.key("atmosphere", vs.atmosphere.get()), x, y, w, h, VisualCard.ART_RADIUS, a));
	}

	private static SettingsList.Section grid(String title, List<PickTile> tiles) {
		return (g, x, y, w, mx, my, fade, put) -> PickTile.grid(g, title, tiles, x, y, w, fade, put);
	}

	/** A tile with a real picture for every style of a setting (pictures/&lt;kind&gt;/&lt;style&gt;); one without (None) gets a cross. */
	private static <E extends Enum<E> & EnumSetting.Labeled> List<PickTile> shots(EnumSetting<E> setting, String kind) {
		List<PickTile> list = new ArrayList<>();
		for (E value : setting.values()) {
			java.util.function.BooleanSupplier picked = () -> setting.getNormal() == value;
			Runnable pick = () -> setting.set(value);
			list.add(value.name().equals("NONE") ? PickTile.icon(value.label(), Icon.CLOSE, 0xFFE6EEF6, picked::getAsBoolean, pick)
				: PickTile.picture(value.label(), dev.mordo.kairo.gui.pictures.Pictures.key(kind, value), picked::getAsBoolean, pick));
		}
		return list;
	}

	/** One wide picture above a part's options. */
	private static SettingsList.Section shot(String key) {
		return (g, x, y, w, mx, my, fade, put) -> {
			float h = Math.round(Math.min(w, 420) * 0.5f);
			dev.mordo.kairo.gui.pictures.Pictures.draw(g, key, x, y + 2, Math.min(w, 420), h, VisualCard.ART_RADIUS, fade);
			return h + 12;
		};
	}

	/** A titled grid of pictures, three to a row. */
	private static SettingsList.Section pictures(String title, List<PictureTile> tiles) {
		return (g, x, y, w, mx, my, fade, put) -> {
			Fonts.draw(g, Typeface.MONO_BOLD, title, x + 2, y + 8, 8.5f, Theme.text(0.45f, fade), Fonts.Align.LEFT, 2f, false);
			float top = y + 22;
			float gap = 10;
			int cols = w > 560 ? 4 : 3;
			float tw = (w - gap * (cols - 1)) / cols;
			float th = Math.round(tw * 0.56f) + 30;
			for (int i = 0; i < tiles.size(); i++) {
				tiles.get(i).bounds(x + (i % cols) * (tw + gap), top + (i / cols) * (th + gap), tw, th);
				put.accept(tiles.get(i));
			}
			int rows = (tiles.size() + cols - 1) / cols;
			return 22 + rows * (th + gap) + 6;
		};
	}

	/** A tile for every choice of a setting, its "off" ({@code off}: None or Vanilla) first; click one to pick it. */
	private static <E extends Enum<E> & EnumSetting.Labeled> List<PickTile> tiles(EnumSetting<E> setting, @Nullable E off, Icon icon) {
		List<PickTile> list = new ArrayList<>();
		for (E value : setting.values()) {
			list.add(PickTile.icon(value.label(), value == off ? Icon.CLOSE : icon, 0xFFE6EEF6, () -> setting.getNormal() == value,
				() -> setting.set(value)));
		}
		return list;
	}

	/** Custom sky: your pictures (click one to use it) and a tile to add another. */
	private static SettingsList.Section skyPictures() {
		VoidSettings vs = VoidSettings.INSTANCE;
		return (g, x, y, w, mx, my, fade, put) -> {
			List<PickTile> tiles = new ArrayList<>();
			for (java.nio.file.Path file : dev.mordo.kairo.render.SkyImage.list()) {
				String name = file.getFileName().toString();
				String id = "image:" + name;
				var entry = new dev.mordo.kairo.render.background.Backgrounds.Entry("sky:" + name, name,
					dev.mordo.kairo.render.background.Backgrounds.Kind.IMAGE, file);
				tiles.add(new PickTile(name.replaceFirst("\\.[^.]+$", ""), (gg, tx, ty, size, t, a, on) -> {
					var thumb = dev.mordo.kairo.render.background.Backgrounds.thumbnail(entry);
					if (thumb != null && a > 0.5f) {
						// The middle square of the 16:9 thumbnail.
						gg.blit(thumb, Math.round(tx), Math.round(ty), Math.round(tx + size), Math.round(ty + size), 0.21875f, 0.78125f, 0, 1);
					} else {
						Shapes.rect(gg, tx, ty, size, size, 8, Colors.argb(0.06f * a, 0xFFFFFF));
					}
				}, () -> vs.skyImage.getNormal().equals(id), () -> {
					vs.skyImage.set(id);
					vs.customSky.set(true);
				}));
			}
			tiles.add(PickTile.icon("Add picture…", Icon.PLUS, 0xFFE6EEF6, () -> false, dev.mordo.kairo.render.SkyImage::importImage));
			return PickTile.grid(g, "YOUR PICTURES (A WIDE 2:1 PANORAMA WRAPS ALL THE WAY ROUND)", tiles, x, y, w, fade, put);
		};
	}

	/** A preview of the item in your hand (a pickaxe for mining, an enchanted sword otherwise), with this row's effects. */
	private static HandScene hand(HandPreview.Mode mode, PreviewShow show) {
		return new HandScene(() -> previewItem(mode), mode, new VoidHandPreview(show));
	}

	private static final net.minecraft.world.item.ItemStack SWORD = enchanted(net.minecraft.world.item.Items.DIAMOND_SWORD);
	private static final net.minecraft.world.item.ItemStack PICKAXE = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE);

	private static net.minecraft.world.item.ItemStack enchanted(net.minecraft.world.item.Item item) {
		net.minecraft.world.item.ItemStack stack = new net.minecraft.world.item.ItemStack(item);
		stack.set(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		return stack;
	}

	private static net.minecraft.world.item.ItemStack previewItem(HandPreview.Mode mode) {
		return mode == HandPreview.Mode.MINING ? PICKAXE : SWORD;
	}

	/** A preview of a zombie taking your hits, with this row's effects. */
	private static DummyScene dummy(PreviewShow show) {
		return new DummyScene(new VoidDummyPreview(show));
	}

	/** A preview of your player running, with this row's effects. */
	private static PlayerScene player(PreviewShow show) {
		return new PlayerScene(new VoidPlayerPreview(show));
	}

	private static Binding<Boolean> bool(BooleanSetting setting) {
		return Binding.normal(setting);
	}

	/** The setting behind each "pick a style" switch, for {@link #describeAll}. */
	private static final Map<Binding<Boolean>, EnumSetting<?>> CHOICES = new java.util.IdentityHashMap<>();

	/** On = any choice but {@code off}; switching on brings back the last choice (or {@code first}). */
	private static <E extends Enum<E>> Binding<Boolean> choice(EnumSetting<E> setting, E off, E first) {
		Object[] last = {null};
		Binding<Boolean> binding = new Binding<>() {
			@Override
			public Boolean get() {
				return setting.getNormal() != off;
			}

			@Override
			@SuppressWarnings("unchecked")
			public void set(Boolean value) {
				if (value) {
					setting.set(last[0] != null ? (E) last[0] : first);
				} else {
					last[0] = setting.getNormal();
					setting.set(off);
				}
			}
		};
		CHOICES.put(binding, setting);
		return binding;
	}

	/** On = above {@code off}; switching on brings back the last strength (or {@code first}). */
	private static Binding<Boolean> slider(SliderSetting setting, double off, double first) {
		double[] last = {first};
		return new Binding<>() {
			@Override
			public Boolean get() {
				return setting.getNormal() > off + 0.001;
			}

			@Override
			public void set(Boolean value) {
				if (value) {
					setting.set(last[0]);
				} else {
					last[0] = setting.getNormal();
					setting.set(off);
				}
			}
		};
	}

	private static Binding<Boolean> inspectBinding(GameVisuals v) {
		return new Binding<>() {
			@Override
			public Boolean get() {
				return !v.inspectKey.getNormal().isNone();
			}

			@Override
			public void set(Boolean value) {
				if (value) {
					v.inspectKey.reset();
				} else {
					v.inspectKey.set(Keybind.NONE);
				}
			}
		};
	}

	// ---- navigation ----

	@Override
	protected String navLabel() {
		return "VISUALS";
	}

	@Override
	protected List<NavItem> navItems() {
		return nav;
	}

	@Override
	public void show() {
		super.show();
		refresh();
	}

	private boolean searching() {
		return !search.text().isBlank();
	}

	private long count(Group g) {
		if (g == Group.FAVOURITES) {
			return visuals.stream().filter(v -> isFavourite(v.name())).count() + presetCards.stream().filter(v -> isFavourite(v.name())).count();
		}
		if (g == Group.PRESETS) {
			return presetCards.size();
		}
		return visuals.stream().filter(v -> v.group() == g).count();
	}

	private void selectGroup(Group g) {
		group = g;
		onlyOn = false;
		search.setText("");
		refresh();
	}

	/** Shows a group by index, in the order of {@link Group} (used by the visual tours). */
	public void select(int index) {
		Group[] all = Group.values();
		selectGroup(all[Math.clamp(index, 0, all.length - 1)]);
	}

	public void select(Group g) {
		selectGroup(g);
	}

	/** Shows a visual (its group and its detail) by name; used by the visual tours. */
	public void openVisual(String name) {
		for (Visual v : visuals) {
			if (v.name().equals(name)) {
				selectGroup(v.group());
				select(v);
				return;
			}
		}
		for (Visual v : visuals) {
			for (Part part : v.parts()) {
				if (part.name().equals(name)) {
					selectGroup(v.group());
					open = null;
					searchFocus.put(v, name);
					select(v);
					return;
				}
			}
		}
		for (Section s : sections) {
			if (s.title().equals(name)) {
				selectGroup(Group.INTERFACE);
				interfaceList().focus(name);
				return;
			}
		}
	}

	/** Every visual, its group, what it does, its styles and its options, as Markdown (for the docs). */
	public String describeAll() {
		StringBuilder out = new StringBuilder();
		for (Group g : Group.values()) {
			if (g == Group.FAVOURITES) {
				continue;
			}
			out.append("\n## ").append(g.label).append("\n\n");
			if (g == Group.PRESETS) {
				for (Visual v : presetCards) {
					out.append("- **").append(v.name()).append("**: ").append(v.description()).append('\n');
				}
				out.append("- Buttons: **Copy my look**, **Paste a look**\n");
				continue;
			}
			if (g == Group.INTERFACE) {
				for (Section sec : sections) {
					out.append("### ").append(sec.title()).append("\n\n");
					for (Setting<?> st : sec.settings()) {
						out.append("- ").append(describe(SettingsList.Entry.of(st))).append('\n');
					}
					out.append('\n');
				}
				continue;
			}
			for (Visual v : visuals) {
				if (v.group() != g) {
					continue;
				}
				out.append("### ").append(v.name()).append("\n\n").append(v.description()).append(".\n\n");
				EnumSetting<?> choice = v.on() == null ? null : CHOICES.get(v.on());
				if (choice != null) {
					out.append("- Styles: ").append(labels(choice)).append('\n');
				}
				for (SettingsList.Entry e : v.options()) {
					out.append("- ").append(describe(e)).append('\n');
				}
				for (Part part : v.parts()) {
					if (!part.hasSwitch() && part.description() == null && part.options().isEmpty()) {
						continue;
					}
					out.append("- **").append(part.name()).append("**").append(part.hasSwitch() ? " (own switch)" : "")
						.append(part.description() == null || part.description().isEmpty() ? "" : ": " + part.description()).append('\n');
					EnumSetting<?> partChoice = part.on() == null ? null : CHOICES.get(part.on());
					if (partChoice != null) {
						out.append("  - Styles: ").append(labels(partChoice)).append('\n');
					}
					for (SettingsList.Entry e : part.options()) {
						out.append("  - ").append(describe(e)).append('\n');
					}
				}
				if (v.options().isEmpty() && v.parts().isEmpty() && choice == null) {
					out.append("- No options: just on or off\n");
				}
				out.append('\n');
			}
		}
		return out.toString();
	}

	private static String labels(EnumSetting<?> setting) {
		List<String> names = new ArrayList<>();
		for (Enum<?> value : setting.values()) {
			names.add(EnumSetting.label(value));
		}
		return String.join(", ", names);
	}

	private static String describe(SettingsList.Entry e) {
		Setting<?> st = e.setting();
		String what;
		if (st instanceof SliderSetting sl) {
			what = sl.format(sl.min()) + " to " + sl.format(sl.max()) + " (default " + sl.format(sl.getDefault()) + ")";
		} else if (st instanceof EnumSetting<?> en) {
			what = labels(en) + " (default " + EnumSetting.label((Enum<?>) en.getDefault()) + ")";
		} else if (st instanceof BooleanSetting b) {
			what = "on / off (default " + (b.getDefault() ? "on" : "off") + ")";
		} else {
			what = st.getClass().getSimpleName().replace("Setting", "").toLowerCase(Locale.ROOT);
		}
		String desc = e.description();
		return "**" + e.label() + "**: " + what + (desc == null || desc.isEmpty() ? "" : ". " + desc);
	}

	/** Every row and every part of a merged row, for a home menu's search (the Command Bar addon). */
	public List<dev.mordo.kairo.api.HomeMenu.Item> searchItems() {
		List<dev.mordo.kairo.api.HomeMenu.Item> items = new ArrayList<>();
		for (Visual v : visuals) {
			items.add(item(v.name(), v.description(), v.icon(), v.on(), v.name()));
			for (Part part : v.parts()) {
				if (!part.name().isEmpty() && !part.name().equals(v.name()) && part.visible().getAsBoolean() | part.on() != null) {
					items.add(item(part.name(), v.name() + (part.description() == null ? "" : ": " + part.description()), v.icon(), part.on(), part.name()));
				}
			}
		}
		return items;
	}

	private dev.mordo.kairo.api.HomeMenu.Item item(String title, String detail, Icon icon, @Nullable Binding<Boolean> on, String open) {
		return new dev.mordo.kairo.api.HomeMenu.Item(title, detail, icon, "Visual", on == null ? null : on::get, () -> {
			dev.mordo.kairo.sound.UiSounds.click();
			menu.navigate(this);
			openVisual(open);
		}, on == null ? null : () -> on.set(!on.get()));
	}

	/** Types into the search (used by the visual tours). */
	public void searchFor(String text) {
		search.setText(text);
		refresh();
	}

	/** Shows only what's on, as the "N on" pill does (used by the visual tours). */
	public void showOnlyOn() {
		onlyOn = true;
		search.setText("");
		refresh();
	}

	private void select(Visual v) {
		if (open == v) {
			return;
		}
		open = v;
		list(v).resetScroll();
		list(v).focus(searchFocus.get(v));
		host.reset();
		swap.set(0).animateTo(1, 220, Easing.UI);
	}

	// ---- favourites ----

	private static String favouritesText = null;
	private static Set<String> favouriteNames = Set.of();
	/** Rows that were several cards before 0.5.0: a starred old card stars the new row. */
	private static final Map<String, List<String>> FORMERLY = new HashMap<>(Map.of(
		"Atmosphere", new ArrayList<>(List.of("Blizzard", "Galaxy", "Blood moon", "Inferno", "Sakura dream", "Toxic", "Abyss", "Synthwave", "Storm"))));

	private static Set<String> favourites() {
		String text = VoidSettings.INSTANCE.favourites.get();
		if (!text.equals(favouritesText)) {
			favouritesText = text;
			Set<String> names = new LinkedHashSet<>(Arrays.asList(text.split("\\|")));
			names.remove("");
			favouriteNames = names;
		}
		return favouriteNames;
	}

	private static boolean isFavourite(String name) {
		Set<String> names = favourites();
		if (names.contains(name)) {
			return true;
		}
		for (String old : FORMERLY.getOrDefault(name, List.of())) {
			if (names.contains(old)) {
				return true;
			}
		}
		return false;
	}

	private void toggleFavourite(String name) {
		Set<String> names = new LinkedHashSet<>(favourites());
		boolean added = !isFavourite(name);
		if (added) {
			names.add(name);
		} else {
			names.remove(name);
			names.removeAll(FORMERLY.getOrDefault(name, List.of()));
		}
		VoidSettings.INSTANCE.favourites.set(String.join("|", names));
		dev.mordo.kairo.gui.Toasts.show(added ? name + " added to Favourites" : name + " removed from Favourites", Theme.accent());
		dev.mordo.kairo.sound.UiSounds.click();
		if (group == Group.FAVOURITES) {
			refresh();
		}
	}

	// ---- what the list shows ----

	/** A name containing the query, or any word of the name or description starting with it ("rift" finds Rift, not "drifting"). */
	private static boolean matches(String query, String name, String description) {
		if (name.toLowerCase(Locale.ROOT).contains(query)) {
			return true;
		}
		for (String word : (name + " " + description).toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")) {
			if (word.startsWith(query)) {
				return true;
			}
		}
		return false;
	}


	/** The part of a merged row the search found (its name, what it does or one of its options), or null. */
	private static @Nullable String matchingPart(Visual v, String query) {
		for (Part part : v.parts()) {
			if (!part.visible().getAsBoolean() && part.description() == null && part.header() == null && part.options().isEmpty()) {
				// A hidden part (Lens): its slider is a row of the visual itself.
				continue;
			}
			if (matches(query, part.name(), part.description() == null ? "" : part.description())
				|| part.options().stream().anyMatch(e -> matches(query, e.label(), ""))) {
				return part.name();
			}
		}
		return null;
	}

	private final Map<Visual, String> searchFocus = new HashMap<>();

	private void refresh() {
		shown.clear();
		searchFocus.clear();
		String query = search.text().trim().toLowerCase(Locale.ROOT);
		boolean across = !query.isEmpty() || onlyOn;
		Group heading = null;
		if (across) {
			// Search and "N on" look through every group, each under its own heading.
			for (Group g : Group.values()) {
				if (g == Group.FAVOURITES || g == Group.INTERFACE) {
					continue;
				}
				List<Visual> in = g == Group.PRESETS ? presetCards : visuals.stream().filter(v -> v.group() == g).toList();
				for (Visual v : in) {
					if (onlyOn && (g == Group.PRESETS || v.on() == null || !v.on().get())) {
						continue;
					}
					if (!query.isEmpty()) {
						String part = matchingPart(v, query);
						if (part == null && !matches(query, v.name(), v.description()) && v.options().stream().noneMatch(e -> matches(query, e.label(), ""))) {
							continue;
						}
						searchFocus.put(v, part);
					}
					if (heading != g) {
						shown.add(g);
						heading = g;
					}
					shown.add(v);
				}
			}
			if (!query.isEmpty()) {
				for (Section s : sections) {
					if (matches(query, s.title(), "") || s.settings().stream().anyMatch(st -> matches(query, st.name(), st.descriptionText()))) {
						if (heading != Group.INTERFACE) {
							shown.add(Group.INTERFACE);
							heading = Group.INTERFACE;
						}
						shown.add(s);
					}
				}
			}
		} else if (group == Group.FAVOURITES) {
			for (Visual v : presetCards) {
				if (isFavourite(v.name())) {
					shown.add(v);
				}
			}
			for (Visual v : visuals) {
				if (isFavourite(v.name())) {
					shown.add(v);
				}
			}
		} else if (group.inGame()) {
			for (Visual v : visuals) {
				if (v.group() == group) {
					shown.add(v);
				}
			}
		}
		// Keep the open visual if it's still listed, else show the first.
		if (open == null || !shown.contains(open)) {
			open = null;
			for (Object o : shown) {
				if (o instanceof Visual v) {
					select(v);
					break;
				}
			}
		}
		for (int i = 0; i < shown.size(); i++) {
			if (shown.get(i) instanceof Visual v) {
				v.row().appear.set(0).animateTo(1, 280, Easing.UI, Math.min(i, 14) * 16);
			}
		}
		listScroll.reset();
		galleryScroll.reset();
	}

	private SettingsList list(Visual v) {
		return lists.computeIfAbsent(v, k -> {
			SettingsList list = new SettingsList(host, k.options().isEmpty() || !k.parts().isEmpty() ? null : "OPTIONS", k.options(), List.of())
				.header(k.header());
			for (Part part : k.parts()) {
				list.part(part.name(), part.description(), part.hasSwitch() ? part.on() : null, part.header(), part.options(), part.visible());
			}
			return list;
		});
	}

	private SettingsList interfaceList() {
		if (interfaceList == null) {
			SettingsList list = SettingsList.forSettings(host, null, List.of(), false);
			for (Section s : sections) {
				list.then(s.title().toUpperCase(Locale.ROOT), s.header(), s.settings());
			}
			interfaceList = list;
		}
		return interfaceList;
	}

	// ---- drawing ----

	@Override
	protected void renderContent(GuiGraphicsExtractor g, float mx, float my, float fade, boolean live) {
		renderHeader(g, mx, my, fade, live);
		float top = py + 92;
		float bottom = py + ph - 20;
		boolean across = searching() || onlyOn;
		if (!across && group == Group.PRESETS) {
			renderGallery(g, top, bottom, mx, my, fade, live);
		} else if (!across && group == Group.INTERFACE) {
			interfaceList().render(g, contentX, top, contentW + 14, bottom - top, mx, my, fade, live);
		} else {
			listX = contentX;
			listW = Math.round(contentW * 0.42f);
			renderList(g, top, bottom, mx, my, fade, live);
			float dx = listX + listW + 26;
			Shapes.rect(g, dx - 13, top, 1, bottom - top, 0, Colors.argb(0.07f * fade, 0xFFFFFF));
			if (open != null) {
				float s = swap.value();
				g.pose().pushMatrix();
				g.pose().translate(Animation.motion(14 * (1 - s), 0), 0);
				renderDetail(g, open, dx, top, contentX + contentW - dx, bottom - top, mx, my, fade * (0.35f + 0.65f * s), live);
				g.pose().popMatrix();
			}
		}
	}

	private void renderHeader(GuiGraphicsExtractor g, float mx, float my, float fade, boolean live) {
		long on = visuals.stream().filter(v -> v.on() != null && v.on().get()).count();
		boolean masterOn = VoidSettings.INSTANCE.master.isOn();
		drawTitle(g, "Visuals", "", contentX, fade);
		search.bounds(contentX + contentW - 220, py + 26, 220, 36);
		put(search, g, mx, my, fade, live);

		// Quality presets: Low · Medium · High · Insane (the current one lit).
		VoidSettings.Quality current = VoidSettings.INSTANCE.quality.get();
		float bw = 64;
		float bx = search.x - 16 - bw * presets.length - 6;
		Shapes.rect(g, bx - 3, py + 26, bw * presets.length + 6, 36, 12, Colors.argb(0.05f * fade, 0xFFFFFF), Colors.argb(0.08f * fade, 0xFFFFFF), 1);
		for (int i = 0; i < presets.length; i++) {
			if (current.ordinal() == i) {
				Shapes.shadow(g, bx + i * bw + 1, py + 29, bw - 2, 30, 9, 8, Colors.multiplyAlpha(Colors.withAlpha(Theme.accent(), 0.35f), fade));
				Shapes.rect(g, bx + i * bw + 1, py + 29, bw - 2, 30, 9, Colors.multiplyAlpha(Colors.withAlpha(Theme.accent(), 0.25f), fade),
					Colors.multiplyAlpha(Colors.withAlpha(Theme.accent(), 0.7f), fade), 1);
			}
			presets[i].bounds(bx + i * bw, py + 27, bw, 34);
			put(presets[i], g, mx, my, fade, live);
		}
		Fonts.draw(g, Typeface.MONO_BOLD, current == VoidSettings.Quality.CUSTOM ? "QUALITY · CUSTOM" : "QUALITY", bx, py + 72, 7.5f,
			Theme.text(0.4f, fade), Fonts.Align.LEFT, 1.6f, false);

		// The master switch, and the "N on" pill: click it to see only what's on.
		float pillX = contentX + 118;
		int accent = Theme.accent();
		boolean overPill = live && mx >= pillX && mx <= pillX + PILL_W - 60 && my >= py + 26 && my <= py + 62;
		if (masterOn || onlyOn) {
			Shapes.shadow(g, pillX, py + 26, PILL_W, 36, 12, 10, Colors.multiplyAlpha(Colors.withAlpha(accent, onlyOn ? 0.45f : 0.3f), fade));
		}
		int fill = onlyOn ? Colors.withAlpha(accent, 0.3f) : masterOn ? Colors.withAlpha(accent, overPill ? 0.24f : 0.18f) : overPill ? 0x16FFFFFF : 0x0DFFFFFF;
		Shapes.surface(g, pillX, py + 26, PILL_W, 36, 12, fill, masterOn ? Colors.withAlpha(accent, 0.7f) : 0x20FFFFFF, 1, fade);
		Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, masterOn ? on + " on" : "All off", pillX + 14, py + 44, 12, Theme.text(masterOn ? 1 : 0.6f, fade));
		if (onlyOn) {
			IconRenderer.draw(g, Icon.CLOSE, pillX + 22 + Fonts.width(Typeface.OUTFIT_SEMIBOLD, on + " on", 12), py + 44.5f, 9, Theme.text(0.7f, fade), 2f);
		}
		master.bounds(pillX + PILL_W - 12 - ToggleSwitch.WIDTH, py + 34, ToggleSwitch.WIDTH, ToggleSwitch.HEIGHT);
		put(master, g, mx, my, fade, live);
		Fonts.draw(g, Typeface.MONO_BOLD, onlyOn ? "SHOWING WHAT'S ON" : "ALL VISUALS · J", pillX, py + 72, 7.5f, Theme.text(onlyOn ? 0.7f : 0.4f, fade),
			Fonts.Align.LEFT, 1.6f, false);
	}

	private void renderList(GuiGraphicsExtractor g, float top, float bottom, float mx, float my, float fade, boolean live) {
		listTop = top;
		listBottom = bottom;
		if (shown.isEmpty()) {
			listScroll.setSizes(0, bottom - top);
			String text = searching() ? "No visuals match \"" + search.text() + "\""
				: onlyOn ? "Nothing is on" : group == Group.FAVOURITES ? "Click the heart on a visual to keep it here" : "Nothing here";
			float y = top + 40;
			for (String line : Fonts.wrap(Typeface.OUTFIT_MEDIUM, text, 12.5f, listW - 20)) {
				Fonts.drawCentered(g, Typeface.OUTFIT_MEDIUM, line, listX + listW / 2, y, 12.5f, Theme.text(0.5f, fade));
				y += 18;
			}
			return;
		}
		float total = 0;
		for (Object o : shown) {
			total += o instanceof Group ? 30 : VisualRow.HEIGHT + 4;
		}
		listScroll.setSizes(total + 4, bottom - top);
		g.enableScissor((int) Math.floor(listX - 8), (int) Math.floor(top - 2), (int) Math.ceil(listX + listW + 8), (int) Math.ceil(bottom));
		try {
			float y = top - listScroll.value();
			for (Object o : shown) {
				if (o instanceof Group gr) {
					if (y + 30 > top && y < bottom) {
						IconRenderer.draw(g, gr.icon, listX + 8, y + 16, 11, Colors.multiplyAlpha(Theme.accent(), fade), 1.9f);
						Fonts.draw(g, Typeface.MONO_BOLD, gr.label.toUpperCase(Locale.ROOT), listX + 20, y + 16, 8, Theme.text(0.55f, fade),
							Fonts.Align.LEFT, 2f, false);
					}
					y += 30;
					continue;
				}
				VisualRow row = o instanceof Visual v ? v.row() : sectionRow((Section) o);
				row.bounds(listX, y, listW, VisualRow.HEIGHT);
				if (y + VisualRow.HEIGHT > top && y < bottom) {
					put(row, g, mx, my, fade, live && my >= top && my <= bottom);
				}
				y += VisualRow.HEIGHT + 4;
			}
		} finally {
			g.disableScissor();
		}
		listScroll.drawBar(g, listX + listW + 6, top, fade);
	}

	private final Map<Section, VisualRow> sectionRows = new HashMap<>();

	/** A search result for a part of Interface: opens the Interface page. */
	private VisualRow sectionRow(Section s) {
		return sectionRows.computeIfAbsent(s, k -> new VisualRow(k.title(), k.icon(), null, () -> false, () -> selectGroup(Group.INTERFACE),
			() -> false, () -> {
		}));
	}

	private void renderGallery(GuiGraphicsExtractor g, float top, float bottom, float mx, float my, float fade, boolean live) {
		float cw = copyLook.preferredWidth();
		float pw2 = pasteLook.preferredWidth();
		copyLook.bounds(contentX, top, cw, 32);
		pasteLook.bounds(contentX + cw + 8, top, pw2, 32);
		put(copyLook, g, mx, my, fade, live);
		put(pasteLook, g, mx, my, fade, live);
		Fonts.draw(g, Typeface.OUTFIT_REGULAR, "Your colours and every visual as one code to share, or wear a friend's", contentX + cw + pw2 + 24,
			top + 16, 11, Theme.text(0.5f, fade));
		float gridTop = top + 46;
		int columns = 4;
		float cardW = (contentW - GAP * (columns - 1)) / columns;
		float cardH = Math.round(cardW * 0.62f) + 62;
		int rows = (presetCards.size() + columns - 1) / columns;
		galleryScroll.setSizes(rows * (cardH + GAP), bottom - gridTop);
		listTop = gridTop;
		listBottom = bottom;
		g.enableScissor((int) Math.floor(contentX - 12), (int) Math.floor(gridTop - 8), (int) Math.ceil(contentX + contentW + 12), (int) Math.ceil(bottom));
		try {
			for (int i = 0; i < presetCards.size(); i++) {
				VisualCard card = cards.get(presetCards.get(i));
				float cx = contentX + (i % columns) * (cardW + GAP);
				float cy = gridTop + 4 + (i / columns) * (cardH + GAP) - galleryScroll.value();
				card.bounds(cx, cy, cardW, cardH);
				if (card.appear.target() < 1) {
					card.appear.animateTo(1, 340, Easing.UI, i * 30);
				}
				if (cy + cardH > gridTop && cy < bottom) {
					put(card, g, mx, my, fade, live && my >= gridTop && my <= bottom);
				}
			}
		} finally {
			g.disableScissor();
		}
		galleryScroll.drawBar(g, contentX + contentW + 14, gridTop, fade);
	}

	private void renderDetail(GuiGraphicsExtractor g, Visual v, float x, float top, float w, float h, float mx, float my, float fade, boolean live) {
		// The preview: about 16:9, but never more than a third of the page.
		// 16:9, the same frame as every other preview (but never more than a third of the page).
		float ph2 = Math.min(Math.round(w * 9 / 16f), Math.round(h * 0.34f));
		float pw2 = Math.min(w, Math.round(ph2 * 16 / 9f));
		float px2 = x + (w - pw2) / 2;
		dev.mordo.kairo.gui.preview.PreviewBox.frame(g, px2, top, pw2, ph2, fade);
		float in = dev.mordo.kairo.gui.preview.PreviewBox.INSET;
		if (v.scene != null) {
			stage.render(g, v.scene, px2 + in, top + in, pw2 - in * 2, ph2 - in * 2, menu.unit(), fade);
		} else {
			drawPreview(g, v, px2 + in, top + in, pw2 - in * 2, ph2 - in * 2, fade);
		}

		if (v.tools != null) {
			// Over the bottom-left of the preview.
			v.tools.render(g, px2 + 14, top + ph2 - 14 - dev.mordo.kairo.gui.preview.PreviewTools.HEIGHT, pw2 - 28,
				wd -> put(wd, g, mx, my, fade, live));
		}
		float y = top + ph2 + 16;
		ToggleSwitch toggle = v.on() == null ? null : toggles.computeIfAbsent(v, k -> new ToggleSwitch(k.on()));
		float nameRight = x + w;
		if (toggle != null) {
			toggle.bounds(x + w - ToggleSwitch.WIDTH, y + 1, ToggleSwitch.WIDTH, ToggleSwitch.HEIGHT);
			put(toggle, g, mx, my, fade, live);
			Fonts.draw(g, Typeface.OUTFIT_MEDIUM, v.on().get() ? "On" : "Off", toggle.x - 10, y + 11, 11.5f, Theme.text(0.6f, fade),
				Fonts.Align.RIGHT, 0, false);
			nameRight = toggle.x - 40;
		}
		if (!v.settings().isEmpty()) {
			float resetW = reset.preferredWidth();
			reset.bounds(nameRight - resetW, y - 3, resetW, 28);
			put(reset, g, mx, my, fade, live);
			nameRight = reset.x - 10;
		}
		Fonts.draw(g, Typeface.OUTFIT_BOLD, Fonts.ellipsize(Typeface.OUTFIT_BOLD, v.name(), 20, nameRight - x), x, y + 11, 20, Theme.text(1, fade));
		y += 30;
		for (String line : Fonts.wrap(Typeface.OUTFIT_REGULAR, v.description(), 11.5f, w)) {
			Fonts.draw(g, Typeface.OUTFIT_REGULAR, line, x, y + 7, 11.5f, Theme.text(0.6f, fade));
			y += 16;
		}
		y += 10;
		Button wearIt = wear.get(v);
		if (wearIt != null) {
			wearIt.bounds(x, y, wearIt.preferredWidth() + 8, 34);
			put(wearIt, g, mx, my, fade, live);
			return;
		}
		if (v.settings().isEmpty() && v.header() == null && v.parts().isEmpty()) {
			Fonts.draw(g, Typeface.OUTFIT_REGULAR, "No options: just switch it on or off.", x, y + 8, 11, Theme.text(0.38f, fade));
			return;
		}
		Shapes.rect(g, x, y - 4, w, 1, 0, Colors.argb(0.07f * fade, 0xFFFFFF));
		list(v).render(g, x, y + 4, w + 14, top + h - y - 4, mx, my, fade, live);
	}

	/** The visual's picture: its own scene, or its icon on a soft glow. (Part 3 puts the live preview here.) */
	private static void drawPreview(GuiGraphicsExtractor g, Visual v, float x, float y, float w, float h, float a) {
		if (v.art() != null) {
			v.art().draw(g, x, y, w, h, a);
			return;
		}
		boolean on = v.on() != null && v.on().get();
		float t = on ? 1 : 0;
		int accent = Theme.accent() | 0xFF000000;
		int top = Colors.lerp(0xFF16161D, Colors.lerp(accent, 0xFF0E0E14, 0.72f), t);
		int bottom = Colors.lerp(0xFF0F0F14, Colors.lerp(accent, 0xFF08080C, 0.86f), t);
		Shapes.gradientRect(g, x, y, w, h, VisualCard.ART_RADIUS, Colors.multiplyAlpha(top, a), Colors.multiplyAlpha(bottom, a));
		float cx = x + w / 2;
		float cy = y + h / 2;
		float r = Math.min(w, h) * 0.22f;
		Shapes.shadow(g, cx - r, cy - r, r * 2, r * 2, r, r * 0.9f, Colors.multiplyAlpha(Colors.withAlpha(accent, 0.12f + 0.38f * t), a));
		IconRenderer.draw(g, v.icon(), cx, cy, r * 1.15f, Colors.multiplyAlpha(Colors.lerp(Theme.text(0.6f), 0xFFFFFFFF, t), a), 1.9f);
	}

	// ---- input ----

	private boolean overPill(float mx, float my) {
		float pillX = contentX + 118;
		return mx >= pillX && mx <= pillX + PILL_W - ToggleSwitch.WIDTH - 18 && my >= py + 26 && my <= py + 62;
	}

	@Override
	public boolean onScroll(float mx, float my, float amount) {
		boolean across = searching() || onlyOn;
		if (!across && group == Group.INTERFACE) {
			return interfaceList().mouseScrolled(mx, my, amount);
		}
		if (my < listTop || my > listBottom) {
			return false;
		}
		if (!across && group == Group.PRESETS) {
			galleryScroll.scroll(amount);
			return true;
		}
		if (mx >= listX - 8 && mx <= listX + listW + 10) {
			listScroll.scroll(amount);
			return true;
		}
		return open != null && list(open).mouseScrolled(mx, my, amount);
	}

	private final dev.mordo.kairo.gui.preview.PreviewStage stage = new dev.mordo.kairo.gui.preview.PreviewStage();

	@Override
	public boolean onDrag(float mx, float my, int button) {
		stage.mouseDragged(mx, my);
		return false;
	}

	@Override
	public boolean onRelease(float mx, float my, int button) {
		stage.mouseReleased();
		return false;
	}

	@Override
	public boolean onClick(float mx, float my, int button) {
		if (button == InputConstants.MOUSE_BUTTON_LEFT && open != null && open.scene != null && stage.mouseClicked(mx, my)) {
			return true;
		}
		if (button == InputConstants.MOUSE_BUTTON_LEFT && overPill(mx, my) && VoidSettings.INSTANCE.master.isOn()) {
			onlyOn = !onlyOn;
			if (onlyOn) {
				search.setText("");
			}
			dev.mordo.kairo.sound.UiSounds.click();
			refresh();
			return true;
		}
		return false;
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (host.focused() != null || !Character.isLetterOrDigit(event.codepoint())) {
			return false;
		}
		host.focus(search);
		return search.charTyped(event);
	}

	@Override
	public boolean onEscape() {
		if (searching() || onlyOn) {
			onlyOn = false;
			search.setText("");
			refresh();
			return true;
		}
		return false;
	}

	/** A big picture to pick, with its name under it (atmospheres, crystal looks). */
	private static final class PictureTile extends Widget {
		private final String label;
		private final VisualCard.@Nullable Art art;
		private final java.util.function.BooleanSupplier selected;
		private final Runnable action;
		private final Animation pick = new Animation(0);

		PictureTile(String label, VisualCard.@Nullable Art art, java.util.function.BooleanSupplier selected, Runnable action) {
			this.label = label;
			this.art = art;
			this.selected = selected;
			this.action = action;
		}

		@Override
		protected void draw(GuiGraphicsExtractor g, float mx, float my, float fade) {
			pick.animateTo(selected.getAsBoolean() ? 1 : 0, 200);
			float p = pick.value();
			float hv = hover.value();
			int accent = Theme.accent() | 0xFF000000;
			int fill = Colors.lerp(Colors.lerp(Theme.SURFACE, Theme.SURFACE_HOVER, hv), Colors.withAlpha(accent, 0.14f), p);
			int stroke = Colors.lerp(Colors.lerp(Theme.BORDER, Theme.BORDER_HOVER, hv), Colors.withAlpha(accent, 0.85f), p);
			Shapes.surface(g, x, y, w, h, 12, fill, stroke, 1 + 0.75f * p, fade);
			float ah = h - 30;
			if (art != null) {
				art.draw(g, x + 5, y + 5, w - 10, ah - 5, fade);
			} else {
				Shapes.rect(g, x + 5, y + 5, w - 10, ah - 5, VisualCard.ART_RADIUS, Colors.argb(0.05f * fade, 0xFFFFFF));
				IconRenderer.draw(g, Icon.CLOSE, x + w / 2, y + ah / 2 + 2, 18, Theme.text(0.35f, fade), 2f);
			}
			Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, Fonts.ellipsize(Typeface.OUTFIT_SEMIBOLD, label, 12, w - 34), x + 10, y + h - 14, 12, Theme.text(1, fade));
			if (p > 0.01f) {
				Shapes.circle(g, x + w - 16, y + h - 14, 7 * p, Colors.multiplyAlpha(accent, fade));
				IconRenderer.draw(g, Icon.CHECK, x + w - 16, y + h - 14, 9 * p, Colors.multiplyAlpha(Theme.DARK_TEXT, fade), 3f);
			}
		}

		@Override
		public boolean mouseClicked(float mx, float my, int button) {
			if (button != InputConstants.MOUSE_BUTTON_LEFT || !contains(mx, my)) {
				return false;
			}
			dev.mordo.kairo.sound.UiSounds.click();
			action.run();
			return true;
		}
	}

	@Override
	protected boolean showsModeCard() {
		return false;
	}
}
