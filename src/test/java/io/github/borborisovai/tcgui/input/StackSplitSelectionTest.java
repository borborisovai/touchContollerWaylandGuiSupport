package io.github.borborisovai.tcgui.input;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StackSplitSelectionTest {
	private final StackSplitSelection selection = new StackSplitSelection();

	@Test
	void fillsFromOneItemWhileTheFingerRests() {
		selection.start(64, 100.0D);

		assertEquals(1, selection.rest(0.0D));
		// 64 items fill in 4 s = 16 per second
		assertEquals(9, selection.rest(500.0D));
		assertEquals(64, selection.rest(4000.0D));
		assertEquals(64, selection.rest(9000.0D));
	}

	@Test
	void smallStacksDoNotFillFasterThanFourItemsASecond() {
		selection.start(8, 100.0D);

		assertEquals(1, selection.rest(0.0D));
		assertEquals(3, selection.rest(500.0D));
		assertEquals(8, selection.rest(2000.0D));
	}

	@Test
	void aSidewaysMovementTakesOverFromTheFill() {
		selection.start(64, 100.0D);
		assertEquals(9, selection.rest(500.0D));

		// 4 px is jitter: the fill goes on
		assertEquals(17, selection.move(104.0D, 1000.0D));

		// 12 px starts the slide from whatever the fill has reached (21 after 1.25 s), 2 px per item
		assertEquals(21, selection.move(112.0D, 1250.0D));
		assertEquals(27, selection.move(124.0D, 5000.0D));
		assertEquals(5, selection.move(80.0D, 5000.0D));
	}

	@Test
	void theSelectionStaysWithinTheStack() {
		selection.start(4, 100.0D);

		assertEquals(1, selection.move(120.0D, 0.0D));
		assertEquals(4, selection.move(400.0D, 0.0D));
		assertEquals(1, selection.move(-400.0D, 0.0D));
	}

	@Test
	void stoppingEndsTheSelection() {
		selection.start(64, 100.0D);
		assertTrue(selection.isActive());
		assertEquals(64, selection.total());

		selection.stop();

		assertFalse(selection.isActive());
		assertEquals(0, selection.total());
	}
}
