package io.github.borborisovai.tcgui.input;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Exercises the touch &rarr; mouse state machine against a recording {@link GuiMouseTarget},
 * without any Minecraft class involved.
 */
class TouchGuiControllerTest {
	private static final TouchSettings DEFAULT_SETTINGS =
			new TouchSettings(true, true, true, 1.0F, 0, false, 8.0D, true, true, true, true, 500, true);

	private final FakeTarget target = new FakeTarget();
	private TouchGuiController controller;

	@BeforeEach
	void setUp() {
		target.events.clear();
		target.screen = new Object();
		target.overlay = false;
		target.failOnPress = false;
		target.splittable = false;
		controller = new TouchGuiController(target, DEFAULT_SETTINGS);
	}

	@Test
	void touchDownMovesAndReleasesLikeAMouse() {
		controller.onPointerTracked(1, 0.5f, 0.25f);

		assertEquals(List.of(
				"cursor 0.5 0.25",
				"press 200.0 50.0 0"), target.events);

		controller.onPointerTracked(1, 0.75f, 0.25f);

		assertEquals(List.of(
				"cursor 0.5 0.25",
				"press 200.0 50.0 0",
				"cursor 0.75 0.25",
				"move 300.0 50.0",
				"drag 300.0 50.0 0 100.0 0.0"), target.events);

		controller.onPointerRemoved(1);

		assertEquals(List.of(
				"cursor 0.5 0.25",
				"press 200.0 50.0 0",
				"cursor 0.75 0.25",
				"move 300.0 50.0",
				"drag 300.0 50.0 0 100.0 0.0",
				"release 300.0 50.0 0"), target.events);
	}

	@Test
	void untouchedFingerDoesNotProduceADrag() {
		controller.onPointerTracked(1, 0.5f, 0.5f);
		controller.onPointerTracked(1, 0.5f, 0.5f);

		// The cursor update is idempotent, but a finger that did not move must not drag.
		assertEquals(List.of(
				"cursor 0.5 0.5",
				"press 200.0 100.0 0",
				"cursor 0.5 0.5"), target.events);
	}

	@Test
	void jitterOfATapDoesNotBecomeADrag() {
		controller.onPointerTracked(1, 0.5f, 0.5f);
		// 1/64 of the width = 6.25 scaled px, below the 8 px threshold: only the hover follows the finger.
		controller.onPointerTracked(1, 0.515625f, 0.5f);
		controller.onPointerRemoved(1);

		assertEquals(List.of(
				"cursor 0.5 0.5",
				"press 200.0 100.0 0",
				"cursor 0.515625 0.5",
				"move 206.25 100.0",
				"release 206.25 100.0 0"), target.events);
	}

	@Test
	void dragStartsAtTheThresholdAndCarriesTheWholeMovement() {
		controller.onPointerTracked(1, 0.5f, 0.5f);
		assertTrue(controller.isPressing());
		controller.onPointerTracked(1, 0.515625f, 0.5f);
		// 12.5 px away from the press: the drag starts and reports the whole distance travelled so far.
		controller.onPointerTracked(1, 0.53125f, 0.5f);
		controller.onPointerTracked(1, 0.546875f, 0.5f);
		controller.onPointerRemoved(1);
		assertFalse(controller.isPressing());

		assertEquals(List.of(
				"cursor 0.5 0.5",
				"press 200.0 100.0 0",
				"cursor 0.515625 0.5",
				"move 206.25 100.0",
				"cursor 0.53125 0.5",
				"move 212.5 100.0",
				"drag 212.5 100.0 0 12.5 0.0",
				"cursor 0.546875 0.5",
				"move 218.75 100.0",
				"drag 218.75 100.0 0 6.25 0.0",
				"release 218.75 100.0 0"), target.events);
	}

	@Test
	void dragThresholdCanBeDisabled() {
		controller = new TouchGuiController(target,
				new TouchSettings(true, true, true, 1.0F, 0, false, 0.0D, true, true, true, true, 500, true));

		controller.onPointerTracked(1, 0.5f, 0.5f);
		controller.onPointerTracked(1, 0.515625f, 0.5f);

		assertEquals("drag 206.25 100.0 0 6.25 0.0", target.events.get(target.events.size() - 1));
	}

	@Test
	void settingsCanBeChangedWhileRunning() {
		controller.updateSettings(new TouchSettings(false, true, true, 1.0F, 0, false, 8.0D, true, true, true, true, 500, true));
		controller.onPointerTracked(1, 0.5f, 0.5f);
		controller.onPointerRemoved(1);
		assertEquals(List.of(), target.events);

		controller.updateSettings(new TouchSettings(true, true, true, 1.0F, 2, false, 8.0D, true, true, true, true, 500, true));
		controller.onPointerTracked(2, 0.5f, 0.5f);
		assertEquals("press 200.0 100.0 2", target.events.get(target.events.size() - 1));
	}

	@Test
	void nothingHappensWithoutAnOpenScreen() {
		target.screen = null;

		controller.onPointerTracked(1, 0.5f, 0.5f);
		controller.onPointerRemoved(1);

		assertEquals(List.of(), target.events);
	}

	@Test
	void overlayBlocksInput() {
		target.overlay = true;

		controller.onPointerTracked(1, 0.5f, 0.5f);

		assertEquals(List.of(), target.events);
	}

	/** The finger that opened the screen (a TouchController button) must not click inside it. */
	@Test
	void fingerThatWasAlreadyDownWhenTheScreenAppearsIsIgnored() {
		target.screen = null;
		controller.onPointerTracked(1, 0.5f, 0.5f);

		target.screen = new Object();
		controller.onPointerTracked(1, 0.5f, 0.5f);
		controller.onPointerTracked(1, 0.7f, 0.5f);
		controller.onPointerRemoved(1);

		assertEquals(List.of(), target.events);
		assertTrue(controller.getPointers().isEmpty());
	}

	@Test
	void secondFingerScrolls() {
		controller.onPointerTracked(1, 0.5f, 0.5f);
		controller.onPointerTracked(2, 0.5f, 0.5f);
		controller.onPointerTracked(2, 0.5f, 0.75f);

		assertEquals(List.of(
				"cursor 0.5 0.5",
				"press 200.0 100.0 0",
				// a quarter of the window height (200 px) = 50 scaled px = 2.5 wheel notches
				"scroll 200.0 100.0 0.0 2.5"), target.events);
	}

	@Test
	void secondFingerCanScrollBackAndForth() {
		controller.onPointerTracked(1, 0.5f, 0.5f);
		controller.onPointerTracked(2, 0.5f, 0.5f);
		controller.onPointerTracked(2, 0.5f, 0.375f);

		assertEquals("scroll 200.0 100.0 0.0 -1.25", target.events.get(target.events.size() - 1));
	}

	@Test
	void twoFingerScrollCanBeDisabled() {
		controller = new TouchGuiController(target,
				new TouchSettings(true, true, false, 1.0F, 0, false, 8.0D, true, true, true, true, 500, true));

		controller.onPointerTracked(1, 0.5f, 0.5f);
		controller.onPointerTracked(2, 0.5f, 0.5f);
		controller.onPointerTracked(2, 0.5f, 0.75f);

		assertEquals(List.of(
				"cursor 0.5 0.5",
				"press 200.0 100.0 0"), target.events);
	}

	@Test
	void virtualCursorMovementCanBeDisabled() {
		controller = new TouchGuiController(target,
				new TouchSettings(true, false, true, 1.0F, 0, false, 8.0D, true, true, true, true, 500, true));

		controller.onPointerTracked(1, 0.5f, 0.5f);

		assertEquals(List.of("press 200.0 100.0 0"), target.events);
		assertNull(target.cursorX);
	}

	@Test
	void releaseIsSkippedWhenTheScreenWasReplaced() {
		controller.onPointerTracked(1, 0.5f, 0.5f);
		target.screen = new Object();

		controller.onPointerRemoved(1);

		assertEquals(List.of(
				"cursor 0.5 0.5",
				"press 200.0 100.0 0"), target.events);
	}

	@Test
	void clientTickForgetsAScreenThatWasClosed() {
		controller.onPointerTracked(1, 0.5f, 0.5f);
		target.screen = null;
		controller.onClientTick();

		// The finger is still down: moving it must not click anything.
		controller.onPointerTracked(1, 0.6f, 0.5f);
		controller.onPointerRemoved(1);

		assertEquals(List.of(
				"cursor 0.5 0.5",
				"press 200.0 100.0 0"), target.events);
	}

	@Test
	void clearingThePointersReleasesAndForgetsThem() {
		controller.onPointerTracked(1, 0.5f, 0.5f);

		controller.onPointersCleared();
		assertEquals(List.of(
				"cursor 0.5 0.5",
				"press 200.0 100.0 0",
				"release 200.0 100.0 0"), target.events);
		assertTrue(controller.getPointers().isEmpty());

		// A new touch of the same id is a fresh press again.
		controller.onPointerTracked(1, 0.5f, 0.5f);
		assertEquals("press 200.0 100.0 0", target.events.get(target.events.size() - 1));
	}

	@Test
	void disabledModDoesNothing() {
		controller = new TouchGuiController(target,
				new TouchSettings(false, true, true, 1.0F, 0, false, 8.0D, true, true, true, true, 500, true));

		controller.onPointerTracked(1, 0.5f, 0.5f);
		controller.onPointerRemoved(1);

		assertEquals(List.of(), target.events);
	}

	@Test
	void clickButtonIsClampedToWhatGlfwKnows() {
		controller = new TouchGuiController(target,
				new TouchSettings(true, false, true, 1.0F, 9, false, 8.0D, true, true, true, true, 500, true));

		controller.onPointerTracked(1, 0.5f, 0.5f);

		assertEquals("press 200.0 100.0 2", target.events.get(0));
	}

	@Test
	void coordinatesOutsideTheWindowAreClamped() {
		controller.onPointerTracked(1, 4.0f, -2.0f);

		assertEquals("press 400.0 0.0 0", target.events.get(1));
	}

	@Test
	void aBrokenScreenMustNotBreakTheMod() {
		target.failOnPress = true;

		assertDoesNotThrow(() -> controller.onPointerTracked(1, 0.5f, 0.5f));
		assertDoesNotThrow(() -> controller.onPointerRemoved(1));
	}

	/** Bedrock's long press: the finger rests on a stack, no click goes out, the split bar takes over. */
	@Test
	void longPressOnAStackSplitsItInsteadOfClicking() {
		target.splittable = true;

		controller.onPointerTracked(1, 0.5f, 0.5f);
		for (int i = 0; i < 9; i++) {
			controller.onClientTick();
		}
		assertEquals(List.of("cursor 0.5 0.5"), target.events);

		controller.onClientTick();
		controller.onPointerTracked(1, 0.625f, 0.5f);
		assertTrue(controller.isSplitting());
		controller.onPointerRemoved(1);

		assertEquals(List.of(
				"cursor 0.5 0.5",
				"splitStart 200.0 100.0",
				"splitMove 250.0 100.0",
				"splitFinish"), target.events);
		assertFalse(controller.isSplitting());
	}

	/** A finger that lifts before the long press simply tapped: press and release go out together. */
	@Test
	void aFingerReleasedBeforeTheLongPressIsATap() {
		target.splittable = true;

		controller.onPointerTracked(1, 0.5f, 0.5f);
		controller.onPointerTracked(1, 0.515625f, 0.5f);
		controller.onPointerRemoved(1);

		assertEquals(List.of(
				"cursor 0.5 0.5",
				"cursor 0.515625 0.5",
				"move 206.25 100.0",
				"press 200.0 100.0 0",
				"release 206.25 100.0 0"), target.events);
	}

	/** A finger that starts dragging before the long press drags: the press goes out where the finger landed. */
	@Test
	void aDragBeforeTheLongPressPressesWhereTheFingerLanded() {
		target.splittable = true;

		controller.onPointerTracked(1, 0.5f, 0.5f);
		controller.onPointerTracked(1, 0.53125f, 0.5f);
		for (int i = 0; i < 20; i++) {
			controller.onClientTick();
		}
		controller.onPointerRemoved(1);

		assertEquals(List.of(
				"cursor 0.5 0.5",
				"cursor 0.53125 0.5",
				"press 200.0 100.0 0",
				"move 212.5 100.0",
				"drag 212.5 100.0 0 12.5 0.0",
				"release 212.5 100.0 0"), target.events);
	}

	@Test
	void longPressNeedsASplittableStack() {
		target.splittable = true;
		controller.onPointerTracked(1, 0.5f, 0.5f);
		assertEquals("200.0 100.0", target.lastSplitQuery);

		controller.onPointerRemoved(1);
		target.events.clear();
		target.splittable = false;
		controller.onPointerTracked(1, 0.5f, 0.5f);
		assertEquals("press 200.0 100.0 0", target.events.get(1));
	}

	@Test
	void longPressCanBeDisabled() {
		controller = new TouchGuiController(target,
				new TouchSettings(true, true, true, 1.0F, 0, false, 8.0D, true, true, true, false, 500, true));
		target.splittable = true;

		controller.onPointerTracked(1, 0.5f, 0.5f);
		assertEquals("press 200.0 100.0 0", target.events.get(1));
	}

	/** The delay is measured in client ticks (50 ms), rounded up. */
	@Test
	void longPressDelayIsRoundedUpToWholeTicks() {
		controller = new TouchGuiController(target,
				new TouchSettings(true, true, true, 1.0F, 0, false, 8.0D, true, true, true, true, 510, true));
		target.splittable = true;

		controller.onPointerTracked(1, 0.5f, 0.5f);
		for (int i = 0; i < 10; i++) {
			controller.onClientTick();
		}
		assertEquals(List.of("cursor 0.5 0.5"), target.events);

		controller.onClientTick();
		assertEquals("splitStart 200.0 100.0", target.events.get(1));
	}

	@Test
	void closingTheScreenDropsTheSplit() {
		target.splittable = true;
		controller.onPointerTracked(1, 0.5f, 0.5f);
		for (int i = 0; i < 10; i++) {
			controller.onClientTick();
		}

		target.screen = null;
		controller.onClientTick();
		controller.onPointerRemoved(1);

		assertEquals(List.of("cursor 0.5 0.5", "splitStart 200.0 100.0", "splitCancel"), target.events);
		assertFalse(controller.isSplitting());
	}

	/** Records every call the controller makes, and can simulate a throwing screen. */
	private static final class FakeTarget implements GuiMouseTarget {
		private final List<String> events = new ArrayList<>();
		private Object screen = new Object();
		private boolean overlay;
		private boolean failOnPress;
		private boolean splittable;
		private String lastSplitQuery;
		private Double cursorX;
		private Double cursorY;

		@Override
		public Object currentScreen() {
			return screen;
		}

		@Override
		public boolean overlayActive() {
			return overlay;
		}

		@Override
		public double scaledWidth() {
			return 400.0D;
		}

		@Override
		public double scaledHeight() {
			return 200.0D;
		}

		@Override
		public void moveCursor(double normX, double normY) {
			cursorX = normX;
			cursorY = normY;
			events.add("cursor " + normX + " " + normY);
		}

		@Override
		public void press(double x, double y, int button) {
			if (failOnPress) {
				throw new IllegalStateException("screen exploded");
			}
			events.add("press " + x + " " + y + " " + button);
		}

		@Override
		public void move(double x, double y) {
			events.add("move " + x + " " + y);
		}

		@Override
		public void drag(double x, double y, int button, double deltaX, double deltaY) {
			events.add("drag " + x + " " + y + " " + button + " " + deltaX + " " + deltaY);
		}

		@Override
		public void release(double x, double y, int button) {
			events.add("release " + x + " " + y + " " + button);
		}

		@Override
		public void scroll(double x, double y, double horizontalAmount, double verticalAmount) {
			events.add("scroll " + x + " " + y + " " + horizontalAmount + " " + verticalAmount);
		}

		@Override
		public boolean canSplitAt(double x, double y) {
			lastSplitQuery = x + " " + y;
			return splittable;
		}

		@Override
		public void splitStart(double x, double y) {
			events.add("splitStart " + x + " " + y);
		}

		@Override
		public void splitMove(double x, double y) {
			events.add("splitMove " + x + " " + y);
		}

		@Override
		public void splitFinish() {
			events.add("splitFinish");
		}

		@Override
		public void splitCancel() {
			events.add("splitCancel");
		}
	}
}
