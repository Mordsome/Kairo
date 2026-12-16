package dev.mordo.kairo.hud;

import dev.mordo.kairo.core.Category;
import dev.mordo.kairo.core.Module;
import dev.mordo.kairo.core.settings.BooleanSetting;
import dev.mordo.kairo.core.settings.ColorSetting;
import dev.mordo.kairo.core.settings.EnumSetting;
import dev.mordo.kairo.core.settings.SliderSetting;
import dev.mordo.kairo.gui.Icon;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Base for HUD mods. Position is an anchor plus an offset stored as a fraction of the screen size,
 * so layouts survive resolution and GUI scale changes. The default style matches a classic PvP HUD:
 * black box at 45%, vanilla-style text shadow, white labels, coloured values.
 *
 * <p>Each frame {@link HudManager} calls {@link #layout} (set {@link #width}/{@link #height}) and then
 * {@link #draw} with the origin at the element's top-left, in HUD units (GUI pixels before scaling).
 */
public abstract class HudElement extends Module {
	public final EnumSetting<Anchor> anchor;
	public final SliderSetting offsetX;
	public final SliderSetting offsetY;

	public final SliderSetting scale = add(new SliderSetting("scale", "Scale", 1.0, 0.5, 2.5, 0.05).multiplier());
	// The style. With the HUD style's "one style for all" on, these read the shared style (unless this mod has its own)
	// and hide from this mod's page; their own saved values stay as they are.
	public final BooleanSetting background = add(new BooleanSetting("background", "Background", true)
		.<BooleanSetting>follows(() -> shares() ? SharedHudStyle.get().background : null).visibleWhen(this::ownStyleShown));
	public final ColorSetting backgroundColor = add(new ColorSetting("background_color", "Background colour", 0x73000000).themeBackground()
		.<ColorSetting>follows(() -> shares() ? SharedHudStyle.get().backgroundColor : null).visibleWhen(() -> ownStyleShown() && background.isOn()));
	public final SliderSetting cornerRadius = add(new SliderSetting("corner_radius", "Corner radius", 0, 0, 8, 0.5).unit("px")
		.<SliderSetting>follows(() -> shares() ? SharedHudStyle.get().cornerRadius : null).visibleWhen(() -> ownStyleShown() && background.isOn()));
	public final ColorSetting textColor = add(new ColorSetting("text_color", "Label colour", 0xFFFFFFFF).themeText()
		.<ColorSetting>follows(() -> shares() ? SharedHudStyle.get().textColor : null).visibleWhen(this::ownStyleShown));
	public final ColorSetting valueColor = add(new ColorSetting("value_color", "Value colour", 0xFF7FD8FF).followsAccent()
		.<ColorSetting>follows(() -> shares() ? SharedHudStyle.get().valueColor : null).visibleWhen(this::ownStyleShown));
	public final BooleanSetting textShadow = add(new BooleanSetting("text_shadow", "Text shadow", true)
		.<BooleanSetting>follows(() -> shares() ? SharedHudStyle.get().textShadow : null).visibleWhen(this::ownStyleShown));
	public final SliderSetting padding = add(new SliderSetting("padding", "Padding", 3, 0, 10, 1).unit("px")
		.<SliderSetting>follows(() -> shares() ? SharedHudStyle.get().padding : null).visibleWhen(this::ownStyleShown));
	/** This mod keeps its own style while the HUD style is shared. */
	public final BooleanSetting ownStyle = add(new BooleanSetting("own_style", "Own style", false).<BooleanSetting>hidden());
	/** Whether {@link #ownStyle} has been decided (an addon's HUD mod decides once, when it first loads). */
	public final BooleanSetting ownStyleDecided = add(new BooleanSetting("own_style_decided", "Own style decided", false).<BooleanSetting>hidden());

	/** Size of the content box this frame, in HUD units (before scale). */
	protected float width;
	protected float height;

	protected HudElement(String id, String name, String description, Icon icon, boolean enabledByDefault,
						 Anchor defaultAnchor, double defaultOffsetX, double defaultOffsetY) {
		this(id, name, description, Category.HUD, icon, enabledByDefault, defaultAnchor, defaultOffsetX, defaultOffsetY);
	}

	protected HudElement(String id, String name, String description, Category category, Icon icon, boolean enabledByDefault,
						 Anchor defaultAnchor, double defaultOffsetX, double defaultOffsetY) {
		super(id, name, description, category, icon, enabledByDefault);
		this.anchor = add(new EnumSetting<>("anchor", "Anchor", defaultAnchor).hidden());
		this.offsetX = add(new SliderSetting("offset_x", "Offset X", defaultOffsetX, -1, 1, 0).hidden());
		this.offsetY = add(new SliderSetting("offset_y", "Offset Y", defaultOffsetY, -1, 1, 0).hidden());
	}

	// ---- the shared HUD style ----

	/** Reads the shared style now. */
	public boolean shares() {
		return SharedHudStyle.on() && !ownStyle.getNormal();
	}

	private boolean ownStyleShown() {
		return !shares();
	}

	/** The seven style settings, in the same order as {@link SharedHudStyle#style()}. */
	public java.util.List<dev.mordo.kairo.core.settings.Setting<?>> style() {
		return java.util.List.of(background, backgroundColor, cornerRadius, textColor, valueColor, textShadow, padding);
	}

	/** Made with style defaults of its own (the Music Visualiser has no background). */
	public boolean designedApart() {
		SharedHudStyle shared = SharedHudStyle.get();
		if (shared == null) {
			return false;
		}
		var mine = style();
		var theirs = shared.style();
		for (int i = 0; i < mine.size(); i++) {
			if (!java.util.Objects.equals(mine.get(i).getDefault(), theirs.get(i).getDefault())) {
				return true;
			}
		}
		return false;
	}

	/** None of its style changed from its own defaults (no PvP overrides either). */
	boolean untouched() {
		for (var s : style()) {
			if (!java.util.Objects.equals(s.getNormal(), s.getDefault()) || s.hasPvpOverride()) {
				return false;
			}
			if (s instanceof ColorSetting c && c.mode() != ColorSetting.Mode.STATIC) {
				return false;
			}
		}
		return true;
	}

	/** Gives this mod its own style, starting from the shared one so nothing jumps. */
	public void takeOwnStyle() {
		SharedHudStyle shared = SharedHudStyle.get();
		if (shared != null && shares()) {
			var mine = style();
			var theirs = shared.style();
			for (int i = 0; i < mine.size(); i++) {
				SharedHudStyle.copy(theirs.get(i), mine.get(i));
			}
		}
		ownStyle.set(true);
	}

	/** Work out {@link #width} and {@link #height} for this frame. {@code preview}: no world, show sample data. */
	protected abstract void layout(boolean preview);

	/** Draw at the origin, inside width x height. */
	protected abstract void draw(GuiGraphicsExtractor g, boolean preview);

	// ---- geometry ----

	public float width() {
		return width;
	}

	public float height() {
		return height;
	}

	/** The size it's drawn at: its own size times the HUD size (Visuals → Size). */
	public float scaleValue() {
		return scale.floatValue() * dev.mordo.kairo.core.UiScaling.hud();
	}

	/** Top-left x on a screen {@code guiWidth} GUI pixels wide. */
	public float screenX(float guiWidth) {
		Anchor a = anchor.get();
		// The distance from the anchor grows with the HUD size too, so the whole layout scales evenly.
		return a.fx * guiWidth + offsetX.floatValue() * guiWidth * dev.mordo.kairo.core.UiScaling.hud() - a.fx * width * scaleValue();
	}

	public float screenY(float guiHeight) {
		Anchor a = anchor.get();
		return a.fy * guiHeight + offsetY.floatValue() * guiHeight * dev.mordo.kairo.core.UiScaling.hud() - a.fy * height * scaleValue();
	}

	/**
	 * Stores a new top-left position for the mode the player is in (in PvP mode it becomes the element's
	 * PvP position). The anchor is picked from the third of the screen the element's centre is in, so
	 * resizing the window keeps elements near the edge they were placed against.
	 */
	public void moveTo(float x, float y, float guiWidth, float guiHeight) {
		float w = width * scaleValue();
		float h = height * scaleValue();
		float cx = (x + w / 2) / guiWidth;
		float cy = (y + h / 2) / guiHeight;
		int col = cx < 1 / 3f ? 0 : cx > 2 / 3f ? 2 : 1;
		int row = cy < 1 / 3f ? 0 : cy > 2 / 3f ? 2 : 1;
		Anchor a = Anchor.values()[row * 3 + col];
		// All three together, so a PvP position never mixes with parts of the normal one.
		anchor.setEffective(a);
		float hud = dev.mordo.kairo.core.UiScaling.hud();
		offsetX.setEffective((double) ((x + a.fx * w - a.fx * guiWidth) / guiWidth / hud));
		offsetY.setEffective((double) ((y + a.fy * h - a.fy * guiHeight) / guiHeight / hud));
	}

	/** Position and size back to default for the current mode (in PvP mode: back to "same as normal"). */
	public void resetPosition() {
		anchor.resetEffective();
		offsetX.resetEffective();
		offsetY.resetEffective();
		scale.resetEffective();
	}

	/** True if this element has its own PvP position or size. */
	public boolean hasPvpPlacement() {
		return anchor.hasPvpOverride() || offsetX.hasPvpOverride() || offsetY.hasPvpOverride() || scale.hasPvpOverride();
	}

	// ---- glide between layouts (driven by HudManager) ----

	/** Where it was drawn last frame (GUI pixels) and whether it was drawn at all. */
	float lastX;
	float lastY;
	float lastScale = 1;
	boolean drawnLastFrame;
	/** Start of the current glide; only valid while HudManager's glide runs. */
	float fromX;
	float fromY;
	float fromScale;
	boolean glides;

	// ---- drawing helpers ----

	protected float pad() {
		return padding.floatValue();
	}

	protected boolean shadow() {
		return textShadow.isOn();
	}

	/** The background box over the whole element (if enabled). */
	protected void drawBackground(GuiGraphicsExtractor g) {
		drawBox(g, 0, 0, width, height, backgroundColor.argb());
	}

	protected void drawBox(GuiGraphicsExtractor g, float x, float y, float w, float h, int color) {
		if (background.isOn()) {
			float seed = id().hashCode() % 97 + x * 0.13f + y * 0.07f;
			HudFx.box(g, x, y, w, h, cornerRadius.floatValue(), color, seed, 0);
		}
	}

	/** "Label value" in label and value colours; returns the x after it. */
	protected float drawPair(GuiGraphicsExtractor g, String label, String value, float x, float y, int valueArgb) {
		float after = HudText.draw(g, label, x, y, textColor.argb(), shadow());
		return HudText.draw(g, value, after, y, valueArgb, shadow());
	}
}
