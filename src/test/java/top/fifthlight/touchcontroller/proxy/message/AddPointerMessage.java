package top.fifthlight.touchcontroller.proxy.message;

/**
 * Test double for TouchController's Kotlin data class. Only the JVM contract matters for
 * {@code TouchControllerBridge}: the class name plus {@code getIndex()}/{@code getX()}/{@code getY()}.
 */
public final class AddPointerMessage {
	private final int index;
	private final float x;
	private final float y;

	public AddPointerMessage(int index, float x, float y) {
		this.index = index;
		this.x = x;
		this.y = y;
	}

	public int getIndex() {
		return index;
	}

	public float getX() {
		return x;
	}

	public float getY() {
		return y;
	}
}
