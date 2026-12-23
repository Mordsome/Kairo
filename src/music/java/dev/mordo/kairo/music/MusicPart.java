package dev.mordo.kairo.music;

import dev.mordo.kairo.api.AddonRegistrar;
import dev.mordo.kairo.api.KairoAddon;
import dev.mordo.kairo.core.ModuleManager;
import dev.mordo.kairo.cosmetics.Emotes;
import dev.mordo.kairo.part.KairoPart;
import dev.mordo.kairo.part.PartHooks;

/**
 * Music: Now Playing, the Music Visualiser, the music emotes and the small helper that reads what's playing. An addon
 * in both editions. Without it none of these show anywhere and the helper never starts; the settings are kept.
 */
public final class MusicPart implements KairoPart, KairoAddon {
	@Override
	public void start() {
		ModuleManager.register(new NowPlayingHud());
		ModuleManager.register(new VisualizerHud());
		Emotes.music = new MusicEmotes();
		PartHooks.TICK.add(mc -> MediaHelper.tick());
		PartHooks.musicLevels = MediaHelper::levels;
		PartHooks.STOPPING.add(MediaHelper::stop);
	}

	/** Listed as an addon only; {@link #start} does the work (an older Kairo ignores this part). */
	@Override
	public void register(AddonRegistrar kairo) {
	}
}
