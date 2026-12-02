package io.github.borborisovai.tcgui.input;

import io.github.borborisovai.tcgui.TouchControllerGuiClient;
import io.github.borborisovai.tcgui.config.GuiTouchConfig;
import io.github.borborisovai.tcgui.mixin.MouseAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.Window;

import java.util.HashMap;
import java.util.Map;

/**
 * Turns the TouchController pointer stream into mouse events for the open screen.
 *
 * <p>State machine, mirroring what {@code Mouse} does for a real mouse:</p>
 * <ul>
 *   <li>first finger down while a GUI is open &rarr; {@code Screen.mouseClicked(x, y, button)}</li>
 *   <li>its movements &rarr; {@code Screen.mouseMoved(x, y)} + {@code Screen.mouseDragged(x, y, button, dx, dy)}</li>
 *   <li>finger up &rarr; {@code Screen.mouseReleased(x, y, button)}</li>
 *   <li>second finger &rarr; vertical movement becomes {@code Screen.mouseScrolled(x, y, 0, amount)}</li>
 * </ul>
 *
 * <p>All fingers are tracked, not only the one that owns the press: a finger that was already
 * down when the screen appeared (for example the one that pressed a TouchController button
 * which opened the inventory) must not produce a click in the newly opened GUI.</p>
 */
public final class TouchGuiController {
	/** Sentinel: no finger owns the emulated mouse press right now. */
	private static final int NO_POINTER = -1;
	/** Safety net against pointer ids that never get a release event. */
	private static final int MAX_TRACKED_POINTERS = 16;
	/** Scaled pixels of finger travel that equal one mouse wheel notch. */
	private static final double SCROLL_PIXELS_PER_NOTCH = 20.0D;

	private final GuiTouchConfig config;

	/**
	 * Every finger TouchController currently reports, id &rarr; normalized {x, y}.
	 * Shared with {@link io.github.borborisovai.tcgui.render.TouchIndicatorRenderer}.
	 */
	private final Map<Integer, float[]> pointers = new HashMap<>();

	private int primaryPointer = NO_POINTER;
	private Screen pressedScreen;
	private double lastScaledX;
	private double lastScaledY;
	private int scrollPointer = NO_POINTER;
	private float scrollLastNormY;

	public TouchGuiController(GuiTouchConfig config) {
		this.config = config;
	}

	public Map<Integer, float[]> getPointers() {
		return pointers;
	}

	/**
	 * Handles an {@code AddPointerMessage}: TouchController emits one when a finger goes down
	 * <em>and</em> for every movement of an already known finger.
	 */
	public void onPointerTracked(int pointer, float normX, float normY) {
		boolean newPointer = pointers.put(pointer, new float[]{normX, normY}) == null;

		MinecraftClient client = MinecraftClient.getInstance();
		Screen screen = client.currentScreen;

		if (config.debugLogging) {
			TouchControllerGuiClient.LOGGER.debug("Touch {} {} at ({}, {}), screen={}", pointer,
					newPointer ? "down" : "move", normX, normY,
					screen == null ? "none" : screen.getClass().getSimpleName());
		}

		if (!config.enabled || screen == null || client.getOverlay() != null) {
			return;
		}

		if (newPointer) {
			onPointerDown(client, screen, pointer, normX, normY);
		} else if (pointer == primaryPointer) {
			onPrimaryPointerMoved(client, screen, normX, normY);
		} else if (pointer == scrollPointer) {
			onScrollPointerMoved(client, screen, normX, normY);
		}
	}

	/** Handles a {@code RemovePointerMessage} (finger lifted, or touch cancelled by the compositor). */
	public void onPointerRemoved(int pointer) {
		pointers.remove(pointer);

		if (pointer == primaryPointer) {
			releasePrimary();
		} else if (pointer == scrollPointer) {
			scrollPointer = NO_POINTER;
		}
	}

	/** Handles a {@code ClearPointerMessage}: every finger is gone at once. */
	public void onPointersCleared() {
		releasePrimary();
		pointers.clear();
		scrollPointer = NO_POINTER;
	}

	/**
	 * Housekeeping once per client tick: a screen may have been replaced or closed while the
	 * finger is still down (vanilla does not deliver {@code mouseReleased} in that case), and a
	 * pointer id may never receive its release event.
	 */
	public void onClientTick() {
		MinecraftClient client = MinecraftClient.getInstance();

		if (pressedScreen != null && client.currentScreen != pressedScreen) {
			primaryPointer = NO_POINTER;
			pressedScreen = null;
		}

		if (primaryPointer != NO_POINTER && !pointers.containsKey(primaryPointer)) {
			primaryPointer = NO_POINTER;
			pressedScreen = null;
		}

		if (scrollPointer != NO_POINTER && !pointers.containsKey(scrollPointer)) {
			scrollPointer = NO_POINTER;
		}

		if (pointers.size() > MAX_TRACKED_POINTERS) {
			releasePrimary();
			pointers.clear();
			scrollPointer = NO_POINTER;
		}
	}

	private void onPointerDown(MinecraftClient client, Screen screen, int pointer, float normX, float normY) {
		if (primaryPointer == NO_POINTER) {
			primaryPointer = pointer;
			pressedScreen = screen;
			lastScaledX = scaledX(client, normX);
			lastScaledY = scaledY(client, normY);
			moveVirtualCursor(client, normX, normY);

			double x = lastScaledX;
			double y = lastScaledY;
			int button = button();
			dispatch("mouseClicked", () -> screen.mouseClicked(x, y, button));

			if (config.debugLogging) {
				TouchControllerGuiClient.LOGGER.debug("Touch press {} at ({}, {})", pointer, x, y);
			}
		} else if (config.twoFingerScroll && scrollPointer == NO_POINTER) {
			scrollPointer = pointer;
			scrollLastNormY = normY;
		}
	}

	private void onPrimaryPointerMoved(MinecraftClient client, Screen screen, float normX, float normY) {
		moveVirtualCursor(client, normX, normY);

		double x = scaledX(client, normX);
		double y = scaledY(client, normY);
		double deltaX = x - lastScaledX;
		double deltaY = y - lastScaledY;
		lastScaledX = x;
		lastScaledY = y;

		if (pressedScreen != screen || (deltaX == 0.0D && deltaY == 0.0D)) {
			return;
		}

		int button = button();
		dispatch("mouseMoved", () -> screen.mouseMoved(x, y));
		dispatch("mouseDragged", () -> screen.mouseDragged(x, y, button, deltaX, deltaY));
	}

	private void onScrollPointerMoved(MinecraftClient client, Screen screen, float normX, float normY) {
		float delta = normY - scrollLastNormY;
		scrollLastNormY = normY;
		if (delta == 0.0F || config.scrollSensitivity == 0.0F) {
			return;
		}

		double x = lastScaledX;
		double y = lastScaledY;
		// Finger moving down drags the content down, i.e. scrolls the list "up" - the same
		// direction a positive wheel amount has in ScrollableWidget#mouseScrolled.
		double amount = delta * client.getWindow().getScaledHeight()
				/ SCROLL_PIXELS_PER_NOTCH * config.scrollSensitivity;

		dispatch("mouseScrolled", () -> screen.mouseScrolled(x, y, 0.0D, amount));
	}

	private void releasePrimary() {
		if (primaryPointer == NO_POINTER) {
			return;
		}

		Screen screen = pressedScreen;
		MinecraftClient client = MinecraftClient.getInstance();
		if (config.enabled && screen != null && client.currentScreen == screen) {
			double x = lastScaledX;
			double y = lastScaledY;
			int button = button();
			dispatch("mouseReleased", () -> screen.mouseReleased(x, y, button));
		}

		primaryPointer = NO_POINTER;
		pressedScreen = null;
	}

	/**
	 * Mirrors the finger into {@code Mouse#x}/{@code Mouse#y} (window pixels, like GLFW reports
	 * them). {@code GameRenderer} uses those to compute the {@code mouseX}/{@code mouseY} it
	 * hands to the screen, so hover highlights and tooltips follow the finger.
	 */
	private void moveVirtualCursor(MinecraftClient client, double normX, double normY) {
		if (!config.moveVirtualCursor || !(client.mouse instanceof MouseAccessor accessor)) {
			return;
		}

		Window window = client.getWindow();
		accessor.touchcontrollergui$setX(clamp01(normX) * window.getWidth());
		accessor.touchcontrollergui$setY(clamp01(normY) * window.getHeight());
	}

	private static double scaledX(MinecraftClient client, double normX) {
		return clamp01(normX) * client.getWindow().getScaledWidth();
	}

	private static double scaledY(MinecraftClient client, double normY) {
		return clamp01(normY) * client.getWindow().getScaledHeight();
	}

	private static double clamp01(double value) {
		return value < 0.0D ? 0.0D : Math.min(value, 1.0D);
	}

	/** Mouse button a touch emulates, clamped to what GLFW knows (0 = left, 1 = right, 2 = middle). */
	private int button() {
		return Math.max(0, Math.min(config.clickButton, 2));
	}

	/**
	 * Screens are allowed to throw (vanilla wraps them into a crash report); for synthesized
	 * touch input it is nicer to log and keep the game running.
	 */
	private static void dispatch(String action, Runnable runnable) {
		try {
			runnable.run();
		} catch (Throwable t) {
			TouchControllerGuiClient.LOGGER.error("Screen failed to handle a synthetic {} event", action, t);
		}
	}
}
