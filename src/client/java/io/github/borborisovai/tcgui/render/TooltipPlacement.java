package io.github.borborisovai.tcgui.render;

import io.github.borborisovai.tcgui.TouchControllerGuiClient;
import io.github.borborisovai.tcgui.client.MinecraftGuiMouseTarget;
import io.github.borborisovai.tcgui.mixin.HandledScreenAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

/**
 * Where item tooltips of container GUIs are drawn: under the finger (vanilla, which hides them
 * under the finger itself), or - as Bedrock does it - on the action bar line at the bottom
 * center of the screen, where the game also shows the name of the held item.
 */
public final class TooltipPlacement {
	/** The action bar text is drawn this many scaled pixels above the bottom of the screen (see InGameHud). */
	private static final int ACTION_BAR_OFFSET = 59;
	/** The tooltip never covers the GUI panel; it moves below it when the action bar line lies over it. */
	private static final int PANEL_MARGIN = 4;
	/** Tooltip background around the text. */
	private static final int TOOLTIP_PADDING = 3;
	/** The vanilla positioner offsets every tooltip from the point it is given by (+12, -12). */
	private static final int POSITIONER_X = 12;
	private static final int POSITIONER_Y = -12;

	private TooltipPlacement() {
	}

	/**
	 * The point to draw the tooltip of {@code stack} at, or {@code null} when vanilla's position
	 * (the cursor) is to be kept: the setting is off or the hover comes from the physical mouse.
	 */
	public static int[] actionBarOrVanilla(Screen screen, TextRenderer textRenderer, ItemStack stack) {
		MinecraftGuiMouseTarget target = TouchControllerGuiClient.target();
		if (target == null || !target.settings().actionBarTooltips() || !target.isCursorFromTouch()) {
			return null;
		}
		return actionBar(screen, textRenderer, stack);
	}

	public static int[] actionBar(Screen screen, TextRenderer textRenderer, ItemStack stack) {
		int maxWidth = 0;
		for (Text line : Screen.getTooltipFromItem(MinecraftClient.getInstance(), stack)) {
			maxWidth = Math.max(maxWidth, textRenderer.getWidth(line));
		}

		int textTop = screen.height - ACTION_BAR_OFFSET;
		if (screen instanceof HandledScreenAccessor handled) {
			int panelBottom = handled.touchcontrollergui$getY() + handled.touchcontrollergui$getBackgroundHeight();
			textTop = Math.max(textTop, panelBottom + PANEL_MARGIN + TOOLTIP_PADDING);
		}

		return new int[]{
				screen.width / 2 - maxWidth / 2 - POSITIONER_X,
				textTop - POSITIONER_Y
		};
	}
}
