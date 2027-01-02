package de.novaclient.ui.component;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.Window;
import de.novaclient.config.ClientSettings;
import de.novaclient.fx.SoundFx;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.render.UiScale;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

/** Base of all NOVA screens: own units, overlays, tooltips and the opening and closing animation. */
public abstract class NovaScreen extends Screen {
	private static final float TOOLTIP_DELAY = 0.35F;

	/** The screen that was just closed keeps fading out while the game already continues. */
	private static NovaScreen leaving;
	private static long leavingFrame;

	protected final UiContext ui = new UiContext(this);
	protected final Anim opening = new Anim(0);
	private final List<Overlay> overlays = new ArrayList<>();
	private float unit = 1;
	private String tooltip;
	private float tooltipAge;
	private long cpuNanos;
	private int quads;

	protected NovaScreen(String title) {
		super(net.minecraft.network.chat.Component.literal(title));
	}

	/** Width and height of the window in menu units. */
	protected abstract void layout(float screenWidth, float screenHeight);

	protected abstract void draw(float screenWidth, float screenHeight);

	protected boolean blursGame() {
		return ClientSettings.INSTANCE.blur();
	}

	// Drawing

	@Override
	public final void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		if (minecraft.level == null) {
			// From the main menu there is no game behind it.
			renderPanorama(graphics, partialTick);
		}
		if (blursGame()) {
			renderBlurredBackground(graphics);
		}
	}

	@Override
	public final void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		opening.to(1, Anim.NORMAL);
		draw(graphics, true);
		graphics.requestCursor(ui.cursor());
	}

	private void draw(GuiGraphics graphics, boolean active) {
		long start = System.nanoTime();
		Window window = Minecraft.getInstance().getWindow();
		Minecraft client = Minecraft.getInstance();
		unit = UiScale.menu();
		float screenWidth = window.getWidth() / unit;
		float screenHeight = window.getHeight() / unit;
		double mouseX = client.mouseHandler.xpos() * window.getWidth() / Math.max(1, window.getScreenWidth()) / unit;
		double mouseY = client.mouseHandler.ypos() * window.getHeight() / Math.max(1, window.getScreenHeight()) / unit;

		Canvas canvas = ui.canvas();
		canvas.begin(graphics, unit);
		ui.startFrame(mouseX, mouseY);
		overlays.removeIf(Overlay::isGone);
		boolean blocked = !active || overlays.stream().anyMatch(overlay -> !overlay.isClosing());
		boolean before = blocked ? ui.hideMouse() : true;
		layout(screenWidth, screenHeight);
		draw(screenWidth, screenHeight);
		ui.restoreMouse(before && active);
		for (int i = 0; i < overlays.size(); i++) {
			Overlay overlay = overlays.get(i);
			boolean top = active && !overlay.isClosing() && isTop(i);
			boolean state = top ? true : ui.hideMouse();
			overlay.render(ui);
			ui.restoreMouse(top || state);
		}
		drawTooltip(canvas, (float) mouseX, (float) mouseY, screenWidth, screenHeight);
		if (active) {
			Toasts.render(canvas, screenWidth, screenHeight);
		}
		quads = canvas.quads();
		canvas.end();
		cpuNanos = System.nanoTime() - start;
	}

	private boolean isTop(int index) {
		for (int i = index + 1; i < overlays.size(); i++) {
			if (!overlays.get(i).isClosing()) {
				return false;
			}
		}
		return true;
	}

	private void drawTooltip(Canvas canvas, float mouseX, float mouseY, float screenWidth, float screenHeight) {
		String text = ui.tooltip();
		if (text == null || !text.equals(tooltip)) {
			tooltip = text;
			tooltipAge = 0;
			return;
		}
		tooltipAge += AnimationManager.delta();
		if (tooltipAge < TOOLTIP_DELAY) {
			return;
		}
		float width = UiFont.MEDIUM.width(text, 10.5F) + 16;
		float x = Math.min(mouseX + 10, screenWidth - width - 6);
		float y = mouseY + 40 > screenHeight ? mouseY - 28 : mouseY + 16;
		canvas.save();
		canvas.opacity(Math.min(1, (tooltipAge - TOOLTIP_DELAY) * 9));
		canvas.shadow(x, y + 3, width, 22, 7, 10, 0x90000000);
		canvas.rect(x, y, width, 22, 7, ThemeManager.panel());
		canvas.outline(x, y, width, 22, 7, canvas.hairline(), ThemeManager.LINE_STRONG);
		canvas.textCentered(UiFont.MEDIUM, 10.5F, text, x + 8, y + 11, ThemeManager.TEXT);
		canvas.restore();
	}

	/** Continues the closing animation of the last screen on top of the running game. */
	public static void renderLeaving(GuiGraphics graphics) {
		if (leaving == null) {
			return;
		}
		// Also stop when some frames were not drawn, for example because the HUD is hidden with F1.
		boolean interrupted = AnimationManager.frame() - leavingFrame > 2 || Minecraft.getInstance().screen != null;
		if (interrupted || leaving.opening.to(0, Anim.FAST) <= 0.02F) {
			leaving = null;
			return;
		}
		leavingFrame = AnimationManager.frame();
		leaving.draw(graphics, false);
	}

	/** Processor time of the last frame in nanoseconds (for the performance test). */
	public final long cpuNanos() {
		return cpuNanos;
	}

	public final int quads() {
		return quads;
	}

	/** Real pixels per menu unit. */
	public final float unit() {
		return unit;
	}

	/** Size of the whole screen in menu units. */
	public final float screenWidth() {
		return Minecraft.getInstance().getWindow().getWidth() / unit;
	}

	public final float screenHeight() {
		return Minecraft.getInstance().getWindow().getHeight() / unit;
	}

	// Overlays

	public final void open(Overlay overlay) {
		ui.input().focus(null);
		overlays.add(overlay);
	}

	public final boolean hasOverlay() {
		return topOverlay() != null;
	}

	public final Overlay topOverlay() {
		for (int i = overlays.size() - 1; i >= 0; i--) {
			if (!overlays.get(i).isClosing()) {
				return overlays.get(i);
			}
		}
		return null;
	}

	// Input

	protected boolean pressed(double mouseX, double mouseY, int button, boolean doubleClick) {
		return false;
	}

	protected boolean scrolled(double mouseX, double mouseY, double amount) {
		return false;
	}

	protected boolean typedKey(KeyEvent event) {
		return false;
	}

	protected void typedText(String text) {
	}

	private double toUnit(double guiPosition) {
		return guiPosition * Minecraft.getInstance().getWindow().getGuiScale() / unit;
	}

	@Override
	public final boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double x = toUnit(event.x());
		double y = toUnit(event.y());
		// A click anywhere ends typing; clicking the field itself focuses it again.
		ui.input().focus(null);
		Overlay overlay = topOverlay();
		if (overlay != null) {
			if (!overlay.mousePressed(ui, x, y, event.button()) && !overlay.contains(x, y)) {
				overlay.pressedOutside(ui);
			}
			return true;
		}
		pressed(x, y, event.button(), doubleClick);
		return true;
	}

	@Override
	public final boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
		if (ui.input().captured() != null) {
			ui.input().captured().mouseDragged(ui, toUnit(event.x()), toUnit(event.y()));
		}
		return true;
	}

	@Override
	public final boolean mouseReleased(MouseButtonEvent event) {
		Component captured = ui.input().captured();
		if (captured != null) {
			ui.input().capture(null);
			captured.mouseReleased(ui, toUnit(event.x()), toUnit(event.y()));
		}
		return true;
	}

	@Override
	public final boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
		Overlay overlay = topOverlay();
		if (overlay != null) {
			return overlay.mouseScrolled(toUnit(mouseX), toUnit(mouseY), vertical);
		}
		return scrolled(toUnit(mouseX), toUnit(mouseY), vertical);
	}

	@Override
	public final boolean keyPressed(KeyEvent event) {
		if (handleKey(event)) {
			ui.input().keyWasUsed();
		}
		return true;
	}

	private boolean handleKey(KeyEvent event) {
		if (ui.input().focused() != null && ui.input().focused().receiveKey(event)) {
			return true;
		}
		Overlay overlay = topOverlay();
		if (overlay != null) {
			if (!overlay.keyPressed(ui, event) && event.isEscape()) {
				overlay.close(ui);
			}
			return true;
		}
		if (typedKey(event)) {
			return true;
		}
		if (event.isEscape()) {
			onClose();
			return true;
		}
		return false;
	}

	@Override
	public final boolean charTyped(CharacterEvent event) {
		if (!ui.input().mayType() || !event.isAllowedChatCharacter()) {
			return true;
		}
		if (ui.input().focused() != null) {
			ui.input().focused().receiveText(event.codepointAsString());
		} else if (topOverlay() == null) {
			typedText(event.codepointAsString());
		}
		return true;
	}

	// Life cycle

	protected Screen parent() {
		return null;
	}

	@Override
	public void onClose() {
		SoundFx.menu("close");
		ui.input().focus(null);
		if (parent() == null && minecraft.level != null && AnimationManager.enabled()) {
			leaving = this;
			leavingFrame = AnimationManager.frame();
		}
		minecraft.setScreen(parent());
	}

	@Override
	public void removed() {
		// An open list may have changed something only for trying; closing it takes that back
		for (Overlay overlay : List.copyOf(overlays)) {
			if (!overlay.isClosing()) {
				overlay.close(ui);
			}
		}
		ui.input().focus(null);
	}

	@Override
	public final boolean isPauseScreen() {
		return false;
	}
}
