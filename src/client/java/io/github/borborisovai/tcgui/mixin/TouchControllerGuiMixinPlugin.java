package io.github.borborisovai.tcgui.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Keeps the config loadable when TouchController is absent or has changed internally: the
 * TouchController mixin is simply skipped instead of failing the whole config.
 *
 * <p>Class existence is checked through the class loader's resources instead of
 * {@code Class.forName}, so no target class is loaded (and therefore not "loaded too early")
 * while mixins are being set up.</p>
 */
public final class TouchControllerGuiMixinPlugin implements IMixinConfigPlugin {
	private static final String TOUCH_CONTROLLER_PACKAGE = "top.fifthlight.";

	@Override
	public void onLoad(String mixinPackage) {
	}

	@Override
	public String getRefMapperConfig() {
		return null;
	}

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		if (!targetClassName.startsWith(TOUCH_CONTROLLER_PACKAGE)) {
			// Vanilla (or another mod's) target: leave it to Mixin.
			return true;
		}

		return isClassPresent(targetClassName);
	}

	@Override
	public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
	}

	@Override
	public List<String> getMixins() {
		return null;
	}

	@Override
	public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}

	@Override
	public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}

	private static boolean isClassPresent(String className) {
		String resource = className.replace('.', '/') + ".class";
		ClassLoader loader = TouchControllerGuiMixinPlugin.class.getClassLoader();
		return loader != null && loader.getResource(resource) != null;
	}
}
