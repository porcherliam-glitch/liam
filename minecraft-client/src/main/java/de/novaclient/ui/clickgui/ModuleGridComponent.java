package de.novaclient.ui.clickgui;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import de.novaclient.config.ClientSettings;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Component;
import de.novaclient.ui.component.KeyNavigator;
import de.novaclient.ui.component.Scroller;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/** Title, filter buttons and the cards of the current category or search. */
final class ModuleGridComponent extends Component {
	private static final float PADDING = 18;
	private static final float GAP = 10;
	private static final float HEADER = 58;
	private static final float MIN_CARD = 222;

	private final ClickGuiScreen screen;
	private final MenuState state;
	private final Map<Module, ModuleCardComponent> cards = new HashMap<>();
	private final Set<Module> shownBefore = new HashSet<>();
	private final Scroller scroller = new Scroller();
	private final Map<ModuleFilter, Anim> chips = new EnumMap<>(ModuleFilter.class);
	private final Map<ModuleFilter, float[]> chipBounds = new EnumMap<>(ModuleFilter.class);
	private final Anim title = new Anim(0);
	private final Anim empty = new Anim(0);
	private List<Module> modules = List.of();
	private int version = -1;
	private boolean wasSearching;
	private int columns = 1;
	/** From one row to the next. */
	private float step = 98;
	private int cursor = -1;

	ModuleGridComponent(ClickGuiScreen screen, MenuState state) {
		this.screen = screen;
		this.state = state;
		for (ModuleFilter filter : ModuleFilter.values()) {
			chips.put(filter, new Anim(filter == state.filter() ? 1 : 0));
		}
	}

	ModuleCardComponent card(Module module) {
		return cards.computeIfAbsent(module, key -> new ModuleCardComponent(key, this));
	}

	List<Module> shown() {
		return modules;
	}

	float[] chipCenter(ModuleFilter filter) {
		float[] bounds = chipBounds.get(filter);
		return new float[] {bounds[0] + bounds[1] / 2, y + 30};
	}

	void open(Module module) {
		screen.openModule(module, false);
	}

	void openWithKey(Module module) {
		screen.openModule(module, true);
	}

	void selectFirst() {
		cursor = 0;
		scroller.toTop();
	}

	@Override
	public void render(UiContext ui) {
		modules = state.modules();
		if (version != state.version() || wasSearching != state.searching()) {
			version = state.version();
			wasSearching = state.searching();
			shownBefore.clear();
			scroller.toTop();
			title.set(0);
			cursor = -1;
		}
		cursor = Math.min(cursor, modules.size() - 1);
		int fresh = 0;
		for (Module module : modules) {
			if (!shownBefore.contains(module)) {
				card(module).appear(Math.min(14, fresh++) * 0.018F);
			}
		}
		shownBefore.clear();
		shownBefore.addAll(modules);

		renderTitle(ui);
		renderCards(ui);
	}

	private void renderTitle(UiContext ui) {
		Canvas canvas = ui.canvas();
		float appear = Anim.easeOut(title.to(1, Anim.NORMAL));
		String heading;
		String subtitle;
		if (state.searching()) {
			heading = "Suche";
			Category only = state.searchCategory();
			subtitle = modules.size() + " Treffer · " + (only == null ? "alle Kategorien" : "nur " + only.title());
		} else {
			long active = modules.stream().filter(Module::isEnabled).count();
			heading = state.category().title();
			subtitle = active == 0 ? state.category().description() : active + " von " + modules.size() + " aktiv  ·  " + state.category().description();
		}
		float chipLeft = state.searching() ? x + width - PADDING : renderChips(ui);
		float space = chipLeft - x - PADDING - 12;
		canvas.save();
		canvas.opacity(appear);
		canvas.translate((1 - appear) * -8, 0);
		int own = state.searching() || !ClientSettings.INSTANCE.colorful() ? Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.3F) : state.category().color();
		canvas.shadow(x + PADDING + 5, y + 19, 24, 24, 9, 12, Colors.fade(own, 0.28F));
		canvas.rect(x + PADDING, y + 14, 34, 34, 11, Colors.fade(own, 0.15F));
		canvas.outline(x + PADDING, y + 14, 34, 34, 11, canvas.hairline(), Colors.fade(own, 0.4F));
		canvas.icon(state.searching() ? Icon.SEARCH : state.category().icon(), x + PADDING + 17, y + 31, 19, own);
		canvas.textCentered(UiFont.SEMIBOLD, 17, UiFont.SEMIBOLD.fit(heading, 17, space - 44), x + PADDING + 44, y + 24, ThemeManager.TEXT);
		canvas.textCentered(UiFont.MEDIUM, 10.5F, UiFont.MEDIUM.fit(subtitle, 10.5F, space - 44), x + PADDING + 44, y + 41, ThemeManager.MUTED);
		canvas.restore();
	}

	/** Returns the left edge of the buttons. */
	private float renderChips(UiContext ui) {
		Canvas canvas = ui.canvas();
		ModuleFilter[] filters = ModuleFilter.values();
		float total = 6;
		for (ModuleFilter filter : filters) {
			total += UiFont.SEMIBOLD.width(filter.title(), 10.5F) + 22;
		}
		float left = x + width - PADDING - total;
		canvas.rect(left, y + 16, total, 28, 9, ThemeManager.SURFACE);
		canvas.outline(left, y + 16, total, 28, 9, canvas.hairline(), ThemeManager.LINE);
		float chipX = left + 3;
		for (ModuleFilter filter : filters) {
			float chipWidth = UiFont.SEMIBOLD.width(filter.title(), 10.5F) + 22;
			chipBounds.put(filter, new float[] {chipX, chipWidth});
			boolean over = ui.isOver(chipX, y + 16, chipWidth, 28);
			if (over) {
				ui.hand();
			}
			float strength = chips.get(filter).to(filter == state.filter(), Anim.NORMAL);
			canvas.rect(chipX, y + 19, chipWidth, 22, 7, Colors.fade(ThemeManager.primary(), 0.26F * strength));
			canvas.textMiddle(UiFont.SEMIBOLD, 10.5F, filter.title(), chipX + chipWidth / 2, y + 30,
					Colors.mix(over ? 0xFFCDCEDC : ThemeManager.MUTED, ThemeManager.TEXT, strength));
			chipX += chipWidth;
		}
		return left;
	}

	private void renderCards(UiContext ui) {
		Canvas canvas = ui.canvas();
		float top = y + HEADER;
		float viewHeight = height - HEADER;
		float space = width - 2 * PADDING;
		boolean list = ClientSettings.INSTANCE.asList();
		float cardHeight = ModuleCardComponent.height(list);
		float gap = list ? 6 : GAP;
		step = cardHeight + gap;
		columns = list ? 1 : Math.max(1, (int) ((space + GAP) / (MIN_CARD + GAP)));
		float cardWidth = (space - GAP * (columns - 1)) / columns;
		int rows = (modules.size() + columns - 1) / columns;
		scroller.setBounds(x, top, width - 5, viewHeight);
		float offset = scroller.update(rows * step + 10);

		canvas.pushClip(x, top, width, viewHeight);
		boolean mouse = ui.limitMouse(x, top, width, viewHeight);
		for (int i = 0; i < modules.size(); i++) {
			ModuleCardComponent card = card(modules.get(i));
			card.place(PADDING + i % columns * (cardWidth + GAP), 3 + i / columns * step, cardWidth, list);
			card.moveWithContent(x, top - offset);
			if (card.y() > top + viewHeight || card.y() + card.height() < top) {
				continue;
			}
			card.renderCard(ui, state.opened() == card.module(), state.searching());
			if (i == cursor) {
				KeyNavigator.ring(canvas, card);
			}
		}
		renderEmpty(ui, top, viewHeight);
		// Cards fade out softly at the upper edge while scrolling.
		float edge = Math.min(1, offset / 20);
		if (edge > 0) {
			canvas.gradientY(x, top, width, 16, 0, Colors.fade(ThemeManager.background(), 0.85F * edge), Colors.fade(ThemeManager.background(), 0));
		}
		ui.restoreMouse(mouse);
		canvas.popClip();
		scroller.render(ui);
	}

	private void renderEmpty(UiContext ui, float top, float viewHeight) {
		float visible = Anim.easeOut(empty.to(modules.isEmpty(), Anim.NORMAL));
		if (!modules.isEmpty()) {
			return;
		}
		Canvas canvas = ui.canvas();
		float centerX = x + width / 2;
		float centerY = top + viewHeight / 2 - 40;
		float drift = AnimationManager.enabled() ? (float) Math.sin(AnimationManager.time() * 1.2F) * 4 : 0;
		String headline = "Nichts gefunden";
		String hint = "Prüfe die Schreibweise oder suche nach einem anderen Wort.";
		if (!state.searching()) {
			headline = state.filter() == ModuleFilter.FAVORITES ? "Noch keine Favoriten" : "Hier ist nichts eingeschaltet";
			hint = state.filter() == ModuleFilter.FAVORITES ? "Klicke bei einem Modul auf den Stern." : "Schalte unter \"Alle\" ein Modul ein.";
		} else if (state.searchCategory() != null) {
			hint = "Klicke links noch einmal auf " + state.searchCategory().title() + ", um überall zu suchen.";
		}
		canvas.save();
		canvas.opacity(visible);
		canvas.shadow(centerX - 34, centerY - 34 + drift, 68, 68, 34, 46, Colors.fade(ThemeManager.primary(), 0.22F));
		canvas.iconGradient(Icon.EMPTY, centerX, centerY + drift, 116, ThemeManager.accent(0), ThemeManager.accent(1));
		canvas.textMiddle(UiFont.SEMIBOLD, 14, headline, centerX, centerY + 78, ThemeManager.TEXT);
		canvas.textMiddle(UiFont.MEDIUM, 10.5F, UiFont.MEDIUM.fit(hint, 10.5F, width - 30), centerX, centerY + 96, ThemeManager.MUTED);
		canvas.restore();
	}

	@Override
	public boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
		cursor = -1;
		if (!contains(mouseX, mouseY)) {
			return false;
		}
		if (!state.searching() && mouseY > y + 16 && mouseY < y + 44) {
			for (Map.Entry<ModuleFilter, float[]> chip : chipBounds.entrySet()) {
				if (mouseX >= chip.getValue()[0] && mouseX < chip.getValue()[0] + chip.getValue()[1]) {
					state.setFilter(chip.getKey());
					return true;
				}
			}
		}
		if (scroller.mousePressed(ui, mouseX, mouseY, button)) {
			return true;
		}
		if (mouseY > y + HEADER) {
			for (Module module : modules) {
				if (card(module).mousePressed(ui, mouseX, mouseY, button)) {
					return true;
				}
			}
		}
		return false;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
		return scroller.mouseScrolled(mouseX, mouseY, amount);
	}

	/** Arrow keys select a card, space switches it, enter opens the settings. */
	@Override
	public boolean keyPressed(UiContext ui, KeyEvent event) {
		if (modules.isEmpty()) {
			return false;
		}
		int step = switch (event.key()) {
			case GLFW.GLFW_KEY_RIGHT -> 1;
			case GLFW.GLFW_KEY_LEFT -> -1;
			case GLFW.GLFW_KEY_DOWN -> columns;
			case GLFW.GLFW_KEY_UP -> -columns;
			case GLFW.GLFW_KEY_PAGE_DOWN -> columns * 3;
			case GLFW.GLFW_KEY_PAGE_UP -> -columns * 3;
			case GLFW.GLFW_KEY_HOME -> -modules.size();
			case GLFW.GLFW_KEY_END -> modules.size();
			default -> 0;
		};
		if (step != 0) {
			cursor = cursor < 0 ? 0 : Math.max(0, Math.min(modules.size() - 1, cursor + step));
			float cardTop = cursor / columns * step;
			scroller.reveal(cardTop, cardTop + step + 3);
			return true;
		}
		if (cursor < 0) {
			return false;
		}
		if (event.key() == GLFW.GLFW_KEY_SPACE) {
			card(modules.get(cursor)).toggle();
			return true;
		}
		if (event.isConfirmation()) {
			open(modules.get(cursor));
			return true;
		}
		return false;
	}
}
