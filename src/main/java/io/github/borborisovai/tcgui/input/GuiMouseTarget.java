package io.github.borborisovai.tcgui.input;

/**
 * The GUI side of the mod: everything that needs Minecraft classes lives behind this
 * interface, which keeps {@link TouchGuiController} free of Minecraft and therefore testable.
 *
 * <p>Coordinates are the scaled ("GUI") coordinates vanilla screens work with, except for
 * {@link #moveCursor(double, double)} which takes normalized 0..1 coordinates.</p>
 *
 * <p>The {@code split*} methods implement the long press of Bedrock: when a finger rests on a
 * stack, no mouse press is sent; instead the target is told when the rest became a long press,
 * where the finger goes while the bar is up, and when it is lifted.</p>
 */
public interface GuiMouseTarget {
	/** Identity of the currently open screen, or {@code null} when no GUI is open. */
	Object currentScreen();

	/** True while a vanilla overlay (world loading, ...) blocks GUI input. */
	boolean overlayActive();

	double scaledWidth();

	double scaledHeight();

	/** Moves the virtual mouse cursor to the given normalized (0..1) position. */
	void moveCursor(double normX, double normY);

	void press(double x, double y, int button);

	void move(double x, double y);

	void drag(double x, double y, int button, double deltaX, double deltaY);

	void release(double x, double y, int button);

	void scroll(double x, double y, double horizontalAmount, double verticalAmount);

	/**
	 * True when a long press at this position would split a stack (a container slot holding two or
	 * more items, nothing on the cursor). The controller then holds the mouse press back until it
	 * knows whether the touch is a tap, a drag or a long press.
	 */
	boolean canSplitAt(double x, double y);

	/** The finger rested long enough: from now on its movement drives the split bar, not the mouse. */
	void splitStart(double x, double y);

	/** The finger moved while the split bar is up. */
	void splitMove(double x, double y);

	/** The finger was lifted while the split bar is up: take the selected items onto the cursor. */
	void splitFinish();

	/** The split cannot be completed (screen closed, ...): forget it without touching the slots. */
	void splitCancel();
}
