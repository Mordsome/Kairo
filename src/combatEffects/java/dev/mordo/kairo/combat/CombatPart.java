package dev.mordo.kairo.combat;

import dev.mordo.kairo.api.AddonRegistrar;
import dev.mordo.kairo.api.KairoAddon;
import dev.mordo.kairo.core.ClientInfo;
import dev.mordo.kairo.part.KairoPart;
import dev.mordo.kairo.part.PartHooks;
import dev.mordo.kairo.port.Hud;

/**
 * Combat Effects: hit particles, kill effects, the hit flash and damage numbers. Built into Kairo Void; an addon for
 * Kairo. Its settings live in Kairo ({@code GameVisuals}, Hit Sounds' sound pack), so they are kept while it's missing.
 */
public final class CombatPart implements KairoPart, KairoAddon {
	@Override
	public void start() {
		PartHooks.HITS.add(new HitFx());
		PartHooks.HIT_PREVIEWS.add(HitFx.Preview::new);
		PartHooks.hitFlash = HitFx::hitFlash;
		Hud.addLast(ClientInfo.id("damage_numbers"), (g, delta) -> DamageNumbers.draw(g));
	}

	/** Listed as an addon only; {@link #start} does the work (an older Kairo ignores this part). */
	@Override
	public void register(AddonRegistrar kairo) {
	}
}
