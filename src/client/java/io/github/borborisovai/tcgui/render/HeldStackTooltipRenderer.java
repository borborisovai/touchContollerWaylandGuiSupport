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
 * down, so it does not flicker over the items a drag spreads. Like every item tooltip of a container
 * GUI it moves to the action bar when that setting is on, see {@link TooltipPlacement}.
 */
public final class HeldStackTooltipRenderer {
	private HeldStackTooltipRenderer() {
	}

	public static void register(MinecraftGuiMouseTarget target, TouchGuiController controller) {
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
		if (controller.isPressing() || !target.isHeldByTouch() || !target.settings().heldItemTooltip()) {
			return;
		}

		MinecraftClient client = MinecraftClient.getInstance();
		int[] position = TooltipPlacement.actionBarOrVanilla(screen, client.textRenderer, held);
		if (position != null) {
			context.drawItemTooltip(client.textRenderer, held, position[0], position[1]);
		} else {
			context.drawItemTooltip(client.textRenderer, held, mouseX, mouseY);
		}
	}
}
