package dev.mordo.kairo.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.mordo.kairo.core.VoidSettings;
import dev.mordo.kairo.cosmetics.Geo;
import dev.mordo.kairo.mixin.ItemStackRenderStateAccessor;
import dev.mordo.kairo.mixin.LayerRenderStateAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

import java.util.Random;

/**
 * Bow charge: light gathers at the arrow's tip while you draw a bow or load a crossbow, a small ring and flash when
 * it's full, and a burst along the shot when you let go. Only what the item itself already shows you.
 */
public final class BowCharge {
	/** What one bow remembers (one per hand, or a preview's). */
	public static final class State {
		private float charge;
		private boolean loaded;
		private long fullAt;
		private long shotAt;
		private float shotPower;

		public void clear() {
			charge = 0;
			loaded = false;
			fullAt = shotAt = 0;
		}
	}

	private static final State MAIN = new State();
	private static final State OFF = new State();
	private static final float FULL_LIFE = 0.5f;
	private static final float SHOT_LIFE = 0.35f;

	private BowCharge() {
	}

	public static boolean wanted(ItemStack stack) {
		return Visuals.on() && VoidSettings.INSTANCE.bowCharge.isOn() && (stack.getItem() instanceof BowItem || stack.getItem() instanceof CrossbowItem);
	}

	/** Yours, in the hand being drawn. */
	public static void draw(PoseStack poseStack, SubmitNodeCollector collector, ItemStackRenderState item, ItemStack stack, InteractionHand hand, float partial) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) {
			return;
		}
		boolean crossbow = stack.getItem() instanceof CrossbowItem;
		boolean using = player.isUsingItem() && player.getUsedItemHand() == hand;
		float ticks = using ? player.getTicksUsingItem() + partial : 0;
		float charge = !using ? 0 : crossbow ? Math.clamp(ticks / CrossbowItem.getChargeDuration(stack, player), 0, 1) : power(ticks);
		draw(poseStack, collector, item, hand == InteractionHand.MAIN_HAND ? MAIN : OFF, charge, crossbow, crossbow && CrossbowItem.isCharged(stack));
	}

	/** How far a bow is drawn after so many ticks: Minecraft's own curve. */
	public static float power(float ticks) {
		float f = ticks / 20;
		return Math.clamp((f * f + f * 2) / 3, 0, 1);
	}

	/** Draws it for {@code charge} (0: not drawing), working out the rest from what it was before. */
	public static void draw(PoseStack poseStack, SubmitNodeCollector collector, ItemStackRenderState item, State state, float charge, boolean crossbow, boolean loaded) {
		long now = System.nanoTime();
		boolean full = crossbow ? loaded || charge >= 1 : charge >= 1;
		boolean wasFull = crossbow ? state.loaded || state.charge >= 1 : state.charge >= 1;
		if (full && !wasFull && state.charge > 0) {
			state.fullAt = now;
		}
		// Let go of the bow, or the loaded crossbow went off.
		if (!crossbow && charge == 0 && state.charge > 0.12f || crossbow && state.loaded && !loaded) {
			state.shotAt = now;
			state.shotPower = crossbow ? 1 : state.charge;
			state.fullAt = 0;
		}
		state.charge = charge;
		state.loaded = loaded;
		float sinceFull = state.fullAt == 0 ? 10 : (now - state.fullAt) / 1e9f;
		float sinceShot = state.shotAt == 0 ? 10 : (now - state.shotAt) / 1e9f;
		if (charge <= 0 && sinceFull > FULL_LIFE && sinceShot > SHOT_LIFE) {
			return;
		}
		var access = (ItemStackRenderStateAccessor) (Object) item;
		var layers = access.kairo$layers();
		if (access.kairo$activeLayerCount() < 1 || layers.length < 1) {
			return;
		}
		var layer = (LayerRenderStateAccessor) (Object) layers[0];
		VoidSettings s = VoidSettings.INSTANCE;
		boolean calm = VoidComfort.calm();
		boolean still = VoidComfort.still();
		float t = (now / 1_000_000L % 3_600_000L) / 1000f;
		int col = VoidColors.color(s.actionColor.get(), 0.3f, t);
		int bright = Colors.lerp(col, 0xFFFFFFFF, 0.6f);
		boolean flash = s.bowChargeFlash.isOn() && !calm;
		float power = state.shotPower;
		poseStack.pushPose();
		layer.kairo$itemTransform().apply(access.kairo$displayContext().leftHand(), poseStack.last());
		poseStack.last().mulPose(layer.kairo$localTransform());
		collector.submitCustomGeometry(poseStack, Geo.glowType(), (pose, b) -> {
			// In the item's picture the arrow points to the top left; the bow draws it back a little.
			float d = 0.70710677f;
			float back = crossbow ? 0.19f : 0.055f + 0.1f * charge;
			Vector3f tip = new Vector3f(back, 1 - back, 0.5f);
			Vector3f along = new Vector3f(-d, d, 0);
			Vector3f across = new Vector3f(d, d, 0);
			Vector3f deep = new Vector3f(0, 0, 1);
			if (charge > 0) {
				float a = Math.min(1, charge * 1.3f);
				// The light at the tip grows; motes spiral in towards it.
				glow(pose, b, tip, along, across, deep, 0.05f + 0.1f * charge, Colors.withAlpha(col, 0.55f * a));
				glow(pose, b, tip, along, across, deep, 0.02f + 0.035f * charge, Colors.withAlpha(bright, 0.95f * a));
				GlowGeo.flatLine(pose, b, tip, new Vector3f(along).mul(-0.55f * charge).add(tip), deep, 0.022f, Colors.withAlpha(bright, 0.8f * a), Colors.withAlpha(col, 0));
				Random random = new Random(5);
				int n = VoidComfort.count(12);
				for (int i = 0; i < n; i++) {
					float k = (t * (0.9f + charge * 0.9f) + random.nextFloat()) % 1;
					double angle = random.nextDouble() * Math.PI * 2 + (still ? 0 : k * 3.2);
					float r = (0.34f - 0.1f * charge) * (1 - k) * (1 - k * 0.3f) + 0.015f;
					Vector3f p = GlowGeo.around(tip, across, deep, r, angle).add(new Vector3f(along).mul(0.16f * (1 - k) * (random.nextFloat() - 0.3f)));
					glow(pose, b, p, along, across, deep, 0.011f + 0.009f * k, Colors.withAlpha(bright, a * k * (1 - k) * 4 * 0.9f));
				}
			}
			if (charge >= 1 || loaded && sinceFull < FULL_LIFE) {
				// Held full: a ring stays round the tip, breathing.
				float hold = charge >= 1 ? 1 : 1 - sinceFull / FULL_LIFE;
				float breathe = still ? 0 : 0.008f * (float) Math.sin(t * 5);
				GlowGeo.arc(pose, b, tip, across, deep, 0.105f + breathe, 0.012f, 0, Math.PI * 2, Colors.withAlpha(bright, 0.8f * hold));
			}
			if (flash && sinceFull < FULL_LIFE) {
				float k = sinceFull / FULL_LIFE;
				float f = (1 - k) * (1 - k);
				GlowGeo.arc(pose, b, tip, across, deep, 0.08f + 0.42f * (1 - f), 0.02f * (1 - k) + 0.004f, 0, Math.PI * 2, Colors.withAlpha(bright, 0.9f * f));
				glow(pose, b, tip, along, across, deep, 0.22f, Colors.withAlpha(bright, 0.75f * f * f));
			}
			if (sinceShot < SHOT_LIFE) {
				// Let go: rings and rays shoot out along the arrow's way.
				float k = sinceShot / SHOT_LIFE;
				float f = (1 - k) * (1 - k) * power * (calm ? 0.5f : 1);
				for (int i = 0; i < 3; i++) {
					Vector3f c = new Vector3f(along).mul((still ? 0.1f : k) * (0.25f + i * 0.3f) * power).add(tip);
					GlowGeo.arc(pose, b, c, across, deep, (0.05f + 0.2f * k) * (1 - i * 0.22f), 0.022f, 0, Math.PI * 2, Colors.withAlpha(i == 0 ? bright : col, 0.9f * f));
				}
				Random random = new Random(9);
				for (int i = 0; i < 9; i++) {
					double a = random.nextDouble() * Math.PI * 2;
					Vector3f dir = new Vector3f(along).mul(1.2f + random.nextFloat()).add(GlowGeo.around(new Vector3f(), across, deep, 0.45f, a)).normalize();
					Vector3f from = new Vector3f(dir).mul(0.05f + (still ? 0.1f : 0.5f * k) * power).add(tip);
					GlowGeo.flatLine(pose, b, from, new Vector3f(dir).mul(0.16f * (1 - k)).add(from), deep, 0.02f, Colors.withAlpha(bright, f), Colors.withAlpha(col, 0));
				}
				glow(pose, b, tip, along, across, deep, 0.18f, Colors.withAlpha(bright, 0.7f * f * f));
			}
		});
		poseStack.popPose();
	}

	/** A small light seen from every side: three discs through one point. */
	private static void glow(PoseStack.Pose pose, VertexConsumer b, Vector3f c, Vector3f x, Vector3f y, Vector3f z, float r, int color) {
		GlowGeo.disc(pose, b, c, x, y, r, color, 10);
		GlowGeo.disc(pose, b, c, y, z, r, color, 10);
		GlowGeo.disc(pose, b, c, x, z, r, color, 10);
	}
}
