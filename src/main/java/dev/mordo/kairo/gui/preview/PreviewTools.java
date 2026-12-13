package dev.mordo.kairo.gui.preview;

import dev.mordo.kairo.core.settings.Setting;
import dev.mordo.kairo.gui.Icon;
import dev.mordo.kairo.gui.widgets.Button;
import dev.mordo.kairo.gui.widgets.PeekButton;
import dev.mordo.kairo.gui.widgets.Widget;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * A row of preview tools over a mod's or visual's settings: Peek (for screen effects: hold it, or drag one of the
 * settings' sliders, and the menu fades out), Try it (plays an event's effect on the world) and ▶ buttons that play its
 * sounds.
 */
public final class PreviewTools {
	public static final float HEIGHT = 30;

	private record Sound(Button button, BooleanSupplier shown) {
	}

	private @Nullable PeekButton peek;
	private Collection<? extends Setting<?>> peekSettings = List.of();
	private Runnable whilePeeking = () -> {
	};
	private final List<Sound> sounds = new ArrayList<>();

	/** Peek for these settings. */
	public PreviewTools peek(Collection<? extends Setting<?>> settings) {
		return peek(settings, () -> {
		});
	}

	/** Peek for these settings, running {@code whilePeeking} every frame while the menu is faded out. */
	public PreviewTools peek(Collection<? extends Setting<?>> settings, Runnable whilePeeking) {
		this.peek = new PeekButton();
		this.peekSettings = settings;
		this.whilePeeking = whilePeeking;
		return this;
	}

	/** A ▶ button that plays a sound. */
	public PreviewTools sound(String label, Runnable play) {
		return sound(label, () -> true, play);
	}

	public PreviewTools sound(String label, BooleanSupplier shown, Runnable play) {
		Button b = new Button(label, Icon.PLAY, Button.Style.SUBTLE, play).textSize(12);
		sounds.add(new Sound(b, shown));
		return this;
	}

	/**
	 * Try it: plays a sample of an effect that only shows when something happens, on the world, for {@code seconds}.
	 * Only in a world (on the main menu there is nothing to show it on).
	 */
	public PreviewTools tryIt(Runnable effect, float seconds) {
		return tryIt("Try it", effect, seconds);
	}

	/** The same with its own label, for a row where only one part can be tried. */
	public PreviewTools tryIt(String label, Runnable effect, float seconds) {
		return sound(label, () -> net.minecraft.client.Minecraft.getInstance().level != null, () -> Peek.play(effect, seconds));
	}

	public boolean hasPeek() {
		return peek != null;
	}

	/** Lays the tools out at (x, y), {@code w} wide, handing them to {@code put}; returns the height used. */
	public float render(GuiGraphicsExtractor g, float x, float y, float w, Consumer<Widget> put) {
		float cx = x;
		if (peek != null) {
			Peek.watch(peekSettings, whilePeeking);
			float pw = peek.preferredWidth();
			peek.bounds(cx, y, pw, HEIGHT);
			put.accept(peek);
			cx += pw + 10;
		}
		for (Sound s : sounds) {
			if (!s.shown().getAsBoolean()) {
				continue;
			}
			float bw = s.button().preferredWidth() + 8;
			if (cx + bw > x + w) {
				break;
			}
			s.button().bounds(cx, y, bw, HEIGHT);
			put.accept(s.button());
			cx += bw + 8;
		}
		return HEIGHT;
	}
}
