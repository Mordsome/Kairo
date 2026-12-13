package dev.mordo.kairo.render;

import dev.mordo.kairo.core.VoidSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.phys.Vec3;

/** Mace slam: notices your own smash attacks (a mace hit after a fall) and draws them once the hit counts. */
public final class MaceSlam {
	private static double fall;
	private static long swungAt;
	private static int target = -1;

	private MaceSlam() {
	}

	public static void attack(LocalPlayer player, Entity on) {
		target = -1;
		if (Visuals.on() && VoidSettings.INSTANCE.maceSlam.isOn() && player.getMainHandItem().is(Items.MACE) && MaceItem.canSmashAttack(player)) {
			fall = player.fallDistance;
			swungAt = System.nanoTime();
			target = on.getId();
		}
	}

	/** The hit landed (or killed): the ground under it breaks. */
	public static void landed(Vec3 feet) {
		Minecraft mc = Minecraft.getInstance();
		if (target < 0 || mc.level == null || (System.nanoTime() - swungAt) / 1e9 > 1) {
			return;
		}
		target = -1;
		VoidActionFx.WORLD.events.slam(feet, fall, EventLights.worldGround(mc.level, feet.y));
	}

	/** Try it: one in front of you, after a fall of eight blocks. */
	public static void sample() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && mc.level != null) {
			Vec3 at = mc.player.position().add(Vec3.directionFromRotation(0, mc.player.getYRot()).scale(3.5));
			VoidActionFx.WORLD.events.slam(at, 8, EventLights.worldGround(mc.level, at.y));
		}
	}
}
