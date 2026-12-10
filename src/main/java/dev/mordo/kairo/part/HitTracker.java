package dev.mordo.kairo.part;

import dev.mordo.kairo.render.Visuals;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Notices your own hits and kills, for the parts that draw something for them (Combat Effects, Kairo Void). Only
 * watches your client: the target's hurt animation starting after your attack is a hit, and the target dying within
 * a few seconds of your last hit is a kill. Does nothing while no part listens.
 */
public final class HitTracker {
	/** What a part hears. Every method has an empty default. */
	public interface Listener {
		/** You attacked something living (the moment you click). */
		default void attack(LocalPlayer player, Entity target) {
		}

		/** Your target lost health (also its last health when it dies). */
		default void damage(LivingEntity target, float amount) {
		}

		/**
		 * Your hit landed (its hurt animation started). {@code centre} is the middle of its body, {@code towards} points
		 * from there to your eyes.
		 */
		default void hit(ClientLevel level, LivingEntity target, Vec3 feet, Vec3 centre, Vec3 towards, float height) {
		}

		/** Your hit landed as the target died, before its hurt animation could start (only the hit flash shows). */
		default void finalHit() {
		}

		/** Your last target died or vanished within 5 s of your last hit; {@code killed} if it was alive and hurt. */
		default void gone(ClientLevel level, Vec3 feet, float height, boolean killed) {
		}

		/** Every tick while in a world (for multi-tick effects); {@code level} is null outside one. */
		default void tick(Minecraft mc, ClientLevel level) {
		}
	}

	private static int targetId = -1;
	private static int pendingHit;
	private static int sinceHit;
	private static Vec3 lastPos = Vec3.ZERO;
	private static float lastHeight = 1.8f;
	private static float lastHealth = -1;

	private HitTracker() {
	}

	public static void init() {
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (!PartHooks.HITS.isEmpty() && level.isClientSide() && entity instanceof LivingEntity living
				&& player == Minecraft.getInstance().player) {
				for (Listener l : PartHooks.HITS) {
					l.attack(Minecraft.getInstance().player, entity);
				}
				if (entity.getId() != targetId) {
					lastHealth = living.getHealth();
				}
				targetId = entity.getId();
				pendingHit = 4;
				sinceHit = 0;
			}
			return InteractionResult.PASS;
		});
	}

	public static void tick(Minecraft mc) {
		if (PartHooks.HITS.isEmpty()) {
			return;
		}
		ClientLevel level = mc.level;
		for (Listener l : PartHooks.HITS) {
			l.tick(mc, level);
		}
		if (level == null) {
			targetId = -1;
			return;
		}
		if (targetId < 0) {
			return;
		}
		Entity entity = level.getEntity(targetId);
		sinceHit++;
		if (entity instanceof LivingEntity living && !living.isRemoved() && !living.isDeadOrDying()) {
			lastPos = living.position();
			lastHeight = living.getBbHeight();
			float health = living.getHealth();
			if (lastHealth >= 0 && health < lastHealth - 0.01f) {
				for (Listener l : PartHooks.HITS) {
					l.damage(living, lastHealth - health);
				}
			}
			lastHealth = health;
			if (pendingHit > 0 && Visuals.live()) {
				pendingHit--;
				if (living.hurtTime >= living.hurtDuration - 3 && living.hurtTime > 0) {
					pendingHit = 0;
					Vec3 centre = lastPos.add(0, lastHeight * 0.6, 0);
					Vec3 towards = mc.player != null ? mc.player.getEyePosition().subtract(centre).normalize() : Vec3.ZERO;
					for (Listener l : PartHooks.HITS) {
						l.hit(level, living, lastPos, centre, towards, lastHeight);
					}
				}
			}
			if (sinceHit > 100) {
				targetId = -1;
			}
			return;
		}
		// Gone or dying within 5 s of your last hit: that's a kill.
		if (entity instanceof LivingEntity dying && lastHealth > 0 && sinceHit <= 100) {
			if (pendingHit > 0) {
				for (Listener l : PartHooks.HITS) {
					l.finalHit();
				}
			}
			for (Listener l : PartHooks.HITS) {
				l.damage(dying, lastHealth);
			}
		}
		boolean killed = entity instanceof LivingEntity && lastHealth > 0 && sinceHit <= 100;
		lastHealth = -1;
		if (sinceHit <= 100) {
			for (Listener l : PartHooks.HITS) {
				l.gone(level, lastPos, lastHeight, killed);
			}
		}
		targetId = -1;
	}
}
