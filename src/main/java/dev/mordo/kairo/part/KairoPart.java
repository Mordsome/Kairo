package dev.mordo.kairo.part;

/**
 * A part of Kairo that lives in its own source set (since 0.5.0): Kairo Void's visuals, Animations, Combat Effects
 * and Music. Kairo Void carries the first three built in; plain Kairo gets Animations, Combat Effects and Music (and
 * Kairo Void gets Music) as addon jars from the Kairo Launcher.
 *
 * <p>Not one of the addon sockets: a part uses Kairo's internals and its own mixins, so it only works with the exact
 * Kairo build it was made with. Its {@code fabric.mod.json} names this under the {@code kairo:part} entrypoint and
 * says which build that is:
 * <pre>
 * "entrypoints": { "kairo:part": ["dev.mordo.kairo.music.MusicPart"] },
 * "custom": { "kairo:part": { "id": "music", "kairo": "0.5.0" } }
 * </pre>
 * {@link Parts} starts it once while Kairo starts, after Kairo's own mods are registered and before addons and the
 * settings load. Shared code never names a class of a part; a part plugs into {@link PartHooks} and
 * {@link EditionStyle} instead.
 */
@FunctionalInterface
public interface KairoPart {
	void start();
}
