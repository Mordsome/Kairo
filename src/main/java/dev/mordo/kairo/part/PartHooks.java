package dev.mordo.kairo.part;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * The small hooks shared code calls and parts plug into (see {@link KairoPart}). Each starts empty, so without the
 * part nothing runs and nothing is allocated: a switched-off or missing part costs nothing per frame or tick.
 */
public final class PartHooks {
	private PartHooks() {
	}

	/** The edition's look and Void's switches; plain Kairo's by default. */
	public static EditionStyle style = new EditionStyle() {
	};

	/** Every client tick, after Kairo's own. */
	public static final List<Consumer<Minecraft>> TICK = new CopyOnWriteArrayList<>();
	/** When the game closes. */
	public static final List<Runnable> STOPPING = new CopyOnWriteArrayList<>();
	/** Screen effects on the finished world, right after Kairo's own (filters, glow...), before the GUI. */
	public static final List<Runnable> SCREEN_PASS = new CopyOnWriteArrayList<>();
	/** Over the finished world, before the hand (Void's sky, the cinematic kill). */
	public static final List<BiConsumer<CameraRenderState, SkyRenderState>> LEVEL_PASS = new CopyOnWriteArrayList<>();
	/** At the start of the GUI pass, before the menu blur (Void's drawn panorama). */
	public static final List<Runnable> BEFORE_GUI = new CopyOnWriteArrayList<>();
	/** When the whole GUI has been drawn, over everything (Void's death shatter). */
	public static final List<Runnable> AFTER_GUI = new CopyOnWriteArrayList<>();
	/** The client was told about an explosion (only when the shared visuals are live). */
	public static final List<Consumer<Vec3>> EXPLOSION = new CopyOnWriteArrayList<>();
	/** An entity left the client world. */
	public static final List<Consumer<Entity>> ENTITY_REMOVED = new CopyOnWriteArrayList<>();
	/** True while a part animates your hands (an inspect running, Void's energy blades). */
	public static final List<BooleanSupplier> HANDS_BUSY = new CopyOnWriteArrayList<>();
	/** Your hits and kills (see {@link HitTracker}). */
	public static final List<HitTracker.Listener> HITS = new CopyOnWriteArrayList<>();
	/** Parts that draw hit bursts and kill effects in a menu preview (each preview makes its own). */
	public static final List<java.util.function.Supplier<HitPreview>> HIT_PREVIEWS = new CopyOnWriteArrayList<>();
	/** Parts that animate the hand in a menu preview (each preview makes its own). */
	public static final List<java.util.function.Supplier<HandPreview>> HAND_PREVIEWS = new CopyOnWriteArrayList<>();

	/** The edge flash of your last hit, 0..1 (Combat Effects). */
	public static java.util.function.DoubleSupplier hitFlash = () -> 0;

	/** 32 sound levels from 0 to 1, low notes first, or null while nothing is heard (Music). Asking keeps it listening. */
	public static java.util.function.Supplier<float @org.jspecify.annotations.Nullable []> musicLevels = () -> null;

	/** The inspect key (Animations). */
	public static Runnable inspect = () -> {
	};

	public static void tick(Minecraft mc) {
		for (Consumer<Minecraft> hook : TICK) {
			hook.accept(mc);
		}
	}

	public static void run(List<Runnable> hooks) {
		for (Runnable hook : hooks) {
			hook.run();
		}
	}

	public static boolean handsBusy() {
		for (BooleanSupplier hook : HANDS_BUSY) {
			if (hook.getAsBoolean()) {
				return true;
			}
		}
		return false;
	}
}
