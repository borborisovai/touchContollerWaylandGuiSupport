package io.github.borborisovai.tcgui.input;

/**
 * Immutable snapshot of the user settings the pointer state machine needs.
 *
 * @param enabled           master switch
 * @param moveVirtualCursor move the virtual mouse cursor together with the finger
 * @param twoFingerScroll   use a second finger to scroll
 * @param scrollSensitivity scroll speed multiplier, negative inverts the direction
 * @param clickButton       emulated mouse button (0 = left, 1 = right, 2 = middle)
 * @param debugLogging      log every touch event
 */
public record TouchSettings(
		boolean enabled,
		boolean moveVirtualCursor,
		boolean twoFingerScroll,
		float scrollSensitivity,
		int clickButton,
		boolean debugLogging
) {
	public int clampedClickButton() {
		return Math.max(0, Math.min(clickButton, 2));
	}
}
