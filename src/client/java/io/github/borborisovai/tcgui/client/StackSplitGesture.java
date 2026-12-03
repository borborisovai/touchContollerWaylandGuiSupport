package io.github.borborisovai.tcgui.client;

import io.github.borborisovai.tcgui.input.StackSplitSelection;
import io.github.borborisovai.tcgui.mixin.HandledScreenAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.Util;

/**
 * The long press of Bedrock on a stack, game side: the finger rests on a slot of a container GUI
 * and a bar appears above the slot (drawn by {@code StackSplitBarRenderer}) that says how many
 * items are selected - it fills on its own while the finger rests, a sideways movement of the
 * finger adjusts it, see {@link StackSplitSelection}. Lifting the finger takes that many items
 * onto the cursor; the next tap puts them somewhere else.
 *
 * <p>Java Edition has no "take n items" slot action, only what the mouse can do: left click takes
 * everything, right click takes half, right click with a held stack puts one item back. So the
 * chosen amount is reached by taking everything or half in one click and putting the difference
 * back one click at a time - at most {@code count / 2} plain clicks in the same frame, each one
 * exactly what a player could have clicked by hand.</p>
 */
public final class StackSplitGesture {
	private static final int LEFT = 0;
	private static final int RIGHT = 1;

	private final MinecraftGuiMouseTarget target;
	private final StackSplitSelection selection = new StackSplitSelection();

	private HandledScreenAccessor panel;
	private Slot slot;
	private double pressX;
	private double pressY;
	/** Top left corner of the slot on screen, for the renderer. */
	private int slotX;
	private int slotY;
	private long startedAt;
	/** The stack vanished before the rest became a long press: the touch is a plain click after all. */
	private boolean plainClick;

	StackSplitGesture(MinecraftGuiMouseTarget target) {
		this.target = target;
	}

	/** True when a long press at this position could split a stack: a container slot with two or more items, nothing held. */
	public boolean canStart(Object screen, double x, double y) {
		if (!(screen instanceof HandledScreenAccessor handled)) {
			return false;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null || !handled.touchcontrollergui$getHandler().getCursorStack().isEmpty()) {
			return false;
		}
		Slot slot = handled.touchcontrollergui$getSlotAt(x, y);
		return slot != null && slot.hasStack() && slot.getStack().getCount() > 1 && slot.canTakeItems(client.player);
	}

	/** The finger rested long enough at (x, y). */
	public void begin(Object screen, double x, double y) {
		cancel();
		pressX = x;
		pressY = y;

		if (!(screen instanceof HandledScreenAccessor handled)) {
			return;
		}
		Slot at = handled.touchcontrollergui$getSlotAt(x, y);
		if (at == null || !at.hasStack() || at.getStack().getCount() < 2
				|| !handled.touchcontrollergui$getHandler().getCursorStack().isEmpty()) {
			// The stack changed under the finger: the press is simply late, the release completes the click.
			plainClick = true;
			target.press(x, y, target.settings().clampedClickButton());
			return;
		}

		panel = handled;
		slot = at;
		slotX = handled.touchcontrollergui$getX() + at.x;
		slotY = handled.touchcontrollergui$getY() + at.y;
		startedAt = Util.getMeasuringTimeMs();
		selection.start(at.getStack().getCount(), x);
	}

	public void move(double x, double y) {
		if (selection.isActive()) {
			selection.move(x, Util.getMeasuringTimeMs() - startedAt);
		}
	}

	/** The finger was lifted: take the selected items, unless there is nothing left to take. */
	public void finish() {
		if (plainClick) {
			plainClick = false;
			target.release(pressX, pressY, target.settings().clampedClickButton());
			return;
		}
		if (!selection.isActive()) {
			return;
		}
		selection.rest(Util.getMeasuringTimeMs() - startedAt);

		ItemStack stack = slot.getStack();
		if (target.currentScreen() == panel && slot.hasStack() && stack.getCount() >= 2
				&& panel.touchcontrollergui$getHandler().getCursorStack().isEmpty()) {
			take(stack, Math.min(selection.selected(), stack.getCount()));
		}
		cancel();
	}

	public void cancel() {
		selection.stop();
		panel = null;
		slot = null;
		plainClick = false;
	}

	public boolean isActive() {
		return selection.isActive();
	}

	public int total() {
		return selection.total();
	}

	/** The number of items selected right now (the fill advances with time, so this is not constant while the finger rests). */
	public int selected() {
		return selection.rest(Util.getMeasuringTimeMs() - startedAt);
	}

	public int slotX() {
		return slotX;
	}

	public int slotY() {
		return slotY;
	}

	private void take(ItemStack stack, int wanted) {
		int count = stack.getCount();
		int half = (count + 1) / 2;

		if (!slot.canInsert(stack)) {
			// Nothing can be put back into this slot (crafting output, ...): half or everything are the only choices.
			click(Math.abs(wanted - half) <= Math.abs(wanted - count) ? RIGHT : LEFT);
		} else if (wanted >= count) {
			click(LEFT);
		} else if (wanted == half) {
			click(RIGHT);
		} else if (wanted > half) {
			click(LEFT);
			for (int i = 0; i < count - wanted; i++) {
				click(RIGHT);
			}
		} else {
			click(RIGHT);
			for (int i = 0; i < half - wanted; i++) {
				click(RIGHT);
			}
		}
	}

	private void click(int button) {
		target.press(pressX, pressY, button);
		target.release(pressX, pressY, button);
	}
}
