package dev.mordo.kairo.part;

import net.minecraft.world.phys.Vec3;

/**
 * A part's hit effects in a menu preview, where there is no level: what it would spawn goes to the light particles in
 * use (the preview's own pool). Made fresh for each preview through {@link PartHooks#HIT_PREVIEWS}.
 */
public interface HitPreview {
	/** A hit landed at {@code at} (on the side facing you) on something {@code height} tall. */
	void hit(Vec3 at, float height, boolean crit);

	/** What was hit died, standing at {@code feet}. */
	void kill(Vec3 feet, float height);

	/** 20 times a second of preview time: effects that run for a while. */
	void tick();

	void reset();
}
