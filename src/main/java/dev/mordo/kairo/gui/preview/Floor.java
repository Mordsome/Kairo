package dev.mordo.kairo.gui.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/** Blocks for a preview scene, drawn as items (there's no level to place them in). */
final class Floor {
	private final ItemStackRenderState item = new ItemStackRenderState();

	/** A block with its lower corner at (x, y, z). */
	void block(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, Block block, double x, double y, double z) {
		Minecraft mc = Minecraft.getInstance();
		mc.getItemModelResolver().updateForTopItem(item, new ItemStack(block), ItemDisplayContext.NONE, mc.level, null, 0);
		pose.pushPose();
		pose.translate((float) (x + 0.5 - cam.x), (float) (y + 0.5 - cam.y), (float) (z + 0.5 - cam.z));
		item.submit(pose, collector, 0xF000F0, OverlayTexture.NO_OVERLAY, 0);
		pose.popPose();
	}

	/** A floor from (x0, z0) to (x1, z1) inclusive, its top at y = 0. */
	void floor(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, Block block, int x0, int z0, int x1, int z1) {
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				block(pose, collector, cam, block, x, -1, z);
			}
		}
	}
}
