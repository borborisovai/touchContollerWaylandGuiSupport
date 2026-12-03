package io.github.borborisovai.tcgui.input;

/**
 * How many items a long press selects, the way Bedrock does it: the bar starts at one item and
 * fills on its own while the finger rests, and a sideways movement of the finger adjusts the
 * number directly (from then on the bar no longer fills on its own, so the finger has the last word).
 *
 * <p>No Minecraft here, only arithmetic - time is passed in by the caller.</p>
 */
public final class StackSplitSelection {
	/** The bar fills from one item to the whole stack in at most this many seconds ... */
	private static final double FILL_SECONDS_FOR_WHOLE_STACK = 4.0D;
	/** ... but never faster than this, so that small stacks stay controllable. */
	private static final double MIN_FILL_ITEMS_PER_SECOND = 4.0D;
	/** Scaled pixels of sideways travel before the finger takes over from the automatic fill. */
	private static final double SLIDE_THRESHOLD = 6.0D;
	/** Sliding across this many scaled pixels spans the whole stack, ... */
	private static final double SLIDE_PIXELS_PER_STACK = 96.0D;
	/** ... with at least this many pixels per item so that small stacks are not too twitchy. */
	private static final double MIN_SLIDE_PIXELS_PER_ITEM = 2.0D;

	private int total;
	private int selected;
	private double restX;
	private boolean sliding;
	private double slideOriginX;
	private int slideOriginSelected;

	/** A long press on a stack of {@code total} items began with the finger at {@code restX}. */
	public void start(int total, double restX) {
		this.total = Math.max(1, total);
		this.selected = 1;
		this.restX = restX;
		this.sliding = false;
	}

	/** The finger rests on the slot; {@code millis} is how long the bar has been up. */
	public int rest(double millis) {
		if (!sliding) {
			selected = clamp(1 + (int) Math.floor(millis / 1000.0D * fillItemsPerSecond()));
		}
		return selected;
	}

	/** The finger moved to {@code x}; the first significant sideways movement freezes the fill. */
	public int move(double x, double millis) {
		if (!sliding && Math.abs(x - restX) >= SLIDE_THRESHOLD) {
			// The slide starts from whatever the fill has reached so far - computed while the fill is still on.
			slideOriginSelected = rest(millis);
			sliding = true;
			slideOriginX = x;
		}
		if (sliding) {
			selected = clamp(slideOriginSelected + (int) Math.round((x - slideOriginX) / slidePixelsPerItem()));
		} else {
			rest(millis);
		}
		return selected;
	}

	public void stop() {
		total = 0;
		selected = 0;
	}

	public boolean isActive() {
		return total > 0;
	}

	public int total() {
		return total;
	}

	public int selected() {
		return selected;
	}

	private double fillItemsPerSecond() {
		return Math.max(MIN_FILL_ITEMS_PER_SECOND, total / FILL_SECONDS_FOR_WHOLE_STACK);
	}

	private double slidePixelsPerItem() {
		return Math.max(MIN_SLIDE_PIXELS_PER_ITEM, SLIDE_PIXELS_PER_STACK / total);
	}

	private int clamp(int value) {
		return Math.max(1, Math.min(value, total));
	}
}
