package io.github.borborisovai.tcgui.input;

import io.github.borborisovai.tcgui.ModLog;

import java.util.HashMap;
import java.util.Map;

/**
 * Turns the TouchController pointer stream into mouse events for the open screen.
 *
 * <p>State machine, mirroring what vanilla {@code Mouse} does for a real mouse:</p>
 * <ul>
 *   <li>first finger down while a GUI is open &rarr; {@code Screen.mouseClicked(x, y, button)}</li>
 *   <li>its movements &rarr; {@code Screen.mouseMoved(x, y)} + {@code Screen.mouseDragged(x, y, button, dx, dy)},
 *       but a drag only starts once the finger has travelled {@link TouchSettings#dragThreshold()} pixels,
 *       so the jitter of a tap does not turn into a drag (which would spread items over slots)</li>
 *   <li>finger up &rarr; {@code Screen.mouseReleased(x, y, button)}</li>
 *   <li>second finger &rarr; vertical movement becomes {@code Screen.mouseScrolled(x, y, 0, amount)}</li>
 * </ul>
 *
 * <p>One exception to "press on touch down", the long press of Bedrock ({@link TouchSettings#longPressSplit()}):
 * when the finger lands on a stack that could be split ({@link GuiMouseTarget#canSplitAt(double, double)}),
 * the press is held back until it is clear what the touch is - a drag (the press is sent where the finger
 * landed, then the drag follows), a tap (press and release together when the finger lifts), or a long
 * press (no mouse events at all; the finger now drives the split bar through the {@code split*} methods
 * of the target, see {@link StackSplitSelection}).</p>
 *
 * <p>All fingers are tracked, not only the one that owns the press: a finger that was already
 * down when the screen appeared (for example the one that pressed a TouchController button
 * which opened the inventory) must not produce a click in the newly opened GUI.</p>
 *
 * <p>This class deliberately knows nothing about Minecraft - all game access goes through
 * {@link GuiMouseTarget}, which keeps it unit testable.</p>
 */
public final class TouchGuiController implements PointerEventHandler {
	/** Sentinel: no finger owns the emulated mouse press right now. */
	private static final int NO_POINTER = -1;
	/** Safety net against pointer ids that never get a release event. */
	private static final int MAX_TRACKED_POINTERS = 16;
	/** Scaled pixels of finger travel that equal one mouse wheel notch. */
	private static final double SCROLL_PIXELS_PER_NOTCH = 20.0D;

	private final GuiMouseTarget target;
	private TouchSettings settings;

	/**
	 * Every finger TouchController currently reports, id &rarr; normalized {x, y}.
	 * Also used to draw the touch indicator.
	 */
	private final Map<Integer, float[]> pointers = new HashMap<>();

	private int primaryPointer = NO_POINTER;
	private Object pressedScreen;
	private double pressScaledX;
	private double pressScaledY;
	private double lastScaledX;
	private double lastScaledY;
	private boolean dragging;
	/** The press was held back (possible long press) and has not been sent yet. */
	private boolean pressDeferred;
	/** Client ticks since the deferred press started. */
	private int pressTicks;
	/** The rest became a long press: the finger drives the split bar until it lifts. */
	private boolean splitting;
	private int scrollPointer = NO_POINTER;
	private float scrollLastNormY;

	public TouchGuiController(GuiMouseTarget target, TouchSettings settings) {
		this.target = target;
		this.settings = settings;
	}

	public Map<Integer, float[]> getPointers() {
		return pointers;
	}

	public TouchSettings settings() {
		return settings;
	}

	/** Settings may change while the game runs (settings screen); takes effect with the next event. */
	public void updateSettings(TouchSettings settings) {
		this.settings = settings;
	}

	/** True while the finger that owns the emulated mouse press is down. */
	public boolean isPressing() {
		return primaryPointer != NO_POINTER;
	}

	/** True while the finger rests on a stack and drives the split bar instead of the mouse. */
	public boolean isSplitting() {
		return splitting;
	}

	@Override
	public void onPointerTracked(int pointer, float normX, float normY) {
		boolean newPointer = pointers.put(pointer, new float[]{normX, normY}) == null;

		Object screen = target.currentScreen();
		if (settings.debugLogging()) {
			ModLog.LOGGER.debug("Touch {} {} at ({}, {}), screen={}", pointer,
					newPointer ? "down" : "move", normX, normY,
					screen == null ? "none" : screen.getClass().getSimpleName());
		}

		if (!settings.enabled() || screen == null || target.overlayActive()) {
			return;
		}

		if (newPointer) {
			onPointerDown(screen, pointer, normX, normY);
		} else if (pointer == primaryPointer) {
			onPrimaryPointerMoved(screen, normX, normY);
		} else if (pointer == scrollPointer) {
			onScrollPointerMoved(normY);
		}
	}

	@Override
	public void onPointerRemoved(int pointer) {
		pointers.remove(pointer);

		if (pointer == primaryPointer) {
			releasePrimary();
		} else if (pointer == scrollPointer) {
			scrollPointer = NO_POINTER;
		}
	}

	@Override
	public void onPointersCleared() {
		releasePrimary();
		pointers.clear();
		scrollPointer = NO_POINTER;
	}

	/**
	 * Housekeeping once per client tick: a screen may have been replaced or closed while the
	 * finger is still down (vanilla does not deliver {@code mouseReleased} in that case), a
	 * pointer id may never receive its release event, and a finger that keeps resting on a
	 * stack turns its touch into a long press.
	 */
	public void onClientTick() {
		if (pressedScreen != null && target.currentScreen() != pressedScreen) {
			forgetPress();
		}

		if (primaryPointer != NO_POINTER && !pointers.containsKey(primaryPointer)) {
			forgetPress();
		}

		if (scrollPointer != NO_POINTER && !pointers.containsKey(scrollPointer)) {
			scrollPointer = NO_POINTER;
		}

		if (pointers.size() > MAX_TRACKED_POINTERS) {
			releasePrimary();
			pointers.clear();
			scrollPointer = NO_POINTER;
		}

		if (pressDeferred && ++pressTicks >= settings.longPressTicks()) {
			pressDeferred = false;
			splitting = true;
			double x = pressScaledX;
			double y = pressScaledY;
			dispatch("splitStart", () -> target.splitStart(x, y));
			if (settings.debugLogging()) {
				ModLog.LOGGER.debug("Touch {} became a long press at ({}, {})", primaryPointer, x, y);
			}
		}
	}

	private void onPointerDown(Object screen, int pointer, float normX, float normY) {
		if (primaryPointer == NO_POINTER) {
			primaryPointer = pointer;
			pressedScreen = screen;
			lastScaledX = scaledX(normX);
			lastScaledY = scaledY(normY);
			pressScaledX = lastScaledX;
			pressScaledY = lastScaledY;
			dragging = false;
			pressTicks = 0;
			splitting = false;
			moveVirtualCursor(normX, normY);

			double x = lastScaledX;
			double y = lastScaledY;
			if (settings.longPressSplit() && target.canSplitAt(x, y)) {
				// Maybe a long press: wait and see, the press is sent when the touch shows what it is.
				pressDeferred = true;
				if (settings.debugLogging()) {
					ModLog.LOGGER.debug("Touch {} down on a stack at ({}, {}), press deferred", pointer, x, y);
				}
				return;
			}
			pressDeferred = false;
			int button = settings.clampedClickButton();
			dispatch("mouseClicked", () -> target.press(x, y, button));

			if (settings.debugLogging()) {
				ModLog.LOGGER.debug("Touch press {} at ({}, {})", pointer, x, y);
			}
		} else if (settings.twoFingerScroll() && scrollPointer == NO_POINTER) {
			scrollPointer = pointer;
			scrollLastNormY = normY;
		}
	}

	private void onPrimaryPointerMoved(Object screen, float normX, float normY) {
		double x = scaledX(normX);
		double y = scaledY(normY);

		if (splitting) {
			// The finger adjusts the split bar; the hover stays on the stack being split.
			if (x != lastScaledX || y != lastScaledY) {
				lastScaledX = x;
				lastScaledY = y;
				dispatch("splitMove", () -> target.splitMove(x, y));
			}
			return;
		}

		moveVirtualCursor(normX, normY);

		if (pressedScreen != screen) {
			lastScaledX = x;
			lastScaledY = y;
			return;
		}

		if (!dragging) {
			// Below the threshold only the hover follows the finger; the drag deltas are measured from the
			// press position, so the first drag event carries the full movement once the drag starts.
			if (Math.hypot(x - pressScaledX, y - pressScaledY) < settings.dragThreshold()) {
				if (x != lastScaledX || y != lastScaledY) {
					lastScaledX = x;
					lastScaledY = y;
					dispatch("mouseMoved", () -> target.move(x, y));
				}
				return;
			}
			dragging = true;
			lastScaledX = pressScaledX;
			lastScaledY = pressScaledY;
			if (pressDeferred) {
				// Not a long press after all: the drag begins with the press where the finger landed.
				pressDeferred = false;
				double pressX = pressScaledX;
				double pressY = pressScaledY;
				int pressButton = settings.clampedClickButton();
				dispatch("mouseClicked", () -> target.press(pressX, pressY, pressButton));
			}
		}

		double deltaX = x - lastScaledX;
		double deltaY = y - lastScaledY;
		lastScaledX = x;
		lastScaledY = y;
		if (deltaX == 0.0D && deltaY == 0.0D) {
			return;
		}

		int button = settings.clampedClickButton();
		dispatch("mouseMoved", () -> target.move(x, y));
		dispatch("mouseDragged", () -> target.drag(x, y, button, deltaX, deltaY));
	}

	private void onScrollPointerMoved(float normY) {
		float delta = normY - scrollLastNormY;
		scrollLastNormY = normY;
		if (delta == 0.0F || settings.scrollSensitivity() == 0.0F) {
			return;
		}

		double x = lastScaledX;
		double y = lastScaledY;
		// Finger moving down drags the content down, i.e. scrolls the list "up" - the same
		// direction a positive wheel amount has in ScrollableWidget#mouseScrolled.
		double amount = delta * target.scaledHeight() / SCROLL_PIXELS_PER_NOTCH * settings.scrollSensitivity();

		dispatch("mouseScrolled", () -> target.scroll(x, y, 0.0D, amount));
	}

	private void releasePrimary() {
		if (primaryPointer == NO_POINTER) {
			return;
		}

		Object screen = pressedScreen;
		if (splitting) {
			if (settings.enabled() && screen != null && target.currentScreen() == screen) {
				dispatch("splitFinish", target::splitFinish);
			} else {
				dispatch("splitCancel", target::splitCancel);
			}
		} else if (settings.enabled() && screen != null && target.currentScreen() == screen) {
			int button = settings.clampedClickButton();
			if (pressDeferred) {
				// Neither a drag nor a long press: a tap, pressed and released where the finger was.
				double pressX = pressScaledX;
				double pressY = pressScaledY;
				dispatch("mouseClicked", () -> target.press(pressX, pressY, button));
			}
			double x = lastScaledX;
			double y = lastScaledY;
			dispatch("mouseReleased", () -> target.release(x, y, button));
		}

		primaryPointer = NO_POINTER;
		pressedScreen = null;
		pressDeferred = false;
		splitting = false;
	}

	/** The screen went away under the finger: no release reaches it, and a split in progress is dropped. */
	private void forgetPress() {
		if (splitting) {
			dispatch("splitCancel", target::splitCancel);
		}
		primaryPointer = NO_POINTER;
		pressedScreen = null;
		pressDeferred = false;
		splitting = false;
	}

	/**
	 * Mirrors the finger into the virtual mouse cursor. The game derives the
	 * {@code mouseX}/{@code mouseY} it hands to screens from it, so hover highlights and
	 * tooltips follow the finger.
	 */
	private void moveVirtualCursor(double normX, double normY) {
		if (settings.moveVirtualCursor()) {
			target.moveCursor(normX, normY);
		}
	}

	private double scaledX(double normX) {
		return clamp01(normX) * target.scaledWidth();
	}

	private double scaledY(double normY) {
		return clamp01(normY) * target.scaledHeight();
	}

	private static double clamp01(double value) {
		return value < 0.0D ? 0.0D : Math.min(value, 1.0D);
	}

	/**
	 * Screens are allowed to throw (vanilla wraps them into a crash report); for synthesized
	 * touch input it is nicer to log and keep the game running.
	 */
	private static void dispatch(String action, Runnable runnable) {
		try {
			runnable.run();
		} catch (Throwable t) {
			ModLog.LOGGER.error("Screen failed to handle a synthetic {} event", action, t);
		}
	}
}
