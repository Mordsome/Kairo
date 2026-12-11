package dev.mordo.kairo.mixin;

import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Where Minecraft's own first screen would go next, so Kairo's first start can carry on from there. */
@Mixin(AccessibilityOnboardingScreen.class)
public interface AccessibilityOnboardingAccessor {
	@Accessor("onClose")
	Runnable kairo$onClose();
}
