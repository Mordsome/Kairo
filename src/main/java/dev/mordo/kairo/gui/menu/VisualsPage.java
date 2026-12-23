package dev.mordo.kairo.gui.menu;

import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.GameVisuals;
import dev.mordo.kairo.core.settings.Setting;
import dev.mordo.kairo.gui.Icon;
import dev.mordo.kairo.gui.widgets.Button;
import dev.mordo.kairo.gui.widgets.NavItem;
import dev.mordo.kairo.gui.widgets.PickTile;
import dev.mordo.kairo.gui.widgets.SettingsList;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/**
 * Visuals: the effects and animations in your world (hand animations, screen effects, hit effects, movement). How Kairo
 * itself looks is in Look (0.5.0). Changes apply live.
 */
public final class VisualsPage extends PanelPage {
	@Override
	public String backdropId() {
		return "visuals";
	}

	private record Section(String name, String subtitle, List<Setting<?>> resets, SettingsList list) {
	}

	private final List<Section> sections = new ArrayList<>();
	private final List<NavItem> nav = new ArrayList<>();
	private final Button reset;
	private int selected;
	/** The live previews at the top of sections: one stage, one scene at a time. */
	private final dev.mordo.kairo.gui.preview.PreviewBox stageBox = new dev.mordo.kairo.gui.preview.PreviewBox();
	private final dev.mordo.kairo.gui.preview.PreviewScene handScene = new dev.mordo.kairo.gui.preview.HandScene(
		() -> new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD), dev.mordo.kairo.part.HandPreview.Mode.ATTACK, null);
	private final dev.mordo.kairo.gui.preview.PreviewScene hitScene = new dev.mordo.kairo.gui.preview.DummyScene(
		new dev.mordo.kairo.gui.preview.KairoHitPreview());
	private final dev.mordo.kairo.gui.preview.PreviewScene moveScene = new dev.mordo.kairo.gui.preview.PlayerScene(
		new dev.mordo.kairo.gui.preview.KairoMovePreview());
	private final dev.mordo.kairo.gui.preview.PreviewTools hitSoundTools = soundTools();

	private static dev.mordo.kairo.gui.preview.PreviewTools soundTools() {
		var hits = dev.mordo.kairo.core.ModuleManager.get(dev.mordo.kairo.mods.HitSounds.class);
		java.util.function.BooleanSupplier pack = () -> hits.pack.get() != dev.mordo.kairo.mods.HitSounds.Pack.NONE;
		return new dev.mordo.kairo.gui.preview.PreviewTools()
			.sound("Hit", () -> hits.play("hit"))
			.sound("Critical hit", pack, () -> hits.play("crit"))
			.sound("Kill", pack, () -> hits.play("kill"));
	}

	/** A live 3D preview on top of a section's header. */
	private SettingsList.Section withScene(dev.mordo.kairo.gui.preview.PreviewScene scene, SettingsList.Section rest) {
		return (g, x, y, w, mx, my, fade, put) -> {
			float h = dev.mordo.kairo.gui.preview.PreviewBox.stripHeight(w);
			stageBox.render(g, scene, x, y, w, h, menu.unit(), fade);
			return h + 14 + rest.render(g, x, y + h + 14, w, mx, my, fade, put);
		};
	}

	/** A 2D preview box {@code h} tall as a section's header. */
	private SettingsList.Section flatPreview(dev.mordo.kairo.gui.Previewable preview, float h) {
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

	@Override
	public boolean onClick(float mx, float my, int button) {
		return button == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT && stageBox.mouseClicked(mx, my);
	}

	@Override
	public boolean onDrag(float mx, float my, int button) {
		stageBox.mouseDragged(mx, my);
		return false;
	}

	@Override
	public boolean onRelease(float mx, float my, int button) {
		stageBox.mouseReleased();
		return false;
	}

	VisualsPage(MenuScreen menu) {
		super(menu);
		ClientSettings s = ClientSettings.INSTANCE;
		GameVisuals v = GameVisuals.INSTANCE;

		nav.add(NavItem.header("IN GAME"));
		List<PickTile> swing = VisualsArt.swingTiles();
		List<PickTile> mining = VisualsArt.miningTiles();
		List<PickTile> shine = VisualsArt.shineTiles();
		List<PickTile> inspect = VisualsArt.inspectTiles();
		List<PickTile> glint = VisualsArt.glintTiles();
		// Plain Kairo: only with its addon (api.Features); Kairo Void always has it.
		if (dev.mordo.kairo.api.Features.ANIMATIONS.has()) {
			section("Animations", Icon.SWORD, "How your weapon and tools move and look. The hand above shows what you pick.",
				List.of(v.swingDuration, v.swingTrail, v.swingTrailRainbow, v.miningDuration, v.inspectKey, v.glintCustom),
				List.of(v.swingStyle, v.miningStyle, v.inspectStyle, v.heldShine, v.glintColor)).list().header(withScene(handScene, (g, x, y, w, mx, my, fade, put) -> {
				float h = PickTile.grid(g, "ATTACK", swing, x, y, w, fade, put);
				h += PickTile.grid(g, "MINING", mining, x, y + h, w, fade, put);
				h += PickTile.grid(g, "INSPECT (" + v.inspectKey.get().displayName().getString().toUpperCase(java.util.Locale.ROOT) + ")", inspect, x, y + h, w, fade, put);
				h += PickTile.grid(g, "HELD ITEM", shine, x, y + h, w, fade, put);
				return h + PickTile.grid(g, "SHIMMER COLOUR (ALSO ENCHANTED ITEMS)", glint, x, y + h, w, fade, put);
			}));
		}
		List<PickTile> filters = VisualsArt.filterTiles();
		List<Setting<?>> screen = List.of(v.filter, v.filterStrength, v.saturation, v.contrast, v.glow, v.vignette, v.accentVignette, v.chromatic,
			v.grain, v.letterbox, v.motionBlur, v.motionBlurTurning, v.lowHealthPulse);
		// Peek: the menu fades out to show them on the world (Low health as if you were on two hearts).
		dev.mordo.kairo.gui.preview.PreviewTools screenPeek = new dev.mordo.kairo.gui.preview.PreviewTools()
			.peek(screen, dev.mordo.kairo.render.ScreenFx::peekLowHealth);
		section("Screen effects", Icon.EYE, "Colour filters and camera effects on the world (not on menus or the HUD).",
			List.of(v.filterStrength, v.saturation, v.contrast, v.glow, v.vignette, v.accentVignette, v.chromatic, v.grain, v.letterbox,
				v.motionBlur, v.motionBlurTurning, v.lowHealthPulse),
			List.of(v.filter)).list().header((g, x, y, w, mx, my, fade, put) -> {
			float h = screenPeek.render(g, x, y, w, put) + 14;
			return h + PickTile.grid(g, "FILTER", filters, x, y + h, w, fade, put);
		});
		List<PickTile> hits = VisualsArt.hitTiles();
		List<PickTile> kills = VisualsArt.killTiles();
		List<PickTile> packs = VisualsArt.soundPackTiles();
		var hitSounds = dev.mordo.kairo.core.ModuleManager.get(dev.mordo.kairo.mods.HitSounds.class);
		// Plain Kairo: only with its addon (api.Features); Kairo Void always has it.
		if (dev.mordo.kairo.api.Features.COMBAT_EFFECTS.has()) {
			section("Hit effects", Icon.FLAME, "Particles on what you hit, an effect where it dies, and a sound pack. Only on your screen.",
				List.of(v.hitAmount, v.killSound, v.hitFlash, v.damageNumbers, hitSounds.packVolume),
				List.of(v.hitBurst, v.killEffect, hitSounds.pack)).list().header(withScene(hitScene, (g, x, y, w, mx, my, fade, put) -> {
				float h = hitSoundTools.render(g, x, y, w, put) + 14;
				h += PickTile.grid(g, "HIT PARTICLES", hits, x, y + h, w, fade, put);
				h += PickTile.grid(g, "KILL EFFECT", kills, x, y + h, w, fade, put);
				return h + PickTile.grid(g, "SOUND PACK (HITS, CRITS AND KILLS)", packs, x, y + h, w, fade, put);
			}));
		}

		List<PickTile> jumps = VisualsArt.jumpTiles();
		List<PickTile> booms = VisualsArt.explosionTiles();
		List<PickTile> trails = VisualsArt.projectileTiles();
		section("Movement & world", Icon.COMPASS, "Jumps, landings, speed, explosions, projectiles and dropped items.",
			List.of(v.landingEffect, v.speedLines, v.explosionShake, v.explosionFlash, v.trailOnlyMine, v.pearlRipple, v.itemPhysics, v.rareItemGlow),
			List.of(v.jumpEffect, v.explosionStyle, v.projectileTrail)).list().header(withScene(moveScene, (g, x, y, w, mx, my, fade, put) -> {
			float h = PickTile.grid(g, "JUMP", jumps, x, y, w, fade, put);
			h += PickTile.grid(g, "EXPLOSIONS", booms, x, y + h, w, fade, put);
			return h + PickTile.grid(g, "PROJECTILE TRAILS", trails, x, y + h, w, fade, put);
		}));

		// 0.5.0: theme, glass, menus and the ring live in Look; this row takes you there.
		nav.add(new NavItem("Colours, ring and menus", Icon.PALETTE, null, () -> false, () -> menu.navigate(menu.look())));
		reset = new Button("Reset section", null, Button.Style.SUBTLE, () -> {
			for (Setting<?> setting : sections.get(selected).resets()) {
				setting.reset();
			}
		}).textSize(11.5f);
	}

	/** {@code listed} get rows; {@code extra} are only reset (they're picked with tiles). */
	private Section section(String name, Icon icon, String subtitle, List<Setting<?>> listed, List<Setting<?>> extra) {
		int index = sections.size();
		List<Setting<?>> resets = new ArrayList<>(listed);
		resets.addAll(extra);
		Section section = new Section(name, subtitle, resets, SettingsList.forSettings(host, null, listed, false));
		sections.add(section);
		nav.add(new NavItem(name, icon, null, () -> selected == index, () -> {
			selected = index;
			sections.get(index).list().resetScroll();
		}));
		return section;
	}

	/** The sections' names, in order (for the visual tours). */
	public List<String> sectionNames() {
		return sections.stream().map(Section::name).toList();
	}

	/** Shows a section by index (0 = Animations). */
	public void select(int index) {
		selected = Math.clamp(index, 0, sections.size() - 1);
		sections.get(selected).list().resetScroll();
	}

	@Override
	public void show() {
		super.show();
		lookNotice();
	}

	/** The first time Visuals opens after updating to 0.5.0: where the theme and the ring went. */
	public static void lookNotice() {
		ClientSettings s = ClientSettings.INSTANCE;
		if (!s.lookNoticeShown.isOn()) {
			s.lookNoticeShown.set(true);
			dev.mordo.kairo.gui.Toasts.show("Theme, glass, menus and the ring have moved to Look.", dev.mordo.kairo.gui.Theme.accent(), 5000);
		}
	}

	@Override
	protected String navLabel() {
		return "VISUALS";
	}

	@Override
	protected List<NavItem> navItems() {
		return nav;
	}

	@Override
	protected void renderContent(GuiGraphicsExtractor g, float mx, float my, float fade, boolean live) {
		Section section = sections.get(selected);
		drawTitle(g, "Visuals", section.name(), contentX, fade);
		float resetW = reset.preferredWidth();
		reset.bounds(contentX + contentW - resetW, py + 28, resetW, 32);
		put(reset, g, mx, my, fade, live);
		float top = py + 92;
		if (section.subtitle() != null) {
			dev.mordo.kairo.render.font.Fonts.draw(g, dev.mordo.kairo.render.font.Typeface.OUTFIT_REGULAR, section.subtitle(), contentX, py + 82, 11,
				dev.mordo.kairo.gui.Theme.text(0.5f, fade));
			top = py + 104;
		}
		section.list().render(g, contentX, top, contentW + 14, py + ph - 20 - top, mx, my, fade, live);
	}

	@Override
	public boolean onScroll(float mx, float my, float amount) {
		return sections.get(selected).list().mouseScrolled(mx, my, amount);
	}


	@Override
	protected boolean showsModeCard() {
		return false;
	}
}
