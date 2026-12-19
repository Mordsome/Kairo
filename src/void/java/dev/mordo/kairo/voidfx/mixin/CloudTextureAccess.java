package dev.mordo.kairo.voidfx.mixin;

import net.minecraft.client.renderer.CloudRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The sky preview's own cloud renderer borrows the game's cloud texture (it is only loaded with the resources). */
@Mixin(CloudRenderer.class)
public interface CloudTextureAccess {
	@Accessor("texture")
	CloudRenderer.TextureData kairo$texture();

	@Accessor("texture")
	void kairo$setTexture(CloudRenderer.TextureData texture);
}
