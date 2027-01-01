package de.novaclient.ui.games;

import java.util.List;

import de.novaclient.fx.SoundFx;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Button;
import de.novaclient.ui.component.NovaScreen;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;

/** Small games for waiting times. Nothing is bet and nothing can be bought. */
public final class GamesScreen extends NovaScreen {
	private static final float WIDTH = 640;
	private static final float HEIGHT = 400;
	private static final float LIST = 176;

	private final List<Game> games = List.of(new HigherLowerGame(), new EvenOddGame(), new PaperGame(), new HorseGame(), new FishingGame(), new ArrowGame(), new ArmorGame());
	private int chosen;
	private float left;
	private float top;
	private float width;
	private float height;

	public GamesScreen() {
		super("NOVA Minispiele");
	}

	/** For the test. */
	public int count() {
		return games.size();
	}

	public void choose(int index) {
		chosen = index;
	}

	/** Presses every button of the chosen game once, for the test. */
	public void pressAll() {
		games.get(chosen).buttons.forEach(button -> button.activate(ui));
	}

	@Override
	protected void layout(float screenWidth, float screenHeight) {
		width = Math.min(WIDTH, screenWidth - 24);
		height = Math.min(HEIGHT, screenHeight - 20);
		left = (screenWidth - width) / 2;
		top = (screenHeight - height) / 2;
	}

	private float areaX() {
		return left + LIST + 22;
	}

	private float areaWidth() {
		return width - LIST - 44;
	}

	private float areaY() {
		return top + 84;
	}

	private float areaHeight() {
		return height - 84 - 92;
	}

	@Override
	protected void draw(float screenWidth, float screenHeight) {
		Canvas canvas = ui.canvas();
		float progress = opening.get();
		canvas.save();
		canvas.opacity(progress);
		canvas.rect(0, 0, screenWidth, screenHeight, 0, 0x6B05060A);
		canvas.scale(0.955F + 0.045F * Anim.easeOut(progress), left + width / 2, top + height / 2);
		float radius = ThemeManager.radius();
		canvas.shadow(left, top + 20, width, height, radius, 60, 0xB0000000);
		canvas.rect(left, top, width, height, radius, Colors.fade(ThemeManager.background(), 0.97F));
		canvas.gradientDiagonal(left, top, width, height, radius, Colors.fade(ThemeManager.accent(0), 0.12F), Colors.fade(ThemeManager.accent(0), 0));
		canvas.outlineGradient(left, top, width, height, radius, canvas.hairline(), Colors.fade(ThemeManager.accent(0), 0.5F), 0x1CFFFFFF);
		canvas.textCentered(UiFont.SEMIBOLD, 15, "Minispiele", left + 20, top + 28, ThemeManager.TEXT);
		canvas.rect(left + LIST, top + 16, canvas.hairline(), height - 32, 0, ThemeManager.LINE);
		for (int i = 0; i < games.size(); i++) {
			float y = top + 52 + i * 36;
			boolean over = ui.isOver(left + 12, y, LIST - 24, 32);
			if (over) {
				ui.hand();
			}
			if (i == chosen || over) {
				canvas.rect(left + 12, y, LIST - 24, 32, 9, i == chosen ? Colors.fade(ThemeManager.primary(), 0.22F) : ThemeManager.SURFACE);
			}
			canvas.textCentered(UiFont.MEDIUM, 11.5F, games.get(i).title(), left + 24, y + 16, i == chosen ? ThemeManager.TEXT : ThemeManager.MUTED);
		}
		Game game = games.get(chosen);
		canvas.textCentered(UiFont.SEMIBOLD, 15, game.title(), areaX(), top + 28, ThemeManager.TEXT);
		canvas.textCentered(UiFont.MEDIUM, 10.5F, UiFont.MEDIUM.fit(game.help(), 10.5F, areaWidth()), areaX(), top + 50, ThemeManager.MUTED);
		canvas.textRight(UiFont.SEMIBOLD, 11, "Serie " + game.streak + "   Rekord " + game.best(), left + width - 22, top + 28, ThemeManager.accent(0));
		game.draw(ui, areaX(), areaY(), areaWidth(), areaHeight());
		game.messageAge += AnimationManager.delta();
		float bounce = 1 - (float) Math.exp(-game.messageAge * 9);
		canvas.textMiddle(UiFont.SEMIBOLD, 11 + 3 * bounce, game.message, areaX() + areaWidth() / 2, top + height - 74, Colors.fade(ThemeManager.TEXT, bounce));
		float space = areaWidth() / game.buttons.size();
		for (int i = 0; i < game.buttons.size(); i++) {
			Button button = game.buttons.get(i);
			float wide = Math.min(150, space - 8);
			button.setBounds(areaX() + i * space + (space - wide) / 2, top + height - 52, wide, 32);
			button.render(ui);
		}
		canvas.restore();
	}

	@Override
	protected boolean pressed(double mouseX, double mouseY, int button, boolean doubleClick) {
		for (int i = 0; i < games.size(); i++) {
			if (mouseX >= left + 12 && mouseX < left + LIST - 12 && mouseY >= top + 52 + i * 36 && mouseY < top + 84 + i * 36) {
				chosen = i;
				SoundFx.menu("select");
				return true;
			}
		}
		Game game = games.get(chosen);
		for (Button each : game.buttons) {
			if (each.mousePressed(ui, mouseX, mouseY, button)) {
				return true;
			}
		}
		if (mouseX >= areaX() && mouseX < areaX() + areaWidth() && mouseY >= areaY() && mouseY < areaY() + areaHeight()) {
			game.click((float) mouseX - areaX(), (float) mouseY - areaY());
		}
		return true;
	}
}
