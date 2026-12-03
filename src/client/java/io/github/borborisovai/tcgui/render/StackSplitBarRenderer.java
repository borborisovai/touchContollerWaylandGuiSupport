package io.github.borborisovai.tcgui.render;

import io.github.borborisovai.tcgui.client.MinecraftGuiMouseTarget;
import io.github.borborisovai.tcgui.client.StackSplitGesture;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/**
 * The bar of a long press on a stack, as in Bedrock: right above the slot a small progress bar
 * fills with the number of selected items, with that number written above it. The finger itself
 * stays on the slot (and keeps the slot highlighted), so the bar is what the player watches.
 */
public final class StackSplitBarRenderer {
	private static final int SLOT_SIZE = 16;
	private static final int BAR_HEIGHT = 3;
	/** Between the bar and the top of the slot. */
	private static final int BAR_GAP = 4;
	/** Between the bar and the number above it. */
	private static final int LABEL_GAP = 3;
	private static final int FRAME_COLOR = 0xD0000000;
	private static final int FILL_COLOR = 0xFF55FF55;
	private static final int LABEL_COLOR = 0xFFFFFFFF;

	private StackSplitBarRenderer() {
	}

	public static void register(MinecraftGuiMouseTarget target) {
		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) ->
				ScreenEvents.afterRender(screen).register((screen1, context, mouseX, mouseY, tickDelta) ->
						render(target, context)));
	}

	private static void render(MinecraftGuiMouseTarget target, DrawContext context) {
		StackSplitGesture split = target.split();
		if (!split.isActive()) {
			return;
		}

		int x = split.slotX();
		int y = split.slotY();
		int total = Math.max(1, split.total());
		int selected = split.selected();

		int barTop = y - BAR_GAP - BAR_HEIGHT;
		int barBottom = barTop + BAR_HEIGHT;
		int filled = (int) Math.round((double) SLOT_SIZE * selected / total);
		context.fill(x - 1, barTop - 1, x + SLOT_SIZE + 1, barBottom + 1, FRAME_COLOR);
		context.fill(x, barTop, x + filled, barBottom, FILL_COLOR);

		TextRenderer textRenderer = MinecraftClient.getInstance().textRenderer;
		String count = Integer.toString(selected);
		int textWidth = textRenderer.getWidth(count);
		int textLeft = x + SLOT_SIZE / 2 - textWidth / 2;
		int textTop = barTop - LABEL_GAP - textRenderer.fontHeight;
		context.fill(textLeft - 3, textTop - 1, textLeft + textWidth + 3, textTop + textRenderer.fontHeight + 1, FRAME_COLOR);
		context.drawTextWithShadow(textRenderer, count, textLeft, textTop, LABEL_COLOR);
	}
}
