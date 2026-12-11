package dev.mordo.kairo.gui.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.mordo.kairo.core.ModuleManager;
import dev.mordo.kairo.mods.OreOutline;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A patch of stone with ores in it, each outlined by Ore Outline's own code (Ores: All or Valuable shows the difference). */
public final class OreScene implements PreviewScene {
	private static final Block[][] PATCH = {
		{Blocks.STONE, Blocks.DIAMOND_ORE, Blocks.STONE, Blocks.IRON_ORE},
		{Blocks.GOLD_ORE, Blocks.STONE, Blocks.REDSTONE_ORE, Blocks.STONE},
		{Blocks.STONE, Blocks.COAL_ORE, Blocks.STONE, Blocks.EMERALD_ORE},
	};

	private final Floor floor = new Floor();

	@Override
	public Vec3 target() {
		return new Vec3(2, 0.1, 1.5);
	}

	@Override
	public float span() {
		return 6.4f;
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float time) {
		OreOutline mod = ModuleManager.get(OreOutline.class);
		for (int z = 0; z < PATCH.length; z++) {
			for (int x = 0; x < PATCH[z].length; x++) {
				Block block = PATCH[z][x];
				// Ores stand a block up, so their sides show.
				int y = block == Blocks.STONE ? -1 : 0;
				floor.block(pose, collector, cam, block, x, y, z);
				if (y == 0) {
					floor.block(pose, collector, cam, Blocks.STONE, x, -1, z);
				}
				int color = mod.colorOf(block.defaultBlockState());
				if (color != 0) {
					pose.pushPose();
					pose.translate((float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z));
					mod.submitOre(pose, collector, color);
					pose.popPose();
				}
			}
		}
	}
}
