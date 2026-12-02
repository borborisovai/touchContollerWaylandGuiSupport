package io.github.borborisovai.tcgui.input;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import top.fifthlight.touchcontroller.proxy.message.AddPointerMessage;
import top.fifthlight.touchcontroller.proxy.message.ClearPointerMessage;
import top.fifthlight.touchcontroller.proxy.message.RemovePointerMessage;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/**
 * Checks the reflection contract with TouchController's message classes. The test doubles in
 * {@code top.fifthlight.touchcontroller.proxy.message} have the same fully qualified names and
 * the same getters as TouchController's Kotlin data classes, so the bridge cannot tell them
 * apart from the real thing.
 */
class TouchControllerBridgeTest {
	private final RecordingHandler handler = new RecordingHandler();

	@BeforeEach
	void setUp() {
		handler.events.clear();
		TouchControllerBridge.setHandler(handler);
	}

	@Test
	void decodesAddPointerMessage() {
		TouchControllerBridge.accept(new AddPointerMessage(7, 0.25f, 0.75f));

		assertEquals(List.of("track 7 0.25 0.75"), handler.events);
	}

	@Test
	void decodesRemovePointerMessage() {
		TouchControllerBridge.accept(new RemovePointerMessage(7));

		assertEquals(List.of("remove 7"), handler.events);
	}

	@Test
	void decodesClearPointerMessage() {
		TouchControllerBridge.accept(ClearPointerMessage.INSTANCE);

		assertEquals(List.of("clear"), handler.events);
	}

	/** Regression test: the getters of both message types must not be mixed up. */
	@Test
	void addFollowedByRemoveUsesTheMatchingGetter() {
		TouchControllerBridge.accept(new AddPointerMessage(3, 0.1f, 0.2f));
		TouchControllerBridge.accept(new RemovePointerMessage(3));

		assertEquals(List.of("track 3 0.1 0.2", "remove 3"), handler.events);
	}

	@Test
	void removeFollowedByAddUsesTheMatchingGetter() {
		TouchControllerBridge.accept(new RemovePointerMessage(3));
		TouchControllerBridge.accept(new AddPointerMessage(3, 0.1f, 0.2f));

		assertEquals(List.of("remove 3", "track 3 0.1 0.2"), handler.events);
	}

	@Test
	void ignoresNullAndUnknownMessages() {
		TouchControllerBridge.accept(null);
		TouchControllerBridge.accept(new Object());
		TouchControllerBridge.accept("not a pointer message");

		assertEquals(List.of(), handler.events);
	}

	@Test
	void doesNotThrowWithoutHandler() {
		TouchControllerBridge.setHandler(null);

		assertDoesNotThrow(() -> TouchControllerBridge.accept(new AddPointerMessage(1, 0.5f, 0.5f)));
	}

	@Test
	void waylandPlatformIsNotOnTheTestClasspath() {
		// TouchController is a runtime dependency only, so the probe must not find it here.
		assertFalse(TouchControllerBridge.isWaylandPlatformAvailable());
	}

	private static final class RecordingHandler implements PointerEventHandler {
		private final List<String> events = new ArrayList<>();

		@Override
		public void onPointerTracked(int pointer, float normX, float normY) {
			events.add("track " + pointer + " " + normX + " " + normY);
		}

		@Override
		public void onPointerRemoved(int pointer) {
			events.add("remove " + pointer);
		}

		@Override
		public void onPointersCleared() {
			events.add("clear");
		}
	}
}
