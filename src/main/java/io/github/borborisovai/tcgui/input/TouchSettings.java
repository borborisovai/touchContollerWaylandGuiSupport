package io.github.borborisovai.tcgui.input;

/**
 * Immutable snapshot of the user settings the pointer state machine and the game side need.
 *
 * @param enabled           master switch
 * @param moveVirtualCursor move the virtual mouse cursor together with the finger
 * @param twoFingerScroll   use a second finger to scroll
 * @param scrollSensitivity scroll speed multiplier, negative inverts the direction
 * @param clickButton       emulated mouse button (0 = left, 1 = right, 2 = middle)
 * @param debugLogging      log every touch event
 * @param dragThreshold     scaled pixels a finger has to travel before its movement counts as a drag
 * @param tapOutsideCloses  tapping next to a container GUI (inventory, chest, ...) closes it, like the
 *                          game's own touch mode does
 * @param heldItemTooltip   show the tooltip of the item picked up with a finger while it floats on the cursor
 * @param showTouchIndicator draw a small ring at every finger position while a GUI is open
 */
public record TouchSettings(
		boolean enabled,
		boolean moveVirtualCursor,
		boolean twoFingerScroll,
		float scrollSensitivity,
		int clickButton,
		boolean debugLogging,
		double dragThreshold,
		boolean tapOutsideCloses,
		boolean heldItemTooltip,
		boolean showTouchIndicator
) {
	public int clampedClickButton() {
		return Math.max(0, Math.min(clickButton, 2));
	}
}
