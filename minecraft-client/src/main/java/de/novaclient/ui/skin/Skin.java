package de.novaclient.ui.skin;

import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.platform.Window;
import de.novaclient.Modules;
import de.novaclient.NovaClient;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractMountInventoryScreen;
import net.minecraft.client.gui.screens.inventory.CartographyTableScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.LoomScreen;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.inventory.MerchantResultSlot;
import net.minecraft.world.inventory.NonInteractiveResultSlot;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/** Draws the parts of Minecraft's own interface. Every picture of the game that has a replacement here is left out. */
public final class Skin {
	static final Canvas CANVAS = new Canvas();
	private static final Map<Long, Anim> STATES = new HashMap<>();
	private static Screen screen;
	private static float mouseX;
	private static float mouseY;
	private static boolean inToast;
	private static int edge;
	private static long edgeFrame = -10;
	private static long blurFrame = -1;

	private Skin() {
	}

	// Entry points for the mixins

	/** A whole picture from the sprite sheet. Returns false if the game should draw it. */
	public static boolean sprite(GuiGraphics graphics, Identifier sprite, int x, int y, int width, int height, int color) {
		return part(graphics, sprite, 0, 0, x, y, width, height, width, height, color);
	}

	/** The same when only a part is shown, as for bars that fill up. */
	public static boolean part(GuiGraphics graphics, Identifier sprite, int u, int v, int x, int y, int width, int height, int fullWidth, int fullHeight, int color) {
		if (!Modules.GUI_THEME.isEnabled() || width <= 0 || height <= 0 || !sprite.getNamespace().equals("minecraft")) {
			return false;
		}
		String path = sprite.getPath();
		int slash = path.indexOf('/');
		if (slash < 0) {
			return false;
		}
		try {
			String name = path.substring(slash + 1);
			float alpha = (color >>> 24) / 255F;
			return switch (path.substring(0, slash)) {
				case "widget" -> Modules.GUI_THEME.windows() && Widgets.widget(graphics, name, x, y, width, height, alpha);
				case "popup" -> Modules.GUI_THEME.windows() && Widgets.popup(graphics, x, y, width, height);
				case "tooltip" -> Modules.GUI_THEME.tooltips() && Widgets.tooltip(graphics, name, x, y, width, height);
				case "container", "recipe_book" -> Modules.GUI_THEME.containers() && (Widgets.container(graphics, name, x, y, width, height)
						|| Widgets.repaint(graphics, sprite, name, u, v, x, y, width, height, fullWidth, fullHeight, color));
				case "advancements" -> Modules.GUI_THEME.containers() && Widgets.advancement(graphics, name, x, y, width, height);
				case "hud" -> Bars.hud(graphics, name, x, y, width, height, fullWidth, fullHeight, alpha);
				case "boss_bar" -> Modules.GUI_THEME.toasts() && Bars.boss(graphics, name, x, y, width, height, fullWidth);
				case "toast" -> Modules.GUI_THEME.toasts() && Widgets.toast(graphics, name, x, y, width, height);
				default -> false;
			};
		} catch (RuntimeException exception) {
			failed(exception);
			return false;
		}
	}

	/** A picture that is a file of its own. */
	public static boolean texture(GuiGraphics graphics, Identifier texture, int left, int right, int top, int bottom) {
		if (!Modules.GUI_THEME.isEnabled() || !texture.getNamespace().equals("minecraft") || !texture.getPath().startsWith("textures/gui/")) {
			return false;
		}
		try {
			String name = texture.getPath().substring(13);
			if (Modules.GUI_THEME.containers() && name.equals("recipe_book.png")) {
				window(begin(graphics), left, top, right - left, bottom - top);
				return false;
			}
			return Modules.GUI_THEME.windows() && Widgets.background(graphics, name, left, top, right - left, bottom - top);
		} catch (RuntimeException exception) {
			failed(exception);
			return false;
		}
	}

	/** True if this picture is a window whose gray plate must go. */
	public static boolean isPlate(Identifier texture) {
		if (!Modules.GUI_THEME.containers() || !texture.getNamespace().equals("minecraft")) {
			return false;
		}
		String path = texture.getPath();
		return path.startsWith("textures/gui/container/") || path.equals("textures/gui/recipe_book.png") || path.equals("textures/gui/advancements/window.png");
	}

	/** Dark letters were made for light windows. */
	public static int text(int color) {
		if (!Modules.GUI_THEME.isEnabled()) {
			return color;
		}
		int letters = color & 0xFFFFFF;
		int alpha = color & 0xFF000000;
		if (letters == 0x404040 && Modules.GUI_THEME.containers()) {
			return alpha | ThemeManager.TEXT & 0xFFFFFF;
		}
		if (letters == 0x685E4A && Modules.GUI_THEME.containers()) {
			return alpha | 0xC9BFA6;
		}
		if (inToast && letters == 0x500050) {
			return alpha | Colors.mix(accent(0), 0xFFFFFFFF, 0.35F) & 0xFFFFFF;
		}
		if (inToast && letters == 0xFFFF00) {
			return alpha | 0xFFD36B;
		}
		return inToast && letters == 0 ? alpha | 0xE4E4EE : color;
	}

	/** The plate of an inventory, before the game draws the rest of it. */
	public static void plate(GuiGraphics graphics, AbstractContainerScreen<?> window, int left, int top, int width, int height) {
		if (!Modules.GUI_THEME.containers()) {
			return;
		}
		try {
			Canvas canvas = begin(graphics);
			window(canvas, left, top, width, height);
			switch (window) {
				case EnchantmentScreen unused -> well(canvas, left + 59, top + 13, 110, 59);
				case StonecutterScreen unused -> well(canvas, left + 51, top + 14, 66, 56);
				case LoomScreen unused -> well(canvas, left + 59, top + 12, 58, 58);
				default -> {
				}
			}
			if (window instanceof InventoryScreen) {
				well(canvas, left + 25, top + 7, 51, 72);
			} else if (window instanceof AbstractMountInventoryScreen<?>) {
				well(canvas, left + 25, top + 17, 54, 54);
			} else if (window instanceof CreativeModeInventoryScreen creative && creative.isInventoryOpen()) {
				well(canvas, left + 72, top + 5, 34, 45);
			}
			canvas.end();
		} catch (RuntimeException exception) {
			failed(exception);
		}
	}

	/** The slots cover what is left of the old ones. */
	public static void slots(GuiGraphics graphics, AbstractContainerScreen<?> window, int left, int top) {
		if (!Modules.GUI_THEME.containers()) {
			return;
		}
		try {
			Canvas canvas = begin(graphics);
			Player player = Minecraft.getInstance().player;
			for (Slot slot : window.getMenu().slots) {
				if (!slot.isActive()) {
					continue;
				}
				boolean result = slot instanceof ResultSlot || slot instanceof FurnaceResultSlot || slot instanceof MerchantResultSlot || slot instanceof NonInteractiveResultSlot
						|| window instanceof StonecutterScreen && slot.index == 1 || window instanceof LoomScreen && slot.index == 3 || window instanceof CartographyTableScreen && slot.index == 2;
				float more = result ? 4 : 0;
				slot(canvas, left + slot.x - 1 - more, top + slot.y - 1 - more, 18 + 2 * more, result ? 1 : 0);
				if (player != null && slot.container == player.getInventory() && slot.getContainerSlot() == player.getInventory().getSelectedSlot()) {
					canvas.gradientX(left + slot.x + 3, top + slot.y + 15.6F, 10, 1.2F, 0.6F, accent(0), accent(1));
				}
			}
			canvas.end();
		} catch (RuntimeException exception) {
			failed(exception);
		}
	}

	/** The game behind an open window. Returns false if the game should darken it itself. */
	public static boolean dim(GuiGraphics graphics, int width, int height) {
		if (!Modules.GUI_THEME.containers()) {
			return false;
		}
		if (Modules.GUI_THEME.blur() && blurFrame != AnimationManager.frame()) {
			blurFrame = AnimationManager.frame();
			graphics.blurBeforeThisStratum();
		}
		Canvas canvas = begin(graphics);
		canvas.gradientY(0, 0, width, height, 0, 0x6605060A, 0x9905060A);
		canvas.end();
		return true;
	}

	/** The edge of the next item info takes this color. */
	public static void rarity(ItemStack stack) {
		Integer paint = stack.getRarity().color().getColor();
		edge = stack.getRarity() == Rarity.COMMON || paint == null ? 0 : 0xFF000000 | paint;
		edgeFrame = AnimationManager.frame();
	}

	static int tooltipEdge() {
		return AnimationManager.frame() - edgeFrame <= 1 ? edge : 0;
	}

	static void failed(RuntimeException exception) {
		NovaClient.LOGGER.error("The interface theme failed, switching it off", exception);
		Modules.GUI_THEME.setEnabled(false);
	}

	// Shared helpers

	/** Starts drawing at the place and with the clipping the game uses right now. */
	static Canvas begin(GuiGraphics graphics) {
		Minecraft client = Minecraft.getInstance();
		if (client.screen != screen || STATES.size() > 800) {
			screen = client.screen;
			STATES.clear();
		}
		inToast = false;
		CANVAS.beginInside(graphics);
		Window window = client.getWindow();
		mouseX = (float) (client.mouseHandler.xpos() * window.getGuiScaledWidth() / Math.max(1, window.getScreenWidth())) - graphics.pose().m20();
		mouseY = (float) (client.mouseHandler.ypos() * window.getGuiScaledHeight() / Math.max(1, window.getScreenHeight())) - graphics.pose().m21();
		return CANVAS;
	}

	static void toastBegins() {
		inToast = true;
	}

	static int accent(float offset) {
		return Modules.GUI_THEME.accent(offset);
	}

	/** Glides between off and on for the widget at this place. */
	static float state(GuiGraphics graphics, int x, int y, int width, int height, int which, boolean on) {
		long left = Math.round(x + graphics.pose().m20()) & 0x3FFF;
		long top = Math.round(y + graphics.pose().m21()) & 0x3FFF;
		long key = left << 46 | top << 32 | (long) (width & 0x3FFF) << 18 | (long) (height & 0x3FFF) << 4 | which;
		return STATES.computeIfAbsent(key, unused -> new Anim(on ? 1 : 0)).to(on, Anim.FAST);
	}

	static float radius(float height) {
		return Math.min(Modules.GUI_THEME.corners(), height * 0.42F);
	}

	static int glass(float alpha) {
		return Colors.fade(ThemeManager.background(), Modules.GUI_THEME.opacity() * alpha);
	}

	/** A window: shadow, dark glass, light in two corners and a fine edge. */
	static void window(Canvas canvas, float x, float y, float width, float height) {
		float radius = Modules.GUI_THEME.corners() + 2;
		canvas.shadow(x - 1, y + 5, width + 2, height, radius, 14, 0x90000000);
		canvas.shadow(x + 10, y + 2, width - 20, height - 4, radius, 18, Colors.fade(accent(0), 0.10F));
		canvas.rect(x, y, width, height, radius, glass(1));
		canvas.spot(x, y, width, height, radius, 0, x, y, width * 0.7F, Colors.fade(accent(0), 0.16F));
		canvas.spot(x, y, width, height, radius, 0, x + width, y + height, width * 0.7F, Colors.fade(accent(1), 0.12F));
		canvas.outlineGradient(x, y, width, height, radius, canvas.hairline(), Colors.fade(Colors.mix(accent(0), 0xFFFFFFFF, 0.3F), 0.55F), 0x24FFFFFF);
		light(canvas, x, y, width, height, radius, 70, 0.5F);
	}

	/** A sunken area inside a window. */
	static void well(Canvas canvas, float x, float y, float width, float height) {
		float radius = Modules.GUI_THEME.corners() * 0.7F;
		canvas.rect(x, y, width, height, radius, 0x66000000);
		canvas.outline(x, y, width, height, radius, canvas.hairline(), 0x1CFFFFFF);
	}

	static void slot(Canvas canvas, float x, float y, float size, float strength) {
		float radius = Modules.GUI_THEME.corners() * 0.55F;
		canvas.rect(x, y, size, size, radius, Colors.mix(ThemeManager.background(), strength > 0 ? accent(0) : 0xFFFFFFFF, strength > 0 ? 0.14F : 0.055F));
		canvas.outline(x, y, size, size, radius, canvas.hairline(), strength > 0 ? Colors.fade(accent(0), 0.55F) : 0x1AFFFFFF);
	}

	/** Brightens the edge, and a little the surface, where the mouse is. */
	static void light(Canvas canvas, float x, float y, float width, float height, float radius, float reach, float strength) {
		if (!Modules.GUI_THEME.light() || Minecraft.getInstance().screen == null) {
			return;
		}
		canvas.spot(x, y, width, height, radius, canvas.hairline() * 1.5F, mouseX, mouseY, reach, Colors.fade(Colors.mix(accent(0), 0xFFFFFFFF, 0.55F), strength));
		canvas.spot(x, y, width, height, radius, 0, mouseX, mouseY, reach, Colors.fade(0xFFFFFFFF, 0.05F * strength));
	}

	/** The chosen line of a list. */
	public static boolean selection(GuiGraphics graphics, int x, int y, int width, int height) {
		if (!Modules.GUI_THEME.windows()) {
			return false;
		}
		Canvas canvas = begin(graphics);
		float radius = Modules.GUI_THEME.corners() * 0.8F;
		canvas.gradientX(x, y, width, height, radius, Colors.fade(accent(0), 0.34F), Colors.fade(accent(1), 0.10F));
		canvas.outlineGradient(x, y, width, height, radius, canvas.hairline(), accent(0), Colors.fade(accent(1), 0.3F));
		canvas.end();
		return true;
	}

	/** The glass behind the chat. */
	public static void chat(GuiGraphics graphics, int x, int y, int width, int height, float strength) {
		Canvas canvas = begin(graphics);
		float radius = 6;
		canvas.shadow(x + 2, y + 3, width - 4, height - 2, radius, 8, Colors.fade(0xFF000000, 0.35F * strength));
		canvas.rect(x, y - 3, width, height + 6, radius, Colors.fade(ThemeManager.background(), strength));
		canvas.spot(x, y - 3, width, height + 6, radius, 0, x, y + height, 120, Colors.fade(accent(0), 0.22F * strength));
		canvas.outlineGradient(x, y - 3, width, height + 6, radius, canvas.hairline(), Colors.fade(accent(0), 0.5F * strength), Colors.fade(0xFFFFFFFF, 0.12F * strength));
		canvas.gradientY(x + 1.5F, y + 2, 1.6F, height - 4, 0.8F, Colors.fade(accent(0), strength), Colors.fade(accent(1), strength));
		canvas.end();
	}

	/** A canvas for a few own things on a screen of the game. End it with {@link Canvas#end()}. */
	public static Canvas canvas(GuiGraphics graphics) {
		return begin(graphics);
	}
}
