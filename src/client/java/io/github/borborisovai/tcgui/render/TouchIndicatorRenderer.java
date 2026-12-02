package io.github.borborisovai.tcgui.render;

import io.github.borborisovai.tcgui.config.GuiTouchConfig;
import io.github.borborisovai.tcgui.input.TouchGuiController;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.Map;

/**
 * Draws a small ring under every finger while a GUI is open. There is no visible mouse cursor
 * on a touchscreen, so without this it is hard to tell where a touch actually lands.
 */
public final class TouchIndicatorRenderer {
	private static final int RADIUS = 10;
	private static final int DOT_RADIUS = 2;
	private static final int RING_COLOR = 0x80FFFFFF;
	private static final int DOT_COLOR = 0xC0FFFFFF;

	private TouchIndicatorRenderer() {
	}

	public static void register(TouchGuiController controller, GuiTouchConfig config) {
		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) ->
				ScreenEvents.afterRender(screen).register((screen1, context, mouseX, mouseY, tickDelta) ->
						render(controller, config, context)));
	}

	private static void render(TouchGuiController controller, GuiTouchConfig config, DrawContext context) {
		if (!config.enabled || !config.showTouchIndicator) {
			return;
		}

		Map<Integer, float[]> pointers = controller.getPointers();
		if (pointers.isEmpty()) {
			return;
		}

		MinecraftClient client = MinecraftClient.getInstance();
		int width = client.getWindow().getScaledWidth();
		int height = client.getWindow().getScaledHeight();

		for (float[] pointer : pointers.values()) {
			int x = (int) (clamp01(pointer[0]) * width);
			int y = (int) (clamp01(pointer[1]) * height);

			context.drawBorder(x - RADIUS, y - RADIUS, RADIUS * 2, RADIUS * 2, RING_COLOR);
			context.fill(x - DOT_RADIUS, y - DOT_RADIUS, x + DOT_RADIUS, y + DOT_RADIUS, DOT_COLOR);
		}
	}

	private static float clamp01(float value) {
		return value < 0.0F ? 0.0F : Math.min(value, 1.0F);
	}
}
