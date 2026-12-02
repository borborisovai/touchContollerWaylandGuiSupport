package io.github.borborisovai.tcgui.input;

/**
 * Consumer of the pointer stream TouchController polls from its native backend.
 * Implemented by {@link TouchGuiController}.
 */
public interface PointerEventHandler {
	/**
	 * A finger went down (unknown id) or an already known finger moved.
	 *
	 * @param pointer TouchController pointer id
	 * @param normX   horizontal position, 0..1 of the window
	 * @param normY   vertical position, 0..1 of the window
	 */
	void onPointerTracked(int pointer, float normX, float normY);

	/** A finger was lifted, or the compositor cancelled the touch. */
	void onPointerRemoved(int pointer);

	/** Every finger is gone at once. */
	void onPointersCleared();
}
