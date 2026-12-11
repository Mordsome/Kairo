package dev.mordo.kairo.gui.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.mordo.kairo.core.ModuleManager;
import dev.mordo.kairo.mods.ItemScale;
import dev.mordo.kairo.part.HandPreview;
import dev.mordo.kairo.part.PartHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Your right hand's item as you see it in first person, on its own: swinging now and then, mining or being inspected.
 * The scene is in view space (you at the origin looking down −z), so the camera stays put. Animations come from the
 * parts ({@link PartHooks#HAND_PREVIEWS}); Item Scale applies as in the game.
 */
public final class HandScene implements PreviewScene {
	public interface Effects {
		/** Runs the drawing (to show this row's settings while it draws). */
		default void during(Runnable draw) {
			draw.run();
		}

		/** After the item, in its pose: Void's weapon aura. */
		default void decorate(PoseStack pose, SubmitNodeCollector collector, ItemStack stack, ItemStackRenderState item, float time) {
		}

		default void reset() {
		}
	}

	private final Supplier<ItemStack> stack;
	private final HandPreview.Mode mode;
	private final @Nullable Effects effects;
	private final List<HandPreview> parts = new ArrayList<>();
	private final ItemStackRenderState item = new ItemStackRenderState();

	public HandScene(Supplier<ItemStack> stack, HandPreview.Mode mode, @Nullable Effects effects) {
		this.stack = stack;
		this.mode = mode;
		this.effects = effects;
		for (var make : PartHooks.HAND_PREVIEWS) {
			parts.add(make.get());
		}
	}

	@Override
	public boolean turns() {
		return false;
	}

	@Override
	public com.mojang.blaze3d.platform.Lighting.Entry lighting() {
		return com.mojang.blaze3d.platform.Lighting.Entry.ITEMS_3D;
	}

	/** Roughly from your eye: the item is down and to the right of it. */
	@Override
	public float[] view() {
		return new float[] {38, 28};
	}

	@Override
	public Vec3 target() {
		return new Vec3(0.72, -0.22, -0.8);
	}

	@Override
	public float span() {
		return 1.75f;
	}

	@Override
	public void reset() {
		for (HandPreview p : parts) {
			p.reset();
		}
		if (effects != null) {
			effects.reset();
		}
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float time) {
		Runnable draw = () -> draw(pose, collector, cam, time);
		if (effects != null) {
			effects.during(draw);
		} else {
			draw.run();
		}
	}

	private void draw(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float time) {
		Minecraft mc = Minecraft.getInstance();
		ItemStack held = stack.get();
		ItemScale scale = ModuleManager.get(ItemScale.class);
		pose.pushPose();
		pose.translate((float) -cam.x, (float) -cam.y, (float) -cam.z);
		if (scale.isEnabled()) {
			pose.translate(scale.sideways.floatValue(), scale.height.floatValue(), -scale.depth.floatValue());
		}
		// Vanilla's place for the right hand's item (FirstPersonHandsAndItemsRenderer's arm transform).
		pose.translate(0.56f, -0.52f, -0.72f);
		for (HandPreview p : parts) {
			p.animate(pose, collector, held, mode, time);
		}
		if (scale.isEnabled()) {
			float s = scale.scaleFor(InteractionHand.MAIN_HAND);
			pose.scale(s, s, s);
		}
		mc.getItemModelResolver().updateForTopItem(item, held, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, mc.level, null, 0);
		for (HandPreview p : parts) {
			p.dress(item);
		}
		item.submit(pose, collector, 0xF000F0, OverlayTexture.NO_OVERLAY, 0);
		for (HandPreview p : parts) {
			p.decorate(pose, collector, item);
		}
		if (effects != null) {
			effects.decorate(pose, collector, held, item, time);
		}
		pose.popPose();
	}
}
