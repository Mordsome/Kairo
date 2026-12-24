package dev.mordo.kairo.test;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.Edition;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.CreditsAndAttributionScreen;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.WorldOptionsScreen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.friends.FriendsOverlayScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.ChatOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OnlineOptionsScreen;
import net.minecraft.client.gui.screens.options.SkinCustomizationScreen;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.gui.screens.social.SocialInteractionsScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Minecraft's own screens in Kairo's look (run with build/tour-screens, on each Minecraft version): every container
 * type, the creative tabs, the recipe book, options, friends and social. Logs CHECK screens, and which ones failed.
 */
final class GameScreensTour {
	private ClientGameTestContext ctx;
	private int opened;
	private int failed;

	void run(ClientGameTestContext context) {
		ctx = context;
		var input = ctx.getInput();
		input.resizeWindow(1280, 720);
		ctx.waitFor(mc -> mc.gui.overlay() == null);
		ctx.runOnClient(mc -> {
			ClientSettings.INSTANCE.onboarded.set(true);
			mc.options.pauseOnLostFocus = false;
		});
		open("menu_create_world", mc -> {
			CreateWorldScreen.openFresh(mc, () -> { });
			return null;
		}, 30);
		open("menu_friends", mc -> friends(mc, new TitleScreen()), 20);
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runCommand("item replace entity @a hotbar.0 with diamond_sword");
			world.getServer().runCommand("item replace entity @a hotbar.1 with crafting_table 12");
			world.getServer().runCommand("item replace entity @a inventory.4 with oak_planks 64");
			world.getServer().runCommand("recipe give @a *");
			world.getConnection().waitForChunksRender();
			ctx.waitTicks(20);

			for (var type : BuiltInRegistries.MENU) {
				String name = "box_" + BuiltInRegistries.MENU.getKey(type).getPath();
				open(name, mc -> {
					MenuScreens.create(type, mc, 77, Component.literal(name.substring(4)));
					return null;
				}, 4);
			}

			input.setCursorPos(5, 5);
			int gui = ctx.computeOnClient(mc -> mc.getWindow().getGuiScale());
			for (int tab : new int[]{0, 3, 6}) {
				open("creative_top_" + tab, GameScreensTour::creative, 4);
				// Tabs are 27 wide, from the left edge of the 195 x 136 panel, 28 above it.
				input.setCursorPos(640 + (-97 + tab * 27 + 13) * gui, 360 + (-68 - 14) * gui);
				input.pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
				ctx.waitTicks(4);
				shot("creative_top_" + tab + "_picked");
			}
			open("creative_bottom", GameScreensTour::creative, 4);
			input.setCursorPos(640 + (97 - 13) * gui, 360 + (68 + 14) * gui);
			input.pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			ctx.waitTicks(4);
			shot("creative_bottom_picked");

			world.getServer().runCommand("gamemode survival @a");
			ctx.waitTicks(10);
			open("inventory", mc -> new InventoryScreen(mc.player), 4);
			input.setCursorPos(640 + (-88 + 104 + 10) * gui, 360 + (-83 + 61 + 9) * gui);
			input.pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			ctx.waitTicks(8);
			shot("inventory_recipe_book");
			input.setCursorPos(640 + (-88 + 77 + 8 + 10) * gui, 360 + 20 * gui);
			ctx.waitTicks(8);
			shot("inventory_recipe_book_hover");
			ctx.runOnClient(mc -> mc.gui.setScreen(null));

			Map<String, Function<Minecraft, Screen>> pages = new LinkedHashMap<>();
			pages.put("pause", mc -> new PauseScreen(true));
			pages.put("friends", mc -> friends(mc, new PauseScreen(true)));
			pages.put("social", mc -> new SocialInteractionsScreen(new PauseScreen(true)));
			pages.put("stats", mc -> new StatsScreen(new PauseScreen(true), mc.player.getStats()));
			pages.put("world_options", mc -> new WorldOptionsScreen(new PauseScreen(true), mc.level));
			pages.put("online", mc -> new OnlineOptionsScreen(new PauseScreen(true), mc.options));
			pages.put("skin", mc -> new SkinCustomizationScreen(new PauseScreen(true), mc.options));
			pages.put("sound", mc -> new SoundOptionsScreen(new PauseScreen(true), mc.options));
			pages.put("chat_options", mc -> new ChatOptionsScreen(new PauseScreen(true), mc.options));
			pages.put("keys", mc -> new KeyBindsScreen(new PauseScreen(true), mc.options));
			pages.put("language", mc -> new LanguageSelectScreen(new PauseScreen(true), mc.options, mc.getLanguageManager()));
			pages.put("accessibility", mc -> new AccessibilityOptionsScreen(new PauseScreen(true), mc.options));
			pages.put("credits", mc -> new CreditsAndAttributionScreen(new PauseScreen(true)));
			input.setCursorPos(640, 330);
			pages.forEach((name, make) -> open("page_" + name, make, 14));
			ctx.runOnClient(mc -> mc.gui.setScreen(null));
			ctx.waitTicks(5);
		}
		Kairo.LOGGER.info("CHECK screens: {} opened, {} failed", opened, failed);
	}

	private static Screen creative(Minecraft mc) {
		return new CreativeModeInventoryScreen(mc.player, mc.player.level().enabledFeatures(), true);
	}

	/** The friends overlay takes the game as well since 26.4. */
	private static Screen friends(Minecraft mc, Screen behind) {
		try {
			for (var c : FriendsOverlayScreen.class.getConstructors()) {
				Class<?>[] p = c.getParameterTypes();
				if (p.length == 1) {
					return (Screen) c.newInstance(behind);
				}
				if (p.length == 2) {
					return (Screen) c.newInstance(mc, behind);
				}
			}
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
		throw new IllegalStateException("No constructor for the friends screen");
	}

	private void open(String name, Function<Minecraft, Screen> make, int ticks) {
		boolean ok = ctx.computeOnClient(mc -> {
			try {
				Screen screen = make.apply(mc);
				if (screen != null) {
					mc.gui.setScreen(screen);
				}
				return mc.gui.screen() != null;
			} catch (RuntimeException e) {
				Kairo.LOGGER.error("CHECK screens: {} doesn't open", name, e);
				return false;
			}
		});
		opened++;
		if (!ok) {
			failed++;
			return;
		}
		ctx.waitTicks(ticks);
		shot(name);
	}

	private void shot(String name) {
		ctx.takeScreenshot("s_" + (Edition.isVoid() ? "v_" : "k_") + name);
	}
}
