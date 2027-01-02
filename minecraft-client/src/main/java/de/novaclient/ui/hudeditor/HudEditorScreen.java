package de.novaclient.ui.hudeditor;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import de.novaclient.Modules;
import de.novaclient.NovaClient;
import de.novaclient.module.HudModule;
import de.novaclient.ui.HudRoom;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.clickgui.ClickGuiScreen;
import de.novaclient.ui.component.Button;
import de.novaclient.ui.component.Component;
import de.novaclient.ui.component.Dialog;
import de.novaclient.ui.component.Glow;
import de.novaclient.ui.component.NovaScreen;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/** Move, resize, show and hide the displays while the game keeps running behind them. */
public final class HudEditorScreen extends NovaScreen {
	private static final float HANDLE = 4.5F;

	private static boolean grid = true;
	private static boolean guides = true;

	private final ClickGuiScreen menu;
	private final ElementListPanel elements = new ElementListPanel(this);
	private final Button elementsButton = new Button(Icon.LAYERS, "Anzeigen", Button.Style.NORMAL, this::toggleList);
	private final Button gridButton = Button.icon(Icon.GRID, "Raster: rastet an Linien ein", () -> grid = !grid);
	private final Button guidesButton = Button.icon(Icon.ALIGN, "Hilfslinien: rastet an Rändern, Mitte und anderen Anzeigen ein", () -> guides = !guides);
	private final Button tidyButton = Button.icon("wand-sparkles", "Aufräumen: schiebt Anzeigen auseinander, die sich überdecken", this::tidy);
	private final Button undoButton = Button.icon("history", "Rückgängig (Strg+Z)", this::undo);
	private final Button resetButton = Button.icon(Icon.RESET, "Layout zurücksetzen", this::askReset);
	private final Button doneButton = new Button(Icon.CHECK, "Fertig", Button.Style.PRIMARY, this::onClose);

	private final Button smaller = new Button(null, "−", Button.Style.NORMAL, () -> resize(-0.05));
	private final Button larger = new Button(null, "+", Button.Style.NORMAL, () -> resize(0.05));
	private final Button settings = Button.icon(Icon.SETTINGS, "Einstellungen", this::openSettings);
	private final Button hide = Button.icon(Icon.EYE_OFF, "Ausblenden", this::hideSelected);

	private final Handle handle = new Handle();
	private final Anim toolbar = new Anim(1);
	private boolean listOpen;
	private HudModule selected;
	private HudModule highlighted;
	private boolean dragging;
	private float guideX = Float.NaN;
	private float guideY = Float.NaN;
	private float bubbleX;
	private float bubbleY;
	private float bubbleWidth;
	/** What the layout looked like before the last changes. */
	private final Deque<Map<HudModule, double[]>> history = new ArrayDeque<>();

	public HudEditorScreen(ClickGuiScreen menu) {
		super("NOVA HUD-Editor");
		this.menu = menu;
	}

	@Override
	protected Screen parent() {
		return menu;
	}

	@Override
	protected boolean blursGame() {
		return false;
	}

	/** Remembers the layout before something changes. */
	void remember() {
		Map<HudModule, double[]> now = new IdentityHashMap<>();
		for (HudModule module : Modules.hud()) {
			now.put(module, new double[] {module.relativeX(), module.relativeY(), module.scale().get(), module.isEnabled() ? 1 : 0});
		}
		history.push(now);
		if (history.size() > 50) {
			history.removeLast();
		}
	}

	private void undo() {
		if (history.isEmpty()) {
			return;
		}
		history.pop().forEach((module, values) -> {
			module.setRelativePosition(values[0], values[1]);
			module.scale().set(values[2]);
			if (module.isEnabled() != values[3] > 0) {
				module.setEnabled(values[3] > 0);
			}
		});
		NovaClient.config().changed();
	}

	private void tidy() {
		remember();
		List<float[]> taken = new ArrayList<>();
		int moved = 0;
		for (HudBox box : boxes()) {
			if (!box.module().takesRoom()) {
				continue;
			}
			float shift = HudRoom.shift(taken, box.x(), box.y(), box.width(), box.height(), screenHeight(), 6, box.y() + box.height() / 2 < screenHeight() / 2);
			if (Math.abs(shift) > 0.5F || box.module().isAtHome() && HudBox.ROOM.getOrDefault(box.module(), 0F) != 0) {
				box.moveTo(box.x(), box.y() + shift, screenWidth(), screenHeight());
				moved++;
			}
			taken.add(new float[] {box.x(), box.y() + shift, box.width(), box.height()});
		}
		NovaClient.config().changed();
		Toasts.success("Aufgeräumt", moved == 0 ? "Es war schon alles ordentlich." : moved == 1 ? "Eine Anzeige hat Platz gemacht." : moved + " Anzeigen haben Platz gemacht.");
	}

	void highlight(HudModule module) {
		highlighted = module;
	}

	void select(HudModule module) {
		selected = module;
	}

	private void toggleList() {
		listOpen = !listOpen;
	}

	private void resize(double amount) {
		if (selected != null) {
			HudBox before = HudBox.of(selected, unit());
			selected.scale().set(selected.scale().get() + amount);
			HudBox after = HudBox.of(selected, unit());
			// Grows around its middle.
			after.moveTo(before.x() + (before.width() - after.width()) / 2, before.y() + (before.height() - after.height()) / 2, screenWidth(), screenHeight());
			NovaClient.config().changed();
		}
	}

	private void openSettings() {
		HudModule module = selected;
		onClose();
		menu.showModule(module);
	}

	private void hideSelected() {
		remember();
		selected.setEnabled(false);
		selected = null;
		NovaClient.config().changed();
	}

	private void askReset() {
		open(Dialog.question("Layout zurücksetzen?", "Alle Anzeigen kommen zurück an ihren Platz und in Normalgröße. Ein- und ausgeblendet bleibt, wie es ist.",
				"Zurücksetzen", true, text -> {
			remember();
			Modules.hud().forEach(HudModule::resetLayout);
			NovaClient.config().changed();
			Toasts.success("Layout zurückgesetzt", "Alle Anzeigen sind wieder am Platz.");
		}));
	}

	private List<HudBox> boxes() {
		List<HudBox> boxes = new ArrayList<>();
		List<float[]> taken = new ArrayList<>();
		HudBox.ROOM.clear();
		for (HudModule module : Modules.hud()) {
			if (module.isEnabled() && module.takesRoom() && !module.isAtHome()) {
				HudBox box = HudBox.of(module, unit());
				taken.add(new float[] {box.x(), box.y(), box.width(), box.height()});
			}
		}
		for (HudModule module : Modules.hud()) {
			if (!module.isEnabled()) {
				continue;
			}
			if (module.isAtHome() && module.takesRoom()) {
				HudBox box = HudBox.of(module, unit());
				float shift = HudRoom.shift(taken, box.x(), box.y(), box.width(), box.height(), screenHeight(), 5, module.relativeY() < 0.5);
				HudBox.ROOM.put(module, shift);
				taken.add(new float[] {box.x(), box.y() + shift, box.width(), box.height()});
			}
			boxes.add(HudBox.of(module, unit()));
		}
		return boxes;
	}

	private HudBox boxAt(double mouseX, double mouseY) {
		HudBox found = null;
		for (HudBox box : boxes()) {
			// The smallest one wins where displays overlap.
			if (box.contains(mouseX, mouseY) && (found == null || box.width() * box.height() < found.width() * found.height())) {
				found = box;
			}
		}
		return found;
	}

	// Drawing

	@Override
	protected void layout(float screenWidth, float screenHeight) {
		float barWidth = 24 + elementsButton.preferredWidth() + 5 * 34 + 22 + doneButton.preferredWidth();
		float left = (screenWidth - barWidth) / 2;
		float top = screenHeight - 62;
		float x = left + 8;
		elementsButton.setBounds(x, top + 7, elementsButton.preferredWidth(), 30);
		x += elementsButton.preferredWidth() + 10;
		for (Button button : List.of(gridButton, guidesButton, tidyButton, undoButton, resetButton)) {
			button.setBounds(x, top + 7, 30, 30);
			x += 34;
		}
		x += 8;
		doneButton.setBounds(x, top + 7, doneButton.preferredWidth(), 30);
		float listHeight = ElementListPanel.preferredHeight();
		float listWidth = Math.min(ElementListPanel.WIDTH, screenWidth - 20);
		elements.setBounds((screenWidth - listWidth) / 2, top - listHeight - 10, listWidth, listHeight);
	}

	@Override
	protected void draw(float screenWidth, float screenHeight) {
		Canvas canvas = ui.canvas();
		boolean listVisible = elements.animate(listOpen && !dragging);
		boolean overControls = ui.isOver(elementsButton.x() - 8, elementsButton.y() - 7, doneButton.x() + doneButton.width() + 8 - elementsButton.x() + 8, 44)
				|| listVisible && ui.isOver(elements) || overBubble();
		highlighted = null;

		canvas.save();
		canvas.opacity(opening.get());
		canvas.rect(0, 0, screenWidth, screenHeight, 0, 0x5C05060A);
		if (grid) {
			renderGrid(canvas, screenWidth, screenHeight);
		}
		List<HudBox> boxes = boxes();
		HudBox hovered = overControls || dragging ? null : boxAt(ui.mouseX(), ui.mouseY());
		for (HudBox box : boxes) {
			renderBox(canvas, box, hovered != null && hovered.module() == box.module());
		}
		renderGuides(canvas, screenWidth, screenHeight);
		if (hovered != null) {
			ui.cursor(CursorTypes.RESIZE_ALL);
		}
		HudBox active = selected != null && selected.isEnabled() ? HudBox.of(selected, unit()) : null;
		if (active != null) {
			renderSelection(canvas, active, screenWidth, screenHeight);
		}
		float bar = toolbar.to(dragging ? 0.12F : 1, Anim.NORMAL);
		canvas.opacity(bar);
		renderToolbar(canvas);
		if (listVisible) {
			elements.render(ui);
		}
		renderTitle(canvas, screenWidth);
		canvas.restore();
		if (highlighted != null && highlighted.isEnabled()) {
			HudBox box = HudBox.of(highlighted, unit());
			canvas.outline(box.x() - 3, box.y() - 3, box.width() + 6, box.height() + 6, 10, 1.5F, ThemeManager.primary());
		}
	}

	private void renderTitle(Canvas canvas, float screenWidth) {
		if (Modules.INFO_BAR.isEnabled() || selected != null) {
			return;
		}
		canvas.textMiddle(UiFont.MEDIUM, 11, "Ziehen: verschieben   ·   Ecken: größer   ·   Rechtsklick: ausblenden   ·   Umschalt: ohne Einrasten   ·   Strg+Z: zurück", screenWidth / 2, 22, ThemeManager.MUTED);
	}

	private static void renderGrid(Canvas canvas, float screenWidth, float screenHeight) {
		for (float x = Snapper.GRID; x < screenWidth; x += Snapper.GRID) {
			boolean strong = Math.round(x / Snapper.GRID) % 4 == 0;
			canvas.rect(x, 0, canvas.hairline(), screenHeight, 0, strong ? 0x16FFFFFF : 0x0AFFFFFF);
		}
		for (float y = Snapper.GRID; y < screenHeight; y += Snapper.GRID) {
			boolean strong = Math.round(y / Snapper.GRID) % 4 == 0;
			canvas.rect(0, y, screenWidth, canvas.hairline(), 0, strong ? 0x16FFFFFF : 0x0AFFFFFF);
		}
	}

	private void renderBox(Canvas canvas, HudBox box, boolean hovered) {
		Minecraft client = Minecraft.getInstance();
		if (box.module() == selected) {
			canvas.shadow(box.x() - 2, box.y() - 2, box.width() + 4, box.height() + 4, 9, 9, Colors.fade(ThemeManager.primary(), 0.35F));
		}
		canvas.save();
		canvas.translate(box.x(), box.y());
		canvas.scale(box.scale(), 0, 0);
		box.module().draw(canvas, client, box.width() / box.scale(), box.height() / box.scale(), true);
		canvas.restore();
		if (box.module() != selected) {
			canvas.outline(box.x() - 2, box.y() - 2, box.width() + 4, box.height() + 4, 9, canvas.hairline(),
					hovered ? Colors.fade(ThemeManager.primary(), 0.9F) : 0x30FFFFFF);
		}
	}

	private void renderGuides(Canvas canvas, float screenWidth, float screenHeight) {
		if (!dragging) {
			return;
		}
		if (!Float.isNaN(guideX)) {
			canvas.shadow(guideX - 0.5F, 0, 1, screenHeight, 0, 4, Colors.fade(ThemeManager.primary(), 0.6F));
			canvas.rect(guideX - 0.5F, 0, 1, screenHeight, 0, ThemeManager.primary());
		}
		if (!Float.isNaN(guideY)) {
			canvas.shadow(0, guideY - 0.5F, screenWidth, 1, 0, 4, Colors.fade(ThemeManager.primary(), 0.6F));
			canvas.rect(0, guideY - 0.5F, screenWidth, 1, 0, ThemeManager.primary());
		}
	}

	private void renderSelection(Canvas canvas, HudBox box, float screenWidth, float screenHeight) {
		float left = box.x() - 2;
		float top = box.y() - 2;
		float right = box.x() + box.width() + 2;
		float bottom = box.y() + box.height() + 2;
		canvas.outline(left, top, right - left, bottom - top, 6, 1.4F, ThemeManager.primary());
		for (int corner = 0; corner < 4; corner++) {
			float cornerX = corner % 2 == 0 ? left : right;
			float cornerY = corner < 2 ? top : bottom;
			boolean over = Math.abs(ui.mouseX() - cornerX) < HANDLE + 4 && Math.abs(ui.mouseY() - cornerY) < HANDLE + 4;
			if (over) {
				ui.cursor(CursorTypes.RESIZE_ALL);
			}
			canvas.circle(cornerX, cornerY, over ? HANDLE + 1 : HANDLE, 0xFFFFFFFF);
			canvas.circle(cornerX, cornerY, over ? HANDLE - 1 : HANDLE - 1.6F, ThemeManager.primary());
		}

		String name = selected.name();
		String size = Math.round(selected.scale().get() * 100) + " %";
		float nameWidth = UiFont.SEMIBOLD.width(name, 11);
		bubbleWidth = nameWidth + 20 + 26 + 42 + 26 + 8 + 26 + 26 + 8;
		bubbleX = Math.max(6, Math.min(screenWidth - bubbleWidth - 6, box.x() + box.width() / 2 - bubbleWidth / 2));
		bubbleY = box.y() > 46 ? box.y() - 42 : bottom + 10;
		if (bubbleY + 32 > screenHeight) {
			bubbleY = Math.max(6, box.y() + 10);
		}
		if (dragging) {
			distances(canvas, box, screenWidth, screenHeight);
			return;
		}
		canvas.shadow(bubbleX, bubbleY + 6, bubbleWidth, 32, 10, 18, 0x90000000);
		canvas.rect(bubbleX, bubbleY, bubbleWidth, 32, 10, Colors.fade(ThemeManager.background(), 0.96F));
		canvas.outline(bubbleX, bubbleY, bubbleWidth, 32, 10, canvas.hairline(), ThemeManager.LINE_STRONG);
		float middle = bubbleY + 16;
		canvas.textCentered(UiFont.SEMIBOLD, 11, name, bubbleX + 11, middle, ThemeManager.TEXT);
		float x = bubbleX + nameWidth + 20;
		smaller.setBounds(x, bubbleY + 4, 24, 24);
		canvas.textMiddle(UiFont.MEDIUM, 10.5F, size, x + 47, middle, ThemeManager.MUTED);
		larger.setBounds(x + 70, bubbleY + 4, 24, 24);
		settings.setBounds(x + 102, bubbleY + 4, 24, 24);
		hide.setBounds(x + 128, bubbleY + 4, 24, 24);
		for (Button button : List.of(smaller, larger, settings, hide)) {
			button.render(ui);
		}
	}

	/** Thin lines to the nearest edges with the distance on them. */
	private void distances(Canvas canvas, HudBox box, float screenWidth, float screenHeight) {
		float middleX = box.x() + box.width() / 2;
		float middleY = box.y() + box.height() / 2;
		boolean toLeft = middleX < screenWidth / 2;
		boolean toTop = middleY < screenHeight / 2;
		float fromX = toLeft ? 0 : box.x() + box.width() + 2;
		float wide = toLeft ? box.x() - 2 : screenWidth - fromX;
		float fromY = toTop ? 0 : box.y() + box.height() + 2;
		float high = toTop ? box.y() - 2 : screenHeight - fromY;
		int line = Colors.fade(ThemeManager.accent(1), 0.8F);
		if (wide > 4) {
			canvas.rect(fromX, middleY - 0.5F, wide, 1, 0, line);
			label(canvas, String.valueOf(Math.round(wide)), fromX + wide / 2, middleY);
		}
		if (high > 4) {
			canvas.rect(middleX - 0.5F, fromY, 1, high, 0, line);
			label(canvas, String.valueOf(Math.round(high)), middleX, fromY + high / 2);
		}
		label(canvas, selected.name() + "   " + Math.round(box.x()) + " × " + Math.round(box.y()) + "   " + Math.round(selected.scale().get() * 100) + " %", middleX,
				box.y() > 30 ? box.y() - 16 : box.y() + box.height() + 16);
	}

	private static void label(Canvas canvas, String text, float middleX, float middleY) {
		float wide = UiFont.SEMIBOLD.width(text, 9.5F) + 12;
		canvas.rect(middleX - wide / 2, middleY - 8, wide, 16, 8, 0xF0101119);
		canvas.outline(middleX - wide / 2, middleY - 8, wide, 16, 8, canvas.hairline(), Colors.fade(ThemeManager.accent(1), 0.6F));
		canvas.textMiddle(UiFont.SEMIBOLD, 9.5F, text, middleX, middleY, 0xFFFFFFFF);
	}

	private boolean overBubble() {
		return selected != null && ui.isOver(bubbleX, bubbleY, bubbleWidth, 32);
	}

	private void renderToolbar(Canvas canvas) {
		float left = elementsButton.x() - 8;
		float top = elementsButton.y() - 7;
		float width = doneButton.x() + doneButton.width() + 8 - left;
		canvas.shadow(left, top + 8, width, 44, 14, 26, 0xA0000000);
		canvas.rect(left, top, width, 44, 14, Colors.fade(ThemeManager.background(), 0.95F));
		Glow.aurora(canvas, left, top, width, 44, 14, 1.4F);
		canvas.outline(left, top, width, 44, 14, canvas.hairline(), ThemeManager.LINE_STRONG);
		elementsButton.render(ui);
		gridButton.active(grid).render(ui);
		guidesButton.active(guides).render(ui);
		tidyButton.render(ui);
		undoButton.disabled(history.isEmpty()).render(ui);
		resetButton.render(ui);
		canvas.rect(resetButton.x() + 37, top + 13, 1, 18, 0, ThemeManager.LINE_STRONG);
		doneButton.render(ui);
	}

	// Input

	@Override
	protected boolean pressed(double mouseX, double mouseY, int button, boolean doubleClick) {
		for (Button candidate : List.of(elementsButton, gridButton, guidesButton, tidyButton, undoButton, resetButton, doneButton)) {
			if (candidate.mousePressed(ui, mouseX, mouseY, button)) {
				return true;
			}
		}
		if (listOpen && elements.mousePressed(ui, mouseX, mouseY, button)) {
			return true;
		}
		if (selected != null && selected.isEnabled()) {
			for (Button candidate : List.of(smaller, larger, settings, hide)) {
				if (candidate.mousePressed(ui, mouseX, mouseY, button)) {
					return true;
				}
			}
			if (overBubble()) {
				return true;
			}
			if (handle.grabCorner(mouseX, mouseY)) {
				remember();
				ui.capture(handle);
				return true;
			}
		}
		HudBox box = boxAt(mouseX, mouseY);
		selected = box == null ? null : box.module();
		if (box == null) {
			listOpen = false;
			return true;
		}
		if (button == 1) {
			hideSelected();
			return true;
		}
		if (doubleClick) {
			openSettings();
			return true;
		}
		remember();
		handle.grabBox(box, mouseX, mouseY);
		ui.capture(handle);
		return true;
	}

	@Override
	protected boolean scrolled(double mouseX, double mouseY, double amount) {
		HudBox box = boxAt(mouseX, mouseY);
		if (box != null) {
			selected = box.module();
			resize(Math.signum(amount) * 0.05);
		}
		return true;
	}

	@Override
	protected boolean typedKey(KeyEvent event) {
		if (NovaClient.menuKey().matches(event)) {
			onClose();
			return true;
		}
		if (event.isCycleFocus()) {
			List<HudBox> boxes = boxes();
			if (!boxes.isEmpty()) {
				List<HudModule> modules = boxes.stream().map(HudBox::module).toList();
				selected = modules.get(Math.floorMod(modules.indexOf(selected) + (event.hasShiftDown() ? -1 : 1), modules.size()));
			}
			return true;
		}
		if (event.key() == GLFW.GLFW_KEY_Z && event.hasControlDown()) {
			undo();
			return true;
		}
		if (selected == null || !selected.isEnabled()) {
			return false;
		}
		float step = event.hasShiftDown() ? 10 : 1;
		switch (event.key()) {
			case GLFW.GLFW_KEY_LEFT -> nudge(-step, 0);
			case GLFW.GLFW_KEY_RIGHT -> nudge(step, 0);
			case GLFW.GLFW_KEY_UP -> nudge(0, -step);
			case GLFW.GLFW_KEY_DOWN -> nudge(0, step);
			case GLFW.GLFW_KEY_EQUAL, GLFW.GLFW_KEY_KP_ADD, GLFW.GLFW_KEY_RIGHT_BRACKET, GLFW.GLFW_KEY_PAGE_UP -> resize(0.05);
			case GLFW.GLFW_KEY_MINUS, GLFW.GLFW_KEY_KP_SUBTRACT, GLFW.GLFW_KEY_SLASH, GLFW.GLFW_KEY_PAGE_DOWN -> resize(-0.05);
			case GLFW.GLFW_KEY_DELETE, GLFW.GLFW_KEY_BACKSPACE -> hideSelected();
			case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> openSettings();
			case GLFW.GLFW_KEY_ESCAPE -> selected = null;
			default -> {
				return false;
			}
		}
		return true;
	}

	private void nudge(float deltaX, float deltaY) {
		HudBox box = HudBox.of(selected, unit());
		box.moveTo(box.x() + deltaX, box.y() + deltaY, screenWidth(), screenHeight());
		NovaClient.config().changed();
	}

	/** Follows the mouse while a display is moved or resized. */
	private final class Handle extends Component {
		private float grabX;
		private float grabY;
		/** 0 to 3 for a corner, -1 while moving. */
		private int corner;
		private float fixedX;
		private float fixedY;

		private void grabBox(HudBox box, double mouseX, double mouseY) {
			corner = -1;
			grabX = (float) mouseX - box.x();
			grabY = (float) mouseY - box.y();
		}

		private boolean grabCorner(double mouseX, double mouseY) {
			HudBox box = HudBox.of(selected, unit());
			for (int i = 0; i < 4; i++) {
				boolean leftSide = i % 2 == 0;
				boolean topSide = i < 2;
				float cornerX = leftSide ? box.x() - 2 : box.x() + box.width() + 2;
				float cornerY = topSide ? box.y() - 2 : box.y() + box.height() + 2;
				if (Math.abs(mouseX - cornerX) < HANDLE + 4 && Math.abs(mouseY - cornerY) < HANDLE + 4) {
					corner = i;
					fixedX = leftSide ? box.x() + box.width() : box.x();
					fixedY = topSide ? box.y() + box.height() : box.y();
					return true;
				}
			}
			return false;
		}

		@Override
		public void render(UiContext context) {
		}

		@Override
		public void mouseDragged(UiContext context, double mouseX, double mouseY) {
			if (selected == null) {
				return;
			}
			dragging = true;
			HudBox box = HudBox.of(selected, unit());
			if (corner < 0) {
				move(box, (float) mouseX - grabX, (float) mouseY - grabY);
			} else {
				stretch(box, Math.abs((float) mouseX - fixedX), Math.abs((float) mouseY - fixedY));
			}
		}

		private void move(HudBox box, float x, float y) {
			boolean free = Minecraft.getInstance().hasShiftDown();
			List<HudBox> others = boxes().stream().filter(other -> other.module() != selected).toList();
			Snapper.Result across = Snapper.snap(x, box.width(), screenWidth(),
					others.stream().map(other -> new float[] {other.x(), other.width()}).toList(), guides && !free, grid && !free);
			Snapper.Result down = Snapper.snap(y, box.height(), screenHeight(),
					others.stream().map(other -> new float[] {other.y(), other.height()}).toList(), guides && !free, grid && !free);
			guideX = across.guide();
			guideY = down.guide();
			box.moveTo(across.position(), down.position(), screenWidth(), screenHeight());
		}

		private void stretch(HudBox box, float newWidth, float newHeight) {
			guideX = Float.NaN;
			guideY = Float.NaN;
			double factor = Math.max(newWidth / box.width(), newHeight / box.height());
			selected.scale().set(selected.scale().get() * factor);
			HudBox after = HudBox.of(selected, unit());
			after.moveTo(corner % 2 == 0 ? fixedX - after.width() : fixedX, corner < 2 ? fixedY - after.height() : fixedY, screenWidth(), screenHeight());
		}

		@Override
		public void mouseReleased(UiContext context, double mouseX, double mouseY) {
			if (dragging) {
				NovaClient.config().changed();
			} else if (!history.isEmpty()) {
				// Only a click, nothing to take back
				history.pop();
			}
			dragging = false;
			guideX = Float.NaN;
			guideY = Float.NaN;
		}
	}

	// Positions in menu units, used by the in-game test

	public float[] boxOf(HudModule module) {
		HudBox box = HudBox.of(module, unit());
		return new float[] {box.x(), box.y(), box.width(), box.height()};
	}

	public float[] listButtonCenter() {
		return elementsButton.center();
	}

	public float[] entryCenter(HudModule module) {
		return elements.entryCenter(module);
	}

	public float[] resetButtonCenter() {
		return resetButton.center();
	}
}
