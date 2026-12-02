package io.github.borborisovai.tcgui.input;

import io.github.borborisovai.tcgui.TouchControllerGuiClient;

import java.lang.reflect.Method;

/**
 * Receives the raw pointer messages that TouchController polls from its native Wayland
 * backend and turns them into calls on {@link TouchGuiController}.
 *
 * <p>The messages are TouchController internal classes
 * ({@code top.fifthlight.touchcontroller.proxy.message.AddPointerMessage} and friends), so
 * they are read through reflection. That keeps TouchController out of the compile time
 * classpath (no maven artifact of the mod itself is needed) and survives minor TouchController
 * updates - a Kotlin data class always exposes {@code getIndex()}/{@code getX()}/{@code getY()}.</p>
 *
 * <p>Coordinates are normalized (0..1) against the window surface, exactly like TouchController
 * uses them for its own controls.</p>
 */
public final class TouchControllerBridge {
	public static final String WAYLAND_PLATFORM_CLASS =
			"top.fifthlight.touchcontroller.common.platform.wayland.WaylandPlatform";

	private static final String ADD_POINTER_MESSAGE =
			"top.fifthlight.touchcontroller.proxy.message.AddPointerMessage";
	private static final String REMOVE_POINTER_MESSAGE =
			"top.fifthlight.touchcontroller.proxy.message.RemovePointerMessage";
	private static final String CLEAR_POINTER_MESSAGE =
			"top.fifthlight.touchcontroller.proxy.message.ClearPointerMessage";

	private static TouchGuiController controller;
	private static Method indexGetter;
	private static Method xGetter;
	private static Method yGetter;
	private static boolean reflectionBroken;

	private TouchControllerBridge() {
	}

	public static void setController(TouchGuiController controller) {
		TouchControllerBridge.controller = controller;
	}

	/** True if TouchController (a version this mod understands) is present. */
	public static boolean isWaylandPlatformAvailable() {
		String resource = WAYLAND_PLATFORM_CLASS.replace('.', '/') + ".class";
		ClassLoader loader = TouchControllerBridge.class.getClassLoader();
		return loader != null && loader.getResource(resource) != null;
	}

	/**
	 * Called by the mixin in {@code WaylandPlatform#pollEvent()} with every message
	 * TouchController polls from its native Wayland backend, on the client thread.
	 */
	public static void accept(Object message) {
		if (message == null || controller == null || reflectionBroken) {
			return;
		}

		Class<?> type = message.getClass();
		String name = type.getName();

		try {
			if (ADD_POINTER_MESSAGE.equals(name)) {
				if (indexGetter == null) {
					indexGetter = type.getMethod("getIndex");
					xGetter = type.getMethod("getX");
					yGetter = type.getMethod("getY");
				}

				int pointer = (Integer) indexGetter.invoke(message);
				float x = (Float) xGetter.invoke(message);
				float y = (Float) yGetter.invoke(message);
				controller.onPointerTracked(pointer, x, y);
			} else if (REMOVE_POINTER_MESSAGE.equals(name)) {
				if (indexGetter == null) {
					indexGetter = type.getMethod("getIndex");
				}

				controller.onPointerRemoved((Integer) indexGetter.invoke(message));
			} else if (CLEAR_POINTER_MESSAGE.equals(name)) {
				controller.onPointersCleared();
			}
		} catch (ReflectiveOperationException e) {
			reflectionBroken = true;
			TouchControllerGuiClient.LOGGER.error(
					"Cannot read TouchController pointer messages (incompatible TouchController version?), "
							+ "GUI touch input is disabled", e);
		} catch (Throwable t) {
			// Never let a broken screen take the game down because of a touch event.
			TouchControllerGuiClient.LOGGER.error("Error while handling a TouchController pointer message", t);
		}
	}
}
