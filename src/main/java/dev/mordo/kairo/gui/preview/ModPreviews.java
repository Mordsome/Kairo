package dev.mordo.kairo.gui.preview;

import dev.mordo.kairo.core.Module;
import dev.mordo.kairo.part.HandPreview;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The 3D previews of mods (Mods page, mod settings), by module id. Kairo's own are listed here; editions and addons
 * add theirs with {@link #register}. A mod with none keeps its 2D preview (or none).
 */
public final class ModPreviews {
	private static final Map<String, Supplier<PreviewScene>> MAKERS = new HashMap<>();
	private static final Map<String, PreviewScene> MADE = new HashMap<>();

	static {
		register("block_outline", () -> new BlockScene(new OutlinePreview()));
		register("ore_outline", OreScene::new);
		register("item_scale", () -> new HandScene(() -> new ItemStack(Items.DIAMOND_SWORD), HandPreview.Mode.ATTACK, null));
		register("totem_pops", TotemScene::new);
		register("totem_changer", TotemScene::new);
	}

	private ModPreviews() {
	}

	/** Gives the mod {@code id} a 3D preview (replacing any it had). */
	public static void register(String id, Supplier<PreviewScene> scene) {
		MAKERS.put(id, scene);
		MADE.remove(id);
	}

	public static @Nullable PreviewScene scene(Module module) {
		Supplier<PreviewScene> maker = MAKERS.get(module.id());
		return maker == null ? null : MADE.computeIfAbsent(module.id(), id -> maker.get());
	}
}
