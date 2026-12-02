package io.github.borborisovai.tcgui.input;

/**
 * The GUI side of the mod: everything that needs Minecraft classes lives behind this
 * interface, which keeps {@link TouchGuiController} free of Minecraft and therefore testable.
 *
 * <p>Coordinates are the scaled ("GUI") coordinates vanilla screens work with, except for
 * {@link #moveCursor(double, double)} which takes normalized 0..1 coordinates.</p>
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
}
