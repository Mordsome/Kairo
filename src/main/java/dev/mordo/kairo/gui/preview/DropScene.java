package dev.mordo.kairo.gui.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.mordo.kairo.render.ItemPhysics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Items dropped onto a floor, tumbling as they fall and lying where they land (Item physics, rare item glow). */
public final class DropScene implements PreviewScene {
	private static final float LOOP = 3.2f;
	private static final float FALL = 0.55f;
	private static ItemStack[] items;

	/** Made on first use: Minecraft can't make items before the first world. */
	private static ItemStack[] items() {
		if (items == null) {
			items = new ItemStack[]{new ItemStack(Items.DIAMOND_SWORD), new ItemStack(Items.TOTEM_OF_UNDYING),
		new ItemStack(Items.GOLDEN_APPLE)};
		}
		return items;
	}

	private final PreviewShow show;
	private final Floor floor = new Floor();

	public DropScene(PreviewShow show) {
		this.show = show;
	}

	@Override
	public Vec3 target() {
		return new Vec3(0.5, 0.45, 0.5);
	}

	@Override
	public float span() {
		return 3.6f;
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float time) {
		floor.floor(pose, collector, cam, Blocks.GRASS_BLOCK, -1, -1, 2, 2);
		float k = time % LOOP;
		Minecraft mc = Minecraft.getInstance();
		show.during(() -> {
			for (int i = 0; i < items().length; i++) {
				float start = i * 0.35f;
				float t = k - start;
				if (t < 0) {
					continue;
				}
				float u = Math.min(1, t / FALL);
				double x = -0.2 + i * 0.75;
				double z = 0.3 + (i % 2) * 0.5;
				double y = 1.7 * (1 - u * u);
				ItemEntityRenderState state = new ItemEntityRenderState();
				state.entityType = EntityTypes.ITEM;
				state.lightCoords = 0xF000F0;
				state.ageInTicks = (time - start) * 20;
				state.bobOffset = i * 1.7f;
				state.count = 1;
				state.seed = i;
				mc.getItemModelResolver().updateForTopItem(state.item, items()[i], ItemDisplayContext.GROUND, mc.level, null, i);
				int rarity = switch (items()[i].getRarity()) {
					case UNCOMMON -> 0xFFFFFF55;
					case RARE -> 0xFF55FFFF;
					case EPIC -> 0xFFFF55FF;
					default -> 0;
				};
				((ItemPhysics.State) state).kairo$setPhysics(u >= 1, rarity);
				try {
					mc.getEntityRenderDispatcher().submit(state, new CameraRenderState(), x - cam.x, y - cam.y, z - cam.z, pose, collector);
				} catch (RuntimeException ignored) {
					// Nothing to draw this frame.
				}
			}
		});
	}
}
