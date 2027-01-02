package de.novaclient.ui.games;

import java.util.List;

import de.novaclient.Modules;
import de.novaclient.fx.SoundFx;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Button;
import de.novaclient.ui.component.Glow;
import de.novaclient.ui.component.NovaScreen;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.input.KeyEvent;

/** Small games for waiting times. Nothing is bet and nothing can be bought. */
public final class GamesScreen extends NovaScreen {
	private static final float WIDTH = 720;
	private static final float HEIGHT = 430;
	private static final float LIST = 184;
	private static final float ROW = 34;

	private final List<Game> games = List.of(new HigherLowerGame(), new EvenOddGame(), new PaperGame(), new HorseGame(), new FishingGame(), new ArrowGame(), new ArmorGame(), new SnakeGame(), new ReactionGame(), new MemoryGame());
	private final Anim marker = new Anim(0);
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
		canvas.shadow(left + 40, top + 10, width - 80, height - 20, radius, 70, Colors.fade(ThemeManager.accent(0), 0.13F));
		canvas.rect(left, top, width, height, radius, Colors.fade(ThemeManager.background(), 0.97F));
		Glow.aurora(canvas, left, top, width, height, radius, 1);
		canvas.outlineGradient(left, top, width, height, radius, canvas.hairline(), Colors.fade(ThemeManager.accent(0), 0.5F), 0x1CFFFFFF);
		Modules.MENU_DEPTH.runner(canvas, left, top, width, height, radius);
		canvas.iconGradient("gamepad-2", left + 28, top + 28, 18, ThemeManager.accent(0), ThemeManager.accent(1));
		canvas.textCentered(UiFont.SEMIBOLD, 15, "Minispiele", left + 46, top + 28, ThemeManager.TEXT);
		canvas.rect(left + LIST, top + 16, canvas.hairline(), height - 32, 0, ThemeManager.LINE);
		float place = marker.glide(chosen, 14);
		canvas.rect(left + 12, listY(0) + place * ROW, LIST - 24, ROW - 4, 9, Colors.fade(ThemeManager.primary(), 0.20F));
		canvas.rect(left + 12, listY(0) + place * ROW + 7, 2.4F, ROW - 18, 1.2F, ThemeManager.accent(0));
		for (int i = 0; i < games.size(); i++) {
			float y = listY(i);
			boolean over = ui.isOver(left + 12, y, LIST - 24, ROW - 4);
			if (over) {
				ui.hand();
				if (i != chosen) {
					canvas.rect(left + 12, y, LIST - 24, ROW - 4, 9, 0x10FFFFFF);
				}
			}
			float middle = y + (ROW - 4) / 2;
			Game each = games.get(i);
			canvas.icon(each.icon(), left + 29, middle, 13, i == chosen ? Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.3F) : ThemeManager.MUTED);
			canvas.textCentered(UiFont.MEDIUM, 11, UiFont.MEDIUM.fit(each.title(), 11, LIST - 82), left + 43, middle, i == chosen || over ? ThemeManager.TEXT : ThemeManager.MUTED);
			if (each.best() > 0) {
				canvas.textRight(UiFont.SEMIBOLD, 9.5F, String.valueOf(each.best()), left + LIST - 22, middle, i == chosen ? 0xFFFFC857 : Colors.fade(0xFFFFC857, 0.55F));
			}
		}
		Game game = games.get(chosen);
		canvas.textCentered(UiFont.SEMIBOLD, 16, game.title(), areaX(), top + 28, ThemeManager.TEXT);
		canvas.textCentered(UiFont.MEDIUM, 10.5F, UiFont.MEDIUM.fit(game.help(), 10.5F, areaWidth()), areaX(), top + 50, ThemeManager.MUTED);
		float right = badge(canvas, "trophy", "Rekord " + game.best(), left + width - 22, 0xFFFFC857);
		badge(canvas, "flame", game.counts() + " " + game.streak, right - 7, game.streak > 2 ? 0xFFFF8A3D : ThemeManager.accent(0));
		game.draw(ui, areaX(), areaY(), areaWidth(), areaHeight());
		game.drawConfetti(canvas, areaX(), areaY(), areaWidth(), areaHeight());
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

	private float listY(int index) {
		return top + 54 + index * ROW;
	}

	/** A small pill that ends at the right; returns where it begins. */
	private float badge(Canvas canvas, String icon, String text, float right, int color) {
		float wide = UiFont.SEMIBOLD.width(text, 10) + 30;
		canvas.rect(right - wide, top + 18, wide, 20, 10, Colors.fade(color, 0.14F));
		canvas.outline(right - wide, top + 18, wide, 20, 10, canvas.hairline(), Colors.fade(color, 0.45F));
		canvas.icon(icon, right - wide + 12, top + 28, 11, color);
		canvas.textCentered(UiFont.SEMIBOLD, 10, text, right - wide + 21, top + 28, Colors.mix(color, 0xFFFFFFFF, 0.45F));
		return right - wide;
	}

	@Override
	protected boolean typedKey(KeyEvent event) {
		return !event.isEscape() && games.get(chosen).key(event.key());
	}

	@Override
	protected boolean pressed(double mouseX, double mouseY, int button, boolean doubleClick) {
		for (int i = 0; i < games.size(); i++) {
			if (mouseX >= left + 12 && mouseX < left + LIST - 12 && mouseY >= listY(i) && mouseY < listY(i) + ROW - 4) {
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
