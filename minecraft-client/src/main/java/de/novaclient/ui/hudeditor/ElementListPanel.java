package de.novaclient.ui.hudeditor;

import java.util.List;

import de.novaclient.Modules;
import de.novaclient.NovaClient;
import de.novaclient.module.HudModule;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.component.Component;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;

/** All displays with an eye button to show or hide them. */
final class ElementListPanel extends Component {
	static final float WIDTH = 440;
	private static final int COLUMNS = 3;
	private static final float ROW = 31;

	private final HudEditorScreen editor;
	private final Anim open = new Anim(0);

	ElementListPanel(HudEditorScreen editor) {
		this.editor = editor;
	}

	static float preferredHeight() {
		return 20 + (Modules.hud().size() + COLUMNS - 1) / COLUMNS * ROW;
	}

	private float[] cell(int index) {
		float cellWidth = (width - 20) / COLUMNS;
		return new float[] {x + 10 + index % COLUMNS * cellWidth, y + 10 + index / COLUMNS * ROW, cellWidth - 5, ROW - 4};
	}

	/** Middle of an entry (used by the in-game test). */
	float[] entryCenter(HudModule module) {
		float[] cell = cell(Modules.hud().indexOf(module));
		return new float[] {cell[0] + cell[2] / 2, cell[1] + cell[3] / 2};
	}

	boolean animate(boolean shown) {
		return open.to(shown, Anim.NORMAL) > 0.01F;
	}

	@Override
	public void render(UiContext ui) {
		Canvas canvas = ui.canvas();
		canvas.save();
		canvas.opacity(open.get());
		canvas.translate(0, (1 - Anim.easeOut(open.get())) * 10);
		canvas.shadow(x, y + 10, width, height, 14, 30, 0xA0000000);
		canvas.rect(x, y, width, height, 14, Colors.fade(ThemeManager.background(), 0.95F));
		canvas.outline(x, y, width, height, 14, canvas.hairline(), ThemeManager.LINE_STRONG);
		List<HudModule> modules = Modules.hud();
		for (int i = 0; i < modules.size(); i++) {
			HudModule module = modules.get(i);
			float[] cell = cell(i);
			boolean over = ui.isOver(cell[0], cell[1], cell[2], cell[3]);
			boolean on = module.isEnabled();
			if (over) {
				ui.hand();
				editor.highlight(module);
			}
			canvas.rect(cell[0], cell[1], cell[2], cell[3], 8, over ? ThemeManager.SURFACE_HOVER : ThemeManager.SURFACE);
			if (on) {
				canvas.rect(cell[0], cell[1], cell[2], cell[3], 8, Colors.fade(ThemeManager.primary(), 0.14F));
				canvas.outline(cell[0], cell[1], cell[2], cell[3], 8, canvas.hairline(), Colors.fade(ThemeManager.primary(), 0.4F));
			}
			canvas.icon(on ? Icon.RENDER : Icon.EYE_OFF, cell[0] + 15, cell[1] + cell[3] / 2, 14, on ? Colors.mix(ThemeManager.primary(), 0xFFFFFFFF, 0.3F) : ThemeManager.FAINT);
			canvas.textCentered(UiFont.MEDIUM, 11, UiFont.MEDIUM.fit(module.name(), 11, cell[2] - 36), cell[0] + 28, cell[1] + cell[3] / 2,
					on || over ? ThemeManager.TEXT : ThemeManager.MUTED);
		}
		canvas.restore();
	}

	@Override
	public boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
		if (!contains(mouseX, mouseY)) {
			return false;
		}
		List<HudModule> modules = Modules.hud();
		for (int i = 0; i < modules.size(); i++) {
			float[] cell = cell(i);
			if (mouseX >= cell[0] && mouseX < cell[0] + cell[2] && mouseY >= cell[1] && mouseY < cell[1] + cell[3]) {
				modules.get(i).toggle();
				NovaClient.config().changed();
				editor.select(modules.get(i).isEnabled() ? modules.get(i) : null);
			}
		}
		return true;
	}
}
