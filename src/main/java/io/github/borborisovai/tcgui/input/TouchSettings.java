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
 * @param longPressSplit    rest a finger on a stack of a container GUI: a bar appears above the slot
 *                          that selects how many items to take (Bedrock), see {@link StackSplitSelection}
 * @param longPressMillis   how long the finger has to rest for that
 * @param actionBarTooltips item tooltips of container GUIs appear where the action bar is (bottom
 *                          center) instead of under the finger, as in Bedrock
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
		boolean showTouchIndicator,
		boolean longPressSplit,
		int longPressMillis,
		boolean actionBarTooltips
) {
	/** Milliseconds per client tick, the clock the controller runs on. */
	private static final double MILLIS_PER_TICK = 50.0D;

	public int clampedClickButton() {
		return Math.max(0, Math.min(clickButton, 2));
	}

	/** The long press in client ticks, rounded up so it is never shorter than configured. */
	public int longPressTicks() {
		return Math.max(1, (int) Math.ceil(longPressMillis / MILLIS_PER_TICK));
	}
}
