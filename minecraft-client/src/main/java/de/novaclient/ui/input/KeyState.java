package de.novaclient.ui.input;

import com.mojang.blaze3d.platform.InputConstants;
import de.novaclient.module.Module;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import org.lwjgl.glfw.GLFW;

/** Which keys are physically held down, also while a menu is open. Fed by the keyboard mixin. */
public final class KeyState {
	private static final IntOpenHashSet DOWN = new IntOpenHashSet();
	private static final Int2LongOpenHashMap SINCE = new Int2LongOpenHashMap();
	private static long presses;

	private KeyState() {
	}

	public static void set(int key, boolean down) {
		if (down) {
			if (DOWN.add(key)) {
				SINCE.put(key, ++presses);
			}
		} else {
			DOWN.remove(key);
		}
	}

	public static boolean isDown(int key) {
		return key != Module.NO_KEY && DOWN.contains(key);
	}

	/** True if the first key was pressed after the second one. */
	public static boolean isNewer(int key, int other) {
		return SINCE.get(key) > SINCE.get(other);
	}

	/** Short name for the menu. */
	public static String name(int key) {
		return switch (key) {
			case Module.NO_KEY -> "Keine";
			case GLFW.GLFW_KEY_RIGHT_SHIFT -> "Shift R";
			case GLFW.GLFW_KEY_LEFT_SHIFT -> "Shift L";
			case GLFW.GLFW_KEY_LEFT_ALT -> "Alt L";
			case GLFW.GLFW_KEY_RIGHT_ALT -> "Alt R";
			case GLFW.GLFW_KEY_LEFT_CONTROL -> "Strg L";
			case GLFW.GLFW_KEY_RIGHT_CONTROL -> "Strg R";
			case GLFW.GLFW_KEY_SPACE -> "Leertaste";
			case GLFW.GLFW_KEY_ENTER -> "Enter";
			case GLFW.GLFW_KEY_TAB -> "Tab";
			case GLFW.GLFW_KEY_CAPS_LOCK -> "Feststell";
			default -> InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName().getString();
		};
	}
}
