package dev.mordo.kairo.combat;

import dev.mordo.kairo.core.GameVisuals;
import dev.mordo.kairo.part.PartHooks;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.Visuals;
import dev.mordo.kairo.render.font.Fonts;
import dev.mordo.kairo.render.font.Typeface;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/** Floating damage numbers over what you hit (Kairo Void draws its own kind when "Kinetic numbers" is on). */
final class DamageNumbers {
	private static final RandomSource RANDOM = RandomSource.create();

	private record DamageNumber(Entity entity, Vec3 offset, String text, int color, long start, boolean big) {
	}

	private static final List<DamageNumber> NUMBERS = new ArrayList<>();

	private DamageNumbers() {
	}

	static void add(Entity entity, float amount) {
		if (!GameVisuals.INSTANCE.damageNumbers.isOn() || amount < 0.05f || !Visuals.live()) {
			return;
		}
		if (PartHooks.style.kineticDamage(entity, amount)) {
			return;
		}
		String text = amount == Math.floor(amount) ? String.valueOf((int) amount) : String.format(Locale.ROOT, "%.1f", amount);
		boolean big = amount >= 6;
		int color = big ? 0xFFFFB347 : 0xFFFFFFFF;
		Vec3 offset = new Vec3(RANDOM.nextGaussian() * 0.25, entity.getBbHeight() + 0.2, RANDOM.nextGaussian() * 0.25);
		NUMBERS.add(new DamageNumber(entity, offset, "-" + text, color, System.nanoTime(), big));
		if (NUMBERS.size() > 24) {
			NUMBERS.remove(0);
		}
	}

	static void draw(GuiGraphicsExtractor g) {
		if (NUMBERS.isEmpty()) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) {
			NUMBERS.clear();
			return;
		}
		var camera = mc.gameRenderer.mainCamera();
		Vec3 eye = camera.position();
		Vector3fc forward = camera.forwardVector();
		long now = System.nanoTime();
		for (Iterator<DamageNumber> it = NUMBERS.iterator(); it.hasNext(); ) {
			DamageNumber n = it.next();
			float age = (now - n.start()) / 1e9f;
			if (age > 1.2f) {
				it.remove();
				continue;
			}
			Vec3 pos = n.entity().position().add(n.offset()).add(0, age * 0.7, 0);
			double depth = (pos.x - eye.x) * forward.x() + (pos.y - eye.y) * forward.y() + (pos.z - eye.z) * forward.z();
			if (depth < 0.3) {
				continue;
			}
			Vec3 ndc = mc.gameRenderer.projectPointToScreen(pos);
			if (Math.abs(ndc.x) > 1.1 || Math.abs(ndc.y) > 1.1) {
				continue;
			}
			float sx = (float) ((ndc.x * 0.5 + 0.5) * g.guiWidth());
			float sy = (float) ((1 - (ndc.y * 0.5 + 0.5)) * g.guiHeight());
			float pop = age < 0.12f ? 0.6f + age / 0.12f * 0.6f : Math.max(1, 1.2f - (age - 0.12f) * 2);
			float alpha = age > 0.8f ? 1 - (age - 0.8f) / 0.4f : 1;
			float size = (float) Math.clamp(26 / depth, 7, 18) * pop * (n.big() ? 1.25f : 1);
			Fonts.draw(g, Typeface.OUTFIT_BOLD, n.text(), sx, sy, size, Colors.withAlpha(n.color(), alpha), Fonts.Align.CENTER, 0, true);
		}
	}
}
