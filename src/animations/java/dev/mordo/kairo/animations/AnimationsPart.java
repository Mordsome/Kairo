package dev.mordo.kairo.animations;

import dev.mordo.kairo.api.AddonRegistrar;
import dev.mordo.kairo.api.KairoAddon;
import dev.mordo.kairo.part.KairoPart;
import dev.mordo.kairo.part.PartHooks;

/**
 * Animations: attack, mining and inspect animations, the swing trail, held item looks and the shimmer colour. Built
 * into Kairo Void; an addon for Kairo. Its settings live in Kairo ({@code GameVisuals}), so they are kept while it's
 * missing.
 */
public final class AnimationsPart implements KairoPart, KairoAddon {
	@Override
	public void start() {
		PartHooks.inspect = HandAnimations::inspect;
		PartHooks.HANDS_BUSY.add(HandAnimations::inspecting);
		PartHooks.TICK.add(GlintTint::tick);
		PartHooks.HAND_PREVIEWS.add(HandAnimations.Preview::new);
	}

	/** Listed as an addon only; {@link #start} does the work (an older Kairo ignores this part). */
	@Override
	public void register(AddonRegistrar kairo) {
	}
}
