package dev.mordo.kairo.port;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.valueproviders.ConstantFloat;

/** Sounds of Kairo's own files and of the interface. */
public final class Sounds {
	private Sounds() {
	}

	/** A sound of the interface: from nowhere in particular, on the UI volume. */
	public static SimpleSoundInstance ui(SoundEvent event, float pitch, float volume) {
		return SimpleSoundInstance.forUI(Holder.direct(event), pitch, volume);
	}

	/** One of the game's sounds by name, for those without a constant in every version. */
	public static SoundEvent game(String name) {
		return SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(name));
	}

	/** Plays one file without looking its name up in sounds.json. */
	public abstract static class OneFile extends AbstractSoundInstance {
		protected OneFile(Identifier id, SoundSource source) {
			super(id, source, SoundInstance.createUnseededRandom());
		}

		@Override
		public boolean resolveAndSelectSound(SoundManager manager) {
			if (soundEvent == null) {
				soundEvent = new WeighedSoundEvents(null);
				sound = new Sound(identifier, ConstantFloat.of(1), ConstantFloat.of(1), 1, Sound.Type.FILE, false, false, 16);
				soundEvent.addSound(sound);
			}
			return true;
		}
	}
}
