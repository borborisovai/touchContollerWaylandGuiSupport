package io.github.borborisovai.tcgui.render;

import io.github.borborisovai.tcgui.client.MinecraftGuiMouseTarget;
import io.github.borborisovai.tcgui.input.TouchGuiController;
import io.github.borborisovai.tcgui.mixin.HandledScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;

/**
 * Shows the tooltip of the item a finger picked up while it floats on the cursor - the game itself
 * only draws tooltips for the slot under the cursor when nothing is held. Hidden while a finger is
 * down, so it does not flicker over the items a drag spreads.
 */
public final class HeldStackTooltipRenderer {
	private HeldStackTooltipRenderer() {
	}

	public static void register(MinecraftGuiMouseTarget target, TouchGuiController controller, boolean enabled) {
		if (!enabled) {
			return;
		}

		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) ->
				ScreenEvents.afterRender(screen).register((screen1, context, mouseX, mouseY, tickDelta) ->
						render(target, controller, screen1, context, mouseX, mouseY)));
	}

	private static void render(MinecraftGuiMouseTarget target, TouchGuiController controller, Screen screen,
	                           DrawContext context, int mouseX, int mouseY) {
		if (!(screen instanceof HandledScreenAccessor handled)) {
			return;
		}

		ItemStack held = handled.touchcontrollergui$getHandler().getCursorStack();
		if (held.isEmpty()) {
			target.clearHeldByTouch();
			return;
		}
		if (controller.isPressing() || !target.isHeldByTouch()) {
			return;
		}

		MinecraftClient client = MinecraftClient.getInstance();
		context.drawItemTooltip(client.textRenderer, held, mouseX, mouseY);
	}
}
