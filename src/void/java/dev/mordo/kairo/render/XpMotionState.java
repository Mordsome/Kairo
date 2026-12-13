package dev.mordo.kairo.render;

import net.minecraft.world.phys.Vec3;

/** On an experience orb's render state: how it moved this tick (for its trail). */
public interface XpMotionState {
	Vec3 kairo$motion();

	void kairo$setMotion(Vec3 motion);
}
