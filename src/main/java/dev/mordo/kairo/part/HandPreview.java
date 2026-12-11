package dev.mordo.kairo.part;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemStack;

/**
 * A part's first-person hand animations in a menu preview, on the preview's own clock (so it never mixes with your
 * real swings). Made fresh for each preview through {@link PartHooks#HAND_PREVIEWS}.
 */
public interface HandPreview {
	/** What the hand does in the loop. */
	enum Mode {
		/** A swing now and then. */
		ATTACK,
		/** Mining without a break. */
		MINING,
		/** Inspecting the item now and then. */
		INSPECT
	}

	/**
	 * Right before the held item is drawn, in the hand's pose (x right, y up, −z forward): this moment's animation, with
	 * its trail and blade. {@code time} is seconds into the preview.
	 */
	void animate(PoseStack pose, SubmitNodeCollector collector, ItemStack stack, Mode mode, float time);

	/** On the item's render state before it's drawn (the shimmer). */
	default void dress(ItemStackRenderState item) {
	}

	/** After the item, in the same pose (the outline). */
	default void decorate(PoseStack pose, SubmitNodeCollector collector, ItemStackRenderState item) {
	}

	void reset();
}
