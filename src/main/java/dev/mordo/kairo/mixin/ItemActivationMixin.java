package dev.mordo.kairo.mixin;

import dev.mordo.kairo.core.ModuleManager;
import dev.mordo.kairo.mods.TotemPops;
import net.minecraft.client.player.ItemActivation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Totem Pops: a shorter pop animation timer (the renderer plays the curve faster to match). */
@Mixin(ItemActivation.class)
abstract class ItemActivationMixin {
	@ModifyConstant(method = "activate", constant = @Constant(intValue = 40))
	private int kairo$popLength(int ticks) {
		return Math.max(1, Math.round(ticks * ModuleManager.get(TotemPops.class).duration()));
	}

}
