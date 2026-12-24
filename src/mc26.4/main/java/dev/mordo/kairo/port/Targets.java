package dev.mordo.kairo.port;

/** The game's methods that the shared mixins hook into and that are called differently in each version. */
public final class Targets {
	/** ChatComponent: drawing the chat on the HUD or the chat screen. */
	public static final String CHAT_DRAW = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;"
		+ "ILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V";
	/** ClientPacketListener: where an explosion adds its big white puff. */
	public static final String EXPLOSION_PUFF = "lambda$handleExplosion$1";

	/** AbstractScrollArea: where a scrollbar's track is drawn (its thumb is in extractScrollbar in both). */
	public static final String SCROLL_TRACK = "extractBackground";

	private Targets() {
	}
}
