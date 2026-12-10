package dev.mordo.kairo.part;

import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.core.ClientInfo;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Starts the parts of Kairo that were found (see {@link KairoPart}). A part made for another Kairo build is skipped
 * (its mixins don't apply either, see each part's mixin plugin), and one toast asks to update it. Nothing here can
 * stop the game from starting.
 */
public final class Parts {
	public static final String ENTRYPOINT = "kairo:part";

	/** A part that was started: for the About page and the log. */
	public record Loaded(String id, String name, String version, boolean builtIn) {
	}

	private static final List<Loaded> LOADED = new ArrayList<>();
	private static final Set<String> IDS = new LinkedHashSet<>();
	private static final Set<String> OUTDATED = new LinkedHashSet<>();
	private static boolean noticeShown;

	private Parts() {
	}

	/** Called once while Kairo starts: after its own mods are registered, before addons and the settings load. */
	public static void load() {
		for (EntrypointContainer<KairoPart> container : FabricLoader.getInstance().getEntrypointContainers(ENTRYPOINT, KairoPart.class)) {
			ModMetadata meta = container.getProvider().getMetadata();
			String id = partId(meta);
			try {
				String madeFor = madeFor(meta);
				if (!ClientInfo.VERSION.equals(madeFor) && !ClientInfo.VERSION.equals("dev")) {
					Kairo.LOGGER.warn("{} {} was made for Kairo {}, this is {}: skipped (update it in the Kairo Launcher)",
						meta.getName(), meta.getVersion().getFriendlyString(), madeFor, ClientInfo.VERSION);
					OUTDATED.add(meta.getName());
					continue;
				}
				if (!IDS.add(id)) {
					continue; // the same part twice (built in and an addon jar): Fabric keeps one, so this never happens
				}
				container.getEntrypoint().start();
				boolean builtIn = container.getProvider().getContainingMod().isPresent();
				LOADED.add(new Loaded(id, meta.getName(), meta.getVersion().getFriendlyString(), builtIn));
				Kairo.LOGGER.info("Part loaded: {} {}{}", meta.getName(), meta.getVersion().getFriendlyString(), builtIn ? " (built in)" : "");
			} catch (Throwable t) {
				IDS.remove(id);
				Kairo.LOGGER.error("Part {} failed to start and was skipped", meta.getName(), t);
			}
		}
	}

	/** True when this part's code is loaded ("void", "animations", "combat-effects", "music"). */
	public static boolean has(String id) {
		return IDS.contains(id);
	}

	public static List<Loaded> loaded() {
		return Collections.unmodifiableList(LOADED);
	}

	/** An old addon (for example the 1.0.0 Animations, which only unlocked settings) that needs an update. */
	public static void outdated(String name) {
		OUTDATED.add(name);
	}

	/** Once per start, on a main menu: which addons need an update. */
	public static void noticeOnce() {
		if (noticeShown || OUTDATED.isEmpty()) {
			return;
		}
		noticeShown = true;
		String names = String.join(", ", OUTDATED);
		SystemToast.add(Minecraft.getInstance().gui.toastManager(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
			Component.literal(OUTDATED.size() == 1 ? names + " needs an update" : "Some addons need an update"),
			Component.literal((OUTDATED.size() == 1 ? "Update it" : "Update " + names) + " in the Kairo Launcher (Addons)"));
	}

	private static String partId(ModMetadata meta) {
		CustomValue custom = meta.getCustomValue(ENTRYPOINT);
		if (custom != null && custom.getType() == CustomValue.CvType.OBJECT && custom.getAsObject().containsKey("id")) {
			return custom.getAsObject().get("id").getAsString();
		}
		return meta.getId();
	}

	private static String madeFor(ModMetadata meta) {
		CustomValue custom = meta.getCustomValue(ENTRYPOINT);
		if (custom != null && custom.getType() == CustomValue.CvType.OBJECT && custom.getAsObject().containsKey("kairo")) {
			return custom.getAsObject().get("kairo").getAsString();
		}
		return "?";
	}
}
