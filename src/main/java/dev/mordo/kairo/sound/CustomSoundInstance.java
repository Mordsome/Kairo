package dev.mordo.kairo.sound;

import dev.mordo.kairo.port.Sounds;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * Plays one of {@link SoundLibrary}'s sounds through the normal sound engine (volume sliders, 3D position,
 * device switching all work as usual). It resolves to itself instead of looking the id up in sounds.json.
 */
public final class CustomSoundInstance extends Sounds.OneFile {
	private CustomSoundInstance(String key, SoundSource source, float volume, float pitch) {
		super(SoundLibrary.location(key), source);
		this.volume = volume;
		this.pitch = pitch;
	}

	/** At a position in the world (replaces a world sound). */
	public static CustomSoundInstance at(String key, SoundInstance original, float volume, float pitch) {
		CustomSoundInstance s = new CustomSoundInstance(key, original.getSource(), volume, pitch);
		s.x = original.getX();
		s.y = original.getY();
		s.z = original.getZ();
		s.relative = original.isRelative();
		s.attenuation = original.getAttenuation();
		return s;
	}

	/** At a point in the world (a new sound, not a replaced one). */
	public static CustomSoundInstance world(String key, net.minecraft.world.phys.Vec3 at, float volume, float pitch) {
		CustomSoundInstance s = new CustomSoundInstance(key, SoundSource.PLAYERS, volume, pitch);
		s.x = at.x;
		s.y = at.y;
		s.z = at.z;
		return s;
	}

	/** Non-positional, for UI and previews. */
	public static CustomSoundInstance ui(String key, float volume, float pitch) {
		CustomSoundInstance s = new CustomSoundInstance(key, SoundSource.UI, volume, pitch);
		s.relative = true;
		s.attenuation = Attenuation.NONE;
		return s;
	}

	/** A song for a music emote: non-positional, looping, on the Jukebox/Note Blocks volume. */
	public static CustomSoundInstance song(String key, float volume) {
		CustomSoundInstance s = new CustomSoundInstance(key, SoundSource.RECORDS, volume, 1);
		s.relative = true;
		s.attenuation = Attenuation.NONE;
		s.looping = true;
		s.delay = 0;
		return s;
	}

	/** A vanilla sound event, non-positional (previewing "Vanilla" in a sound picker). */
	public static SoundInstance vanillaUi(Identifier event, float volume) {
		return Sounds.ui(SoundEvent.createVariableRangeEvent(event), 1, volume);
	}
}
