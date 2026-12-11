package dev.mordo.kairo.gui.preview;

import dev.mordo.kairo.core.ModuleManager;
import dev.mordo.kairo.mods.ChatTweaks;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * Chat with a few sample lines, in a chat box of its own (your real chat is never touched): Minecraft draws it and the
 * Chat mod's own hooks add timestamps, stack the repeated line, slide it in and set the background. Sent again when a
 * setting changes and every few seconds, so the slide-in shows.
 */
public final class ChatPreview extends HudSlice {
	private static @Nullable ChatComponent chat;
	private static String builtFor = "";
	private static long builtAt;

	public ChatPreview() {
		super(0, 1, 0, -118, 300, 96, 2.2f);
	}

	/** True for the preview's own chat box (its lines aren't written to the log). */
	public static boolean isPreview(Object component) {
		return component == chat;
	}

	@Override
	public String previewLabel() {
		return "PREVIEW";
	}

	@Override
	protected void drawSlice(GuiGraphicsExtractor g, Minecraft mc) {
		if (chat == null) {
			chat = new ChatComponent(mc);
		}
		ChatTweaks mod = ModuleManager.get(ChatTweaks.class);
		StringBuilder key = new StringBuilder();
		for (var setting : mod.settings()) {
			key.append(setting.get()).append('|');
		}
		long now = System.nanoTime();
		if (!key.toString().equals(builtFor) || now - builtAt > 5_000_000_000L) {
			builtFor = key.toString();
			builtAt = now;
			chat.clearMessages(false);
			chat.addClientSystemMessage(Component.literal("Welcome back! 3 friends are online.").withStyle(ChatFormatting.YELLOW));
			chat.addClientSystemMessage(Component.literal("<Steve> anyone up for a duel?"));
			chat.addClientSystemMessage(Component.literal("<Alex> gg"));
			chat.addClientSystemMessage(Component.literal("<Alex> gg"));
			chat.addClientSystemMessage(Component.literal("<Alex> gg"));
		}
		chat.extractRenderState(g, mc.font, mc.gui.hud.getGuiTicks(), -1, -1, ChatComponent.DisplayMode.FOREGROUND, false);
	}
}
