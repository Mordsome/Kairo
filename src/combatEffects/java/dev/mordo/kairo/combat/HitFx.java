package dev.mordo.kairo.combat;

import dev.mordo.kairo.core.GameVisuals;
import dev.mordo.kairo.core.GameVisuals.HitBurst;
import dev.mordo.kairo.core.GameVisuals.KillEffect;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.part.HitTracker;
import dev.mordo.kairo.render.Visuals;
import dev.mordo.kairo.render.WorldFx;
import dev.mordo.kairo.port.Sounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Hit particles, the hit flash and kill effects for what you hit. Only particles and sounds on your own client: a burst
 * when the target's hurt animation starts after your attack, and an effect where it dies within a few seconds of your
 * last hit ({@link HitTracker} notices both).
 */
public final class HitFx implements HitTracker.Listener {
	private static final RandomSource RANDOM = RandomSource.create();
	private static int lightningIds = -1_000_000;
	private static final List<Effect> RUNNING = new ArrayList<>();
	private static long hitStart;

	/** A multi-tick effect. */
	private interface Step {
		void run(ClientLevel level, int tick);
	}

	private record Effect(Step step, int length, int[] age) {
	}

	@Override
	public void tick(Minecraft mc, ClientLevel level) {
		if (level == null) {
			RUNNING.clear();
			return;
		}
		for (Iterator<Effect> it = RUNNING.iterator(); it.hasNext(); ) {
			Effect e = it.next();
			e.step().run(level, e.age()[0]);
			if (++e.age()[0] >= e.length()) {
				it.remove();
			}
		}
	}

	@Override
	public void damage(LivingEntity target, float amount) {
		DamageNumbers.add(target, amount);
	}

	@Override
	public void hit(ClientLevel level, LivingEntity target, Vec3 feet, Vec3 centre, Vec3 towards, float height) {
		flash();
		// On the side facing you, so the body doesn't hide the particles.
		GameVisuals v = GameVisuals.INSTANCE;
		burst(level, v.hitBurst.get(), centre.add(towards.scale(target.getBbWidth() * 0.75 + 0.15)), height, v.hitAmount.floatValue());
	}

	@Override
	public void finalHit() {
		flash();
	}

	@Override
	public void gone(ClientLevel level, Vec3 feet, float height, boolean killed) {
		GameVisuals v = GameVisuals.INSTANCE;
		if (v.killEffect.get() != KillEffect.NONE && Visuals.live()) {
			kill(level, v.killEffect.get(), feet, height);
		}
		if (killed) {
			packKill(feet.add(0, height * 0.5, 0));
		}
	}

	// ---- the hit flash ----

	private static void flash() {
		if (GameVisuals.INSTANCE.hitFlash.isOn() && Visuals.live()) {
			hitStart = System.nanoTime();
		}
	}

	/** The edge flash of your last hit, 0..1 (drawn by Kairo's screen effects). */
	static double hitFlash() {
		if (hitStart == 0) {
			return 0;
		}
		float t = (System.nanoTime() - hitStart) / 1e9f;
		return (t > 0.6f ? 0 : Math.exp(-t / 0.2f)) * (WorldFx.calm() ? 0.3f : 1);
	}

	// ---- hit bursts ----

	private static void burst(@org.jspecify.annotations.Nullable ClientLevel level, HitBurst style, Vec3 c, float height, float amount) {
		if (style == HitBurst.NONE) {
			return;
		}
		int n = Math.max(3, Math.round(14 * amount));
		float spread = Math.max(0.35f, height * 0.3f);
		for (int i = 0; i < n; i++) {
			double vx = RANDOM.nextGaussian() * 0.25;
			double vy = RANDOM.nextDouble() * 0.3 + 0.05;
			double vz = RANDOM.nextGaussian() * 0.25;
			double x = c.x + RANDOM.nextGaussian() * spread * 0.4;
			double y = c.y + RANDOM.nextGaussian() * spread * 0.4;
			double z = c.z + RANDOM.nextGaussian() * spread * 0.4;
			ParticleOptions p = switch (style) {
				case SPARKS -> i % 3 == 0 ? ParticleTypes.ELECTRIC_SPARK : accentDust(1.6f);
				case CRITS -> i % 3 == 0 ? ParticleTypes.ENCHANTED_HIT : ParticleTypes.CRIT;
				case MAGIC -> i % 2 == 0 ? ParticleTypes.ENCHANTED_HIT : ParticleTypes.WITCH;
				case HEARTS -> ParticleTypes.HEART;
				case STARS -> i % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.FIREWORK;
				case FLAMES -> ParticleTypes.FLAME;
				case SOUL -> ParticleTypes.SOUL_FIRE_FLAME;
				case BLOOD -> new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState());
				case NONE -> ParticleTypes.CRIT;
			};
			float speed = switch (style) {
				case HEARTS -> 0.2f;
				case STARS, FLAMES, SOUL -> 0.35f;
				default -> 1f;
			};
			dev.mordo.kairo.render.LightParticles.add(level, p, x, y, z, vx * speed, vy * speed, vz * speed);
		}
	}

	private static DustParticleOptions accentDust(float size) {
		return new DustParticleOptions(Theme.accent() & 0xFFFFFF, size);
	}

	// ---- kill effects ----

	private static void kill(ClientLevel level, KillEffect effect, Vec3 at, float height) {
		kill(level, effect, at, height, RUNNING);
	}

	/** {@code level} null: a menu preview (light particles in its own pool, no sound, a column of sparks for lightning). */
	private static void kill(@org.jspecify.annotations.Nullable ClientLevel level, KillEffect effect, Vec3 at, float height, List<Effect> running) {
		boolean sound = GameVisuals.INSTANCE.killSound.isOn();
		Vec3 mid = at.add(0, height * 0.5, 0);
		switch (effect) {
			case LIGHTNING -> {
				if (WorldFx.calm() || level == null) {
					// Fewer flashes: a column of sparks where the bolt would strike, without the sky flash.
					for (int i = 0; i < 40; i++) {
						dev.mordo.kairo.render.LightParticles.add(level, ParticleTypes.ELECTRIC_SPARK, at.x + RANDOM.nextGaussian() * 0.2, at.y + RANDOM.nextDouble() * 3, at.z + RANDOM.nextGaussian() * 0.2,
							0, 0.05, 0);
					}
					return;
				}
				LightningBolt bolt = new LightningBolt(net.minecraft.world.entity.EntityTypes.LIGHTNING_BOLT, level);
				bolt.setVisualOnly(true);
				bolt.setId(lightningIds--); // never clashes with the server's ids
				bolt.snapTo(at.x, at.y, at.z);
				level.addEntity(bolt);
			}
			case FIREWORK -> {
				for (int i = 0; i < 70; i++) {
					Vec3 d = randomDir().scale(0.25 + RANDOM.nextDouble() * 0.1);
					dev.mordo.kairo.render.LightParticles.add(level, i % 3 == 0 ? accentDust(1.4f) : ParticleTypes.FIREWORK, mid.x, mid.y + 0.4, mid.z, d.x, d.y, d.z);
				}
				play(level, mid, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, sound, 0.8f, 1.1f);
			}
			case SOUL -> {
				running.add(new Effect((lv, t) -> {
					for (int i = 0; i < 4; i++) {
						double a = RANDOM.nextDouble() * Math.PI * 2;
						double r = 0.3 + RANDOM.nextDouble() * 0.3;
						dev.mordo.kairo.render.LightParticles.add(lv, i % 2 == 0 ? ParticleTypes.SOUL : ParticleTypes.SCULK_SOUL,
							at.x + Math.cos(a) * r, at.y + t * 0.08, at.z + Math.sin(a) * r, 0, 0.06, 0);
					}
				}, 24, new int[1]));
				play(level, mid, SoundEvents.SOUL_ESCAPE.value(), sound, 1f, 0.9f);
			}
			case EXPLOSION -> {
				dev.mordo.kairo.render.LightParticles.add(level, ParticleTypes.EXPLOSION, mid.x, mid.y, mid.z, 0, 0, 0);
				for (int i = 0; i < 30; i++) {
					Vec3 d = randomDir().scale(0.15);
					dev.mordo.kairo.render.LightParticles.add(level, i % 2 == 0 ? ParticleTypes.POOF : ParticleTypes.CLOUD, mid.x, mid.y, mid.z, d.x, d.y, d.z);
				}
				play(level, mid, SoundEvents.GENERIC_EXPLODE.value(), sound, 0.35f, 1.4f);
			}
			case TOTEM -> {
				for (int i = 0; i < 60; i++) {
					Vec3 d = randomDir().scale(0.4);
					dev.mordo.kairo.render.LightParticles.add(level, ParticleTypes.TOTEM_OF_UNDYING, mid.x, mid.y, mid.z, d.x, d.y + 0.25, d.z);
				}
				play(level, mid, SoundEvents.TOTEM_USE, sound, 0.35f, 1.3f);
			}
			case HEARTS -> {
				running.add(new Effect((lv, t) -> {
					if (t % 2 == 0) {
						dev.mordo.kairo.render.LightParticles.add(lv, ParticleTypes.HEART, at.x + RANDOM.nextGaussian() * 0.4, at.y + height + t * 0.05, at.z + RANDOM.nextGaussian() * 0.4, 0, 0.1, 0);
					}
				}, 20, new int[1]));
				play(level, mid, SoundEvents.AMETHYST_BLOCK_CHIME, sound, 1f, 1.4f);
			}
			case BLOOD -> {
				var blood = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState());
				for (int i = 0; i < 80; i++) {
					Vec3 d = randomDir().scale(0.3);
					dev.mordo.kairo.render.LightParticles.add(level, blood, mid.x, mid.y, mid.z, d.x, Math.abs(d.y) + 0.1, d.z);
				}
				play(level, mid, Sounds.game("block.honey_block.break"), sound, 1f, 0.7f);
			}
			case VORTEX -> {
				running.add(new Effect((lv, t) -> {
					for (int arm = 0; arm < 3; arm++) {
						double a = t * 0.45 + arm * Math.PI * 2 / 3;
						double r = 1.1 - t * 0.03;
						dev.mordo.kairo.render.LightParticles.add(lv, arm == 0 ? accentDust(1.2f) : ParticleTypes.END_ROD,
							at.x + Math.cos(a) * r, at.y + t * 0.09, at.z + Math.sin(a) * r, 0, 0.01, 0);
					}
				}, 34, new int[1]));
				play(level, mid, SoundEvents.ENDER_EYE_DEATH, sound, 1f, 0.8f);
			}
			case SHATTER -> {
				// Breaks apart into little cubes in your colour that tumble to the ground.
				var shard = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState());
				for (int i = 0; i < 70; i++) {
					Vec3 d = randomDir().scale(0.18 + RANDOM.nextDouble() * 0.2);
					double x = at.x + RANDOM.nextGaussian() * 0.25;
					double y = at.y + RANDOM.nextDouble() * height;
					double z = at.z + RANDOM.nextGaussian() * 0.25;
					dev.mordo.kairo.render.LightParticles.add(level, i % 3 == 0 ? shard : accentDust(1.5f + RANDOM.nextFloat()), x, y, z, d.x, Math.abs(d.y) * 0.6 + 0.05, d.z);
				}
				play(level, mid, Sounds.game("block.glass.break"), sound, 0.7f, 1.3f);
			}
			case IMPLODE -> {
				// Everything is pulled into one point, then it bursts out with a ripple.
				running.add(new Effect((lv, t) -> {
					if (t < 12) {
						double r = 1.8 * (1 - t / 12.0) + 0.1;
						for (int i = 0; i < 10; i++) {
							Vec3 d = randomDir();
							dev.mordo.kairo.render.LightParticles.add(lv, i % 2 == 0 ? ParticleTypes.REVERSE_PORTAL : accentDust(1.3f), mid.x + d.x * r, mid.y + d.y * r, mid.z + d.z * r,
								-d.x * 0.12, -d.y * 0.12, -d.z * 0.12);
						}
					} else if (t == 12) {
						for (int i = 0; i < 50; i++) {
							Vec3 d = randomDir().scale(0.35);
							dev.mordo.kairo.render.LightParticles.add(lv, i % 3 == 0 ? ParticleTypes.END_ROD : accentDust(1.8f), mid.x, mid.y, mid.z, d.x, d.y, d.z);
						}
						dev.mordo.kairo.part.PartHooks.style.lightBurst(mid);
						play(lv, mid, SoundEvents.BEACON_DEACTIVATE, sound, 0.9f, 1.6f);
					}
				}, 14, new int[1]));
				play(level, mid, SoundEvents.ENDER_EYE_DEATH, sound, 0.8f, 0.6f);
			}
			case ASCEND -> {
				// A column of light rises from where it fell.
				running.add(new Effect((lv, t) -> {
					// A spiral of light climbing round where it stood, with sparks streaming up the middle.
					for (int i = 0; i < 6; i++) {
						double a = t * 0.5 + i * Math.PI / 3;
						double r = 0.55 - t * 0.012;
						double y = at.y + t * 0.12 + i * 0.05;
						dev.mordo.kairo.render.LightParticles.add(lv, i % 2 == 0 ? ParticleTypes.END_ROD : accentDust(1.6f), at.x + Math.cos(a) * r, y, at.z + Math.sin(a) * r, 0, 0.08, 0);
					}
					dev.mordo.kairo.render.LightParticles.add(lv, ParticleTypes.FIREWORK, at.x + RANDOM.nextGaussian() * 0.1, at.y + 0.2, at.z + RANDOM.nextGaussian() * 0.1, 0, 0.35, 0);
				}, 30, new int[1]));
				play(level, mid, SoundEvents.BEACON_ACTIVATE, sound, 0.7f, 1.4f);
			}
			case NONE -> {
			}
		}
	}

	/** Hit bursts and kill effects for a menu preview, with no level: see {@link dev.mordo.kairo.part.PartHooks#HIT_PREVIEWS}. */
	static final class Preview implements dev.mordo.kairo.part.HitPreview {
		private final List<Effect> running = new ArrayList<>();

		@Override
		public void hit(Vec3 at, float height, boolean crit) {
			GameVisuals v = GameVisuals.INSTANCE;
			burst(null, v.hitBurst.get(), at, height, v.hitAmount.floatValue() * (crit ? 1.4f : 1));
		}

		@Override
		public void kill(Vec3 feet, float height) {
			KillEffect effect = GameVisuals.INSTANCE.killEffect.get();
			if (effect != KillEffect.NONE) {
				HitFx.kill(null, effect, feet, height, running);
			}
		}

		@Override
		public void tick() {
			for (Iterator<Effect> it = running.iterator(); it.hasNext(); ) {
				Effect e = it.next();
				e.step().run(null, e.age()[0]);
				if (++e.age()[0] >= e.length()) {
					it.remove();
				}
			}
		}

		@Override
		public void reset() {
			running.clear();
		}
	}

	private static Vec3 randomDir() {
		Vec3 v = new Vec3(RANDOM.nextGaussian(), RANDOM.nextGaussian(), RANDOM.nextGaussian());
		return v.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : v.normalize();
	}

	private static void play(@org.jspecify.annotations.Nullable ClientLevel level, Vec3 at, SoundEvent sound, boolean on, float volume, float pitch) {
		if (!on || level == null) {
			return;
		}
		// A sound pack (Hit Sounds) has its own kill sound: that plays once, instead of the effect's own.
		if (dev.mordo.kairo.mods.HitSounds.packKillKey() != null) {
			return;
		}
		level.playLocalSound(at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch, false);
	}

	/** The kill sound of the chosen sound pack, if any. */
	private static void packKill(Vec3 at) {
		String key = dev.mordo.kairo.mods.HitSounds.packKillKey();
		if (key != null) {
			Minecraft.getInstance().getSoundManager().play(dev.mordo.kairo.sound.CustomSoundInstance.world(key, at,
				dev.mordo.kairo.mods.HitSounds.packVolume(), 1));
		}
	}
}
