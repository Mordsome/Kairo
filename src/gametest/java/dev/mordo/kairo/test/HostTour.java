package dev.mordo.kairo.test;

import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.core.ClientSettings;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.MinecraftServer;

/**
 * A server for a second game to join (run with build/tour-host): opens a test world to this network on port 25599 and
 * waits up to four minutes for someone to join and stay ten seconds. Start the other game with
 * {@code --quickPlayMultiplayer localhost:25599}. Logs CHECK host.
 */
final class HostTour {
	static final int PORT = 25599;

	void run(ClientGameTestContext ctx) {
		ctx.getInput().resizeWindow(1280, 720);
		ctx.waitFor(mc -> mc.gui.overlay() == null);
		ctx.runOnClient(mc -> {
			ClientSettings.INSTANCE.onboarded.set(true);
			mc.options.pauseOnLostFocus = false;
			mc.gui.setScreen(new TitleScreen());
		});
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			boolean open = ctx.computeOnClient(mc -> {
				var server = mc.getSingleplayerServer();
				server.setUsesAuthentication(false); // test games have no Microsoft account
				return server.publishServer(MinecraftServer.MultiplayerScope.LAN, true, PORT);
			});
			Kairo.LOGGER.info("CHECK host: open on {} {}", PORT, open);
			int stayed = 0;
			for (int waited = 0; waited < 240 && stayed < 10; waited++) {
				ctx.waitTicks(20);
				int players = ctx.computeOnClient(mc -> mc.getSingleplayerServer().getPlayerCount());
				if (players > 1 && stayed++ == 0) {
					Kairo.LOGGER.info("CHECK host: a player joined after {} s", waited);
				}
				if (stayed == 4) {
					world.getServer().runCommand("execute at @a run summon tnt ~3 ~ ~3");
					world.getServer().runCommand("say hello from the host");
				}
			}
			ctx.takeScreenshot("host_guest");
			Kairo.LOGGER.info("CHECK host: joined and stayed {}", stayed >= 10);
		}
	}
}
