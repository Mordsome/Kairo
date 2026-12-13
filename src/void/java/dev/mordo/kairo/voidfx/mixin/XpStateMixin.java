package dev.mordo.kairo.voidfx.mixin;

import dev.mordo.kairo.render.XpMotionState;
import net.minecraft.client.renderer.entity.state.ExperienceOrbRenderState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** XP glow: an orb's movement, for its trail. */
@Mixin(ExperienceOrbRenderState.class)
abstract class XpStateMixin implements XpMotionState {
	@Unique
	private Vec3 kairo$motion = Vec3.ZERO;

	@Override
	public Vec3 kairo$motion() {
		return kairo$motion;
	}

	@Override
	public void kairo$setMotion(Vec3 motion) {
		kairo$motion = motion;
	}
}
