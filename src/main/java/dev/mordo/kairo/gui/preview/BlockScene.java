package dev.mordo.kairo.gui.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A block on a small floor that breaks and is placed again, over and over: for Block shatter, Place pulse, Block
 * overlay, Block Outline and Ore Outline. What happens to the block goes to an {@link Effects}, which draws with the
 * same code the world uses.
 */
public final class BlockScene implements PreviewScene {
	/** Breaks at 1.2 s, comes back at 2.1 s, starts again at 3.4 s. */
	private static final float BREAK = 1.2f;
	private static final float PLACE = 2.1f;
	private static final float LOOP = 3.4f;
	/** The block in the middle, its bottom corner at (0, 0, 0). */
	public static final AABB BOX = new AABB(0, 0, 0, 1, 1, 1);

	/** What reacts to the block: drawn after the blocks, positions relative to the camera. */
	public interface Effects {
		void broke(AABB box, BlockState state, int color);

		void placed(AABB box, BlockState state);

		/** {@code present}: the block is there now. */
		void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float time, boolean present);

		void reset();
	}

	private final BlockState block;
	private final BlockState floor;
	private final @Nullable Effects effects;
	private final ItemStackRenderState blockItem = new ItemStackRenderState();
	private final ItemStackRenderState floorItem = new ItemStackRenderState();
	private int loop = -1;
	private boolean broken;

	public BlockScene(Block block, Block floor, @Nullable Effects effects) {
		this.block = block.defaultBlockState();
		this.floor = floor.defaultBlockState();
		this.effects = effects;
	}

	public BlockScene(@Nullable Effects effects) {
		this(Blocks.AMETHYST_BLOCK, Blocks.POLISHED_DEEPSLATE, effects);
	}

	public BlockState block() {
		return block;
	}

	@Override
	public Vec3 target() {
		return new Vec3(0.5, 0.05, 0.5);
	}

	@Override
	public float span() {
		return 3.5f;
	}

	@Override
	public void reset() {
		loop = -1;
		broken = false;
		if (effects != null) {
			effects.reset();
		}
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float time) {
		int n = (int) (time / LOOP);
		float t = time - n * LOOP;
		if (n != loop) {
			loop = n;
			broken = false;
		}
		boolean gone = t >= BREAK && t < PLACE;
		if (gone && !broken) {
			broken = true;
			if (effects != null) {
				effects.broke(BOX, block, dev.mordo.kairo.render.Colors.lerp(0xFF000000 | block.getMapColor(
					net.minecraft.world.level.EmptyBlockGetter.INSTANCE, net.minecraft.core.BlockPos.ZERO).col, 0xFFFFFFFF, 0.3f));
			}
		}
		if (!gone && broken && t >= PLACE) {
			broken = false;
			if (effects != null) {
				effects.placed(BOX, block);
			}
		}
		Minecraft mc = Minecraft.getInstance();
		mc.getItemModelResolver().updateForTopItem(floorItem, new ItemStack(floor.getBlock()), ItemDisplayContext.NONE, mc.level, null, 0);
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				put(pose, collector, floorItem, cam, x, -1, z);
			}
		}
		if (!gone) {
			mc.getItemModelResolver().updateForTopItem(blockItem, new ItemStack(block.getBlock()), ItemDisplayContext.NONE, mc.level, null, 0);
			put(pose, collector, blockItem, cam, 0, 0, 0);
		}
		if (effects != null) {
			effects.submit(pose, collector, cam, time, !gone);
		}
	}

	private static void put(PoseStack pose, SubmitNodeCollector collector, ItemStackRenderState item, Vec3 cam, int x, int y, int z) {
		pose.pushPose();
		pose.translate((float) (x + 0.5 - cam.x), (float) (y + 0.5 - cam.y), (float) (z + 0.5 - cam.z));
		item.submit(pose, collector, 0xF000F0, OverlayTexture.NO_OVERLAY, 0);
		pose.popPose();
	}
}
