package top.fifthlight.touchcontroller.proxy.message;

/** Test double for TouchController's Kotlin data class {@code RemovePointerMessage}. */
public final class RemovePointerMessage {
	private final int index;

	public RemovePointerMessage(int index) {
		this.index = index;
	}

	public int getIndex() {
		return index;
	}
}
