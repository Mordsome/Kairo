package dev.mordo.kairo.cosmetics;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mordo.kairo.core.Category;
import dev.mordo.kairo.core.ClientInfo;
import dev.mordo.kairo.core.Module;
import dev.mordo.kairo.core.keybinds.Keybind;
import dev.mordo.kairo.core.settings.BooleanSetting;
import dev.mordo.kairo.core.settings.Choice;
import dev.mordo.kairo.core.settings.ChoiceSetting;
import dev.mordo.kairo.core.settings.ColorSetting;
import dev.mordo.kairo.core.settings.EnumSetting;
import dev.mordo.kairo.core.settings.KeybindSetting;
import dev.mordo.kairo.core.settings.SliderSetting;
import dev.mordo.kairo.gui.FilePicker;
import dev.mordo.kairo.gui.Icon;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Cosmetics: capes, wings, hats, bandanas, trails and emotes. Client-side only: they're drawn on your own
 * character (third person, F5, the inventory and the wardrobe preview); other players don't see them.
 * Edited in the wardrobe (ring → Cosmetics).
 */
public final class Cosmetics extends Module {
	// ---- styles ----

	public interface Styled extends EnumSetting.Labeled {
		boolean none();
	}

	public enum WingStyle implements Styled {
		NONE("None"), ANGEL("Angel"), DRAGON("Dragon"), BAT("Bat"), SERAPH("Seraph"), ENERGY("Energy"),
		DEMON("Demon"), PHOENIX("Phoenix"), CRYSTAL("Crystal"), SKELETAL("Skeletal");

		private final String label;

		WingStyle(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}

		@Override
		public boolean none() {
			return this == NONE;
		}
	}

	public enum HatStyle implements Styled {
		NONE("None"), CROWN("Crown"), HALO("Halo"), TOP_HAT("Top hat"), PARTY_HAT("Party hat"), WITCH_HAT("Witch hat"),
		CAT_EARS("Cat ears"), BUNNY_EARS("Bunny ears"), HORNS("Horns"), HEADPHONES("Headphones"), SUNGLASSES("Sunglasses"),
		COWBOY("Cowboy hat"), BEANIE("Beanie");

		private final String label;

		HatStyle(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}

		@Override
		public boolean none() {
			return this == NONE;
		}
	}

	public enum BandanaStyle implements Styled {
		NONE("None"), HEADBAND("Headband"), NINJA("Ninja band"), PIRATE("Pirate bandana"), FACE_MASK("Face bandana"),
		SCARF("Scarf"), NECKERCHIEF("Neckerchief");

		private final String label;

		BandanaStyle(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}

		@Override
		public boolean none() {
			return this == NONE;
		}
	}

	public enum TrailStyle implements Styled {
		NONE("None"), HEARTS("Hearts"), SPARKLES("Sparkles"), FLAMES("Flames"), SOUL_FLAMES("Soul flames"), NOTES("Notes"),
		SNOW("Snow"), TOTEM("Totem"), ENCHANT("Enchant"), CLOUDS("Clouds"), CHERRY("Cherry petals"), RAINBOW("Rainbow dust"),
		ELECTRIC("Electric");

		private final String label;

		TrailStyle(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}

		@Override
		public boolean none() {
			return this == NONE;
		}
	}

	public enum Pattern implements EnumSetting.Labeled {
		SOLID("Solid"), STRIPES("Stripes"), DOTS("Dots");

		private final String label;

		Pattern(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public enum EmoteCamera implements EnumSetting.Labeled {
		FRONT("Front view"), BACK("Behind you"), OFF("Don't change");

		private final String label;

		EmoteCamera(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	// ---- settings ----

	public final ChoiceSetting cape = add(new ChoiceSetting("cape", "Cape", "none", Cosmetics::capeChoices)
		.<ChoiceSetting>description("A built-in design, or any image")
		.browseWith("Add image…", done -> FilePicker.importInto(capeFolder(), "Images", "png;jpg;jpeg;bmp",
			file -> done.accept("file:" + file.getFileName()))));
	public final ColorSetting capeColor = add(new ColorSetting("cape_color", "Cape colour", 0xFF7FD8FF, false).followsAccent()
		.description("Used by the Gradient, Stripes, Checker and Neon designs"));
	public final ColorSetting capeColor2 = add(new ColorSetting("cape_color_2", "Cape second colour", 0xFF0B1019, false));

	public final EnumSetting<WingStyle> wings = add(new EnumSetting<>("wings", "Wings", WingStyle.NONE));
	public final ColorSetting wingColor = add(new ColorSetting("wing_color", "Wing colour", 0xFFF4F8FB, false));
	public final ColorSetting wingColor2 = add(new ColorSetting("wing_color_2", "Wing tip colour", 0xFF7FD8FF, false).followsAccent());
	public final SliderSetting wingSize = add(new SliderSetting("wing_size", "Wing size", 1.0, 0.5, 1.6, 0.05).multiplier());
	public final SliderSetting wingFlap = add(new SliderSetting("wing_flap", "Flap speed", 1.0, 0, 3, 0.1).multiplier()
		.description("0 = still"));
	public final BooleanSetting wingRainbow = add(new BooleanSetting("wing_rainbow", "Rainbow wings", false));
	public final BooleanSetting wingGlow = add(new BooleanSetting("wing_glow", "Glowing wings", false)
		.description("Always lit, even in the dark"));

	public final EnumSetting<HatStyle> hat = add(new EnumSetting<>("hat", "Hat", HatStyle.NONE));
	public final ColorSetting hatColor = add(new ColorSetting("hat_color", "Hat colour", 0xFF1A1D24, false));
	public final ColorSetting hatColor2 = add(new ColorSetting("hat_color_2", "Hat detail colour", 0xFFFFC94D, false));
	// Fit: every skin's head is different.
	public final SliderSetting hatHeight = add(new SliderSetting("hat_height", "Hat height", 0, -4, 4, 0.25).unit("px")
		.description("Move the hat up (+) or down (-)"));
	public final SliderSetting hatForward = add(new SliderSetting("hat_forward", "Hat forward", 0, -3, 3, 0.25).unit("px")
		.description("Move it towards the face (+) or the back (-)"));
	public final SliderSetting hatSize = add(new SliderSetting("hat_size", "Hat size", 1.0, 0.7, 1.4, 0.02).multiplier());
	public final SliderSetting hatTilt = add(new SliderSetting("hat_tilt", "Hat tilt", 0, -25, 25, 1).unit("°")
		.description("Tip it forwards (+) or back (-)"));
	public final SliderSetting earSpacing = add(new SliderSetting("ear_spacing", "Ear spacing", 0, -1.5, 3, 0.25).unit("px")
		.<SliderSetting>description("Move the ears further apart (+) or closer (-)").visibleWhen(this::catEars));
	public final SliderSetting earAngle = add(new SliderSetting("ear_angle", "Ear angle", 0, -30, 40, 1).unit("°")
		.<SliderSetting>description("Tilt the ears outwards (+) or inwards (-)").visibleWhen(this::catEars));
	public final SliderSetting earSize = add(new SliderSetting("ear_size", "Ear size", 1.0, 0.6, 1.6, 0.05).multiplier()
		.<SliderSetting>visibleWhen(this::catEars));
	public final BooleanSetting earTwitch = add(new BooleanSetting("ear_twitch", "Ear twitches", true)
		.<BooleanSetting>description("Ears flick now and then, sway a little and lie back when you run").visibleWhen(this::catEars));

	public final EnumSetting<BandanaStyle> bandana = add(new EnumSetting<>("bandana", "Bandana", BandanaStyle.NONE));
	public final ColorSetting bandanaColor = add(new ColorSetting("bandana_color", "Bandana colour", 0xFFD7263D, false));
	public final ColorSetting bandanaColor2 = add(new ColorSetting("bandana_color_2", "Bandana pattern colour", 0xFFF4F8FB, false));
	public final EnumSetting<Pattern> bandanaPattern = add(new EnumSetting<>("bandana_pattern", "Bandana pattern", Pattern.DOTS));

	public final EnumSetting<TrailStyle> trail = add(new EnumSetting<>("trail", "Trail", TrailStyle.NONE));
	public final SliderSetting trailDensity = add(new SliderSetting("trail_density", "Trail amount", 1.0, 0.25, 3, 0.25).multiplier());
	public final BooleanSetting trailWhenMoving = add(new BooleanSetting("trail_moving", "Only while moving", true));

	public final KeybindSetting emoteKey = add(new KeybindSetting("emote_key", "Emote wheel", Keybind.keyboard(InputConstants.KEY_B))
		.onPress(EmoteWheelScreen::open)
		.<KeybindSetting>description("Pick an emote; moving stops it"));
	public final EnumSetting<EmoteCamera> emoteCamera = add(new EnumSetting<>("emote_camera", "Camera during emotes", EmoteCamera.FRONT));
	public final BooleanSetting emoteBurst = add(new BooleanSetting("emote_burst", "Emote sparkle", true)
		.description("A small burst of light in your colour when an emote starts"));

	// ---- music emotes: your own song, danced to on the beat ----

	/** The dances a music emote can do (the two beat dances are made for it). */
	public enum MusicDance implements dev.mordo.kairo.core.settings.EnumSetting.Labeled {
		BEAT_BOUNCE("Beat bounce", Emotes.Emote.BEAT_BOUNCE),
		BEAT_STEP("Beat step", Emotes.Emote.BEAT_STEP),
		DANCE("Dance", Emotes.Emote.DANCE),
		FLOSS("Floss", Emotes.Emote.FLOSS),
		DISCO("Disco", Emotes.Emote.DISCO),
		ROBOT("Robot", Emotes.Emote.ROBOT),
		HEADBANG("Headbang", Emotes.Emote.HEADBANG),
		SHUFFLE("Shuffle", Emotes.Emote.SHUFFLE),
		WIGGLE("Wiggle", Emotes.Emote.WIGGLE);

		private final String label;
		public final Emotes.Emote emote;

		MusicDance(String label, Emotes.Emote emote) {
			this.label = label;
			this.emote = emote;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public final dev.mordo.kairo.core.settings.TextSetting music1Name = add(new dev.mordo.kairo.core.settings.TextSetting("music_1_name",
		"Music emote 1 name", "Music 1", 24).description("What it's called on the emote wheel"));
	public final dev.mordo.kairo.core.settings.ChoiceSetting music1 = add(dev.mordo.kairo.sound.SoundChoices.music("music_1", "Music emote 1 song",
		"Your own song (OGG or WAV, up to 5 minutes). Only you hear it"));
	public final SliderSetting music1Bpm = add(new SliderSetting("music_1_bpm", "Music emote 1 BPM", 120, 60, 200, 1)
		.description("The song's beats per minute: the dance moves on the beat"));
	public final SliderSetting music1Offset = add(new SliderSetting("music_1_offset", "Music emote 1 beat offset", 0, -500, 500, 10).unit(" ms")
		.description("Nudges the dance earlier or later until it lands on the beat"));
	public final EnumSetting<MusicDance> music1Dance = add(new EnumSetting<>("music_1_dance", "Music emote 1 dance", MusicDance.BEAT_BOUNCE));
	public final dev.mordo.kairo.core.settings.TextSetting music2Name = add(new dev.mordo.kairo.core.settings.TextSetting("music_2_name",
		"Music emote 2 name", "Music 2", 24).description("What it's called on the emote wheel"));
	public final dev.mordo.kairo.core.settings.ChoiceSetting music2 = add(dev.mordo.kairo.sound.SoundChoices.music("music_2", "Music emote 2 song",
		"Your own song (OGG or WAV, up to 5 minutes). Only you hear it"));
	public final SliderSetting music2Bpm = add(new SliderSetting("music_2_bpm", "Music emote 2 BPM", 120, 60, 200, 1)
		.description("The song's beats per minute: the dance moves on the beat"));
	public final SliderSetting music2Offset = add(new SliderSetting("music_2_offset", "Music emote 2 beat offset", 0, -500, 500, 10).unit(" ms")
		.description("Nudges the dance earlier or later until it lands on the beat"));
	public final EnumSetting<MusicDance> music2Dance = add(new EnumSetting<>("music_2_dance", "Music emote 2 dance", MusicDance.BEAT_STEP));
	public final SliderSetting musicVolume = add(new SliderSetting("music_volume", "Music emote volume", 0.8, 0.0, 1.0, 0.05).percent()
		.description("Also follows Minecraft's Jukebox/Note Blocks volume"));
	/** Your favourite emotes (the first page of the wheel), in order. Right-click an emote to add or remove it. */
	public final dev.mordo.kairo.core.settings.TextSetting emoteFavourites = add(new dev.mordo.kairo.core.settings.TextSetting("emote_favourites",
		"Favourite emotes", "WAVE,DANCE,BACKFLIP,FLOSS,DAB,CLAP,SIT,LAUGH", 400).<dev.mordo.kairo.core.settings.TextSetting>hidden());
	/** Whether the wardrobe preview turns by itself (the pause button on it). */
	public final BooleanSetting previewSpin = add(new BooleanSetting("preview_spin", "Turn the wardrobe preview", true).<BooleanSetting>hidden());

	public Cosmetics() {
		super("cosmetics", "Cosmetics", "Capes, wings, hats, trails and emotes", Category.VISUAL, Icon.HANGER, true);
	}

	private boolean catEars() {
		return hat.get() == HatStyle.CAT_EARS;
	}

	public static Cosmetics get() {
		return dev.mordo.kairo.core.ModuleManager.get(Cosmetics.class);
	}

	@Override
	@SuppressWarnings({"unchecked", "rawtypes"})
	public void init() {
		try {
			Files.createDirectories(capeFolder());
		} catch (IOException ignored) {
			// the import creates it again if needed
		}
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof AvatarRenderer<?> avatar) {
				helper.register(new CosmeticsLayer((RenderLayerParent) avatar, this));
			}
		});
	}

	@Override
	public Runnable openAction() {
		return () -> {
			Minecraft mc = Minecraft.getInstance();
			mc.gui.setScreen(dev.mordo.kairo.gui.menu.MenuScreen.openOn(dev.mordo.kairo.gui.menu.MenuScreen::cosmetics, mc.gui.screen()));
		};
	}

	@Override
	public void tick() {
		Trails.tick(this);
		Emotes.tick();
	}

	/** True for the render state of your own player (in the world, the inventory or the wardrobe preview). */
	/** Id of the stand-in player drawn on the Dashboard main menu (there's no player entity there). */
	public static final int PREVIEW_ID = Integer.MIN_VALUE + 7;

	public static boolean isLocal(AvatarRenderState state) {
		if (state.id == PREVIEW_ID) {
			return true;
		}
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null && state.id == mc.player.getId();
	}

	public static Path capeFolder() {
		return ClientInfo.configDir("capes");
	}

	private static List<Choice> capeChoices() {
		List<Choice> list = new ArrayList<>();
		list.add(new Choice("none", "None", ""));
		for (Capes.Design design : Capes.designs()) {
			list.add(new Choice("design:" + design.name().toLowerCase(Locale.ROOT), design.label(), "DESIGNS"));
		}
		Path dir = capeFolder();
		if (Files.isDirectory(dir)) {
			try (Stream<Path> files = Files.list(dir)) {
				files.filter(Files::isRegularFile)
					.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).matches(".*\\.(png|jpe?g|bmp)"))
					.sorted()
					.forEach(p -> list.add(new Choice("file:" + p.getFileName(), p.getFileName().toString(), "YOUR IMAGES")));
			} catch (IOException ignored) {
				// unreadable folder: just the designs
			}
		}
		return list;
	}
}
