package dev.mordo.kairo.gui.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.mordo.kairo.core.GameVisuals;
import dev.mordo.kairo.core.VoidSettings;
import dev.mordo.kairo.render.WeaponAura;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemStack;

/** This row's settings for a {@link HandScene}, and Void's weapon aura round the blade. */
public final class VoidHandPreview implements HandScene.Effects {
	/** Matches the hand preview's swing every 1.3 s (charging again after each). */
	private static final float SWING_EVERY = 1.3f;

	private final PreviewShow show;

	public VoidHandPreview(PreviewShow show) {
		this.show = show;
		VoidSettings s = VoidSettings.INSTANCE;
		GameVisuals v = GameVisuals.INSTANCE;
		hideUnlessMine(v.swingTrail, false);
		hideUnlessMine(s.slashes, false);
		hideUnlessMine(s.weaponAura, false);
		hideUnlessMine(v.heldShine, GameVisuals.HeldShine.NONE);
	}

	private <T> void hideUnlessMine(dev.mordo.kairo.core.settings.Setting<T> setting, T off) {
		if (!show.has(setting)) {
			show.hide(setting, off);
		}
	}

	@Override
	public void during(Runnable draw) {
		show.during(draw);
	}

	@Override
	public void decorate(PoseStack pose, SubmitNodeCollector collector, ItemStack stack, ItemStackRenderState item, float time) {
		if (!WeaponAura.wanted(stack)) {
			return;
		}
		float since = (time - 0.3f) % SWING_EVERY;
		WeaponAura.previewCharge = time < 0.3f ? 1 : Math.clamp(since / 0.65f, 0, 1);
		try {
			WeaponAura.draw(pose, collector, item);
		} finally {
			WeaponAura.previewCharge = -1;
		}
	}
}
