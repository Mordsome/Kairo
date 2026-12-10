package dev.mordo.kairo.animations.mixin;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.CustomValue;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Applies this part's mixins only with the Kairo build it was made with ({@code custom.kairo:part.kairo} in its
 * fabric.mod.json). With any other Kairo nothing applies, Kairo skips the part and asks for an update: a part never
 * stops the game from starting. Uses nothing but Fabric Loader, so it works with every Kairo version.
 */
public final class PartGate implements IMixinConfigPlugin {
	private static final String MOD_ID = "kairo-addon-animations";
	private boolean apply;

	@Override
	public void onLoad(String mixinPackage) {
		Optional<ModContainer> own = FabricLoader.getInstance().getModContainer(MOD_ID);
		Optional<ModContainer> kairo = FabricLoader.getInstance().getModContainer("kairo");
		String madeFor = "";
		if (own.isPresent()) {
			CustomValue custom = own.get().getMetadata().getCustomValue("kairo:part");
			if (custom != null && custom.getType() == CustomValue.CvType.OBJECT && custom.getAsObject().containsKey("kairo")) {
				madeFor = custom.getAsObject().get("kairo").getAsString();
			}
		}
		String running = kairo.map(k -> k.getMetadata().getVersion().getFriendlyString()).orElse("none");
		apply = madeFor.equals(running);
		if (!apply) {
			LoggerFactory.getLogger("Kairo").warn("{} was made for Kairo {}, this is Kairo {}: its mixins stay off", MOD_ID, madeFor, running);
		}
	}

	@Override
	public String getRefMapperConfig() {
		return null;
	}

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		return apply;
	}

	@Override
	public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
	}

	@Override
	public List<String> getMixins() {
		return null;
	}

	@Override
	public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}

	@Override
	public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}
}
