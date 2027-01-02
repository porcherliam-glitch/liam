package de.novaclient.ui.games;

import java.util.ArrayDeque;
import java.util.Deque;

import de.novaclient.fx.SoundFx;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import org.lwjgl.glfw.GLFW;
import net.minecraft.util.Mth;

/** The old game with the snake. */
final class SnakeGame extends Game {
	private static final int COLUMNS = 22;
	private static final int ROWS = 11;

	private final Deque<Integer> body = new ArrayDeque<>();
	private final Deque<Integer> turns = new ArrayDeque<>();
	private int way;
	private int apple;
	private float wait;
	private float grown;
	private boolean running;

	SnakeGame() {
		super("Snake", "waypoints", "Friss die Lichter. Steuern mit WASD oder den Pfeiltasten.");
		button("Start", this::begin);
		begin();
		running = false;
	}

	@Override
	String counts() {
		return "Punkte";
	}

	private void begin() {
		body.clear();
		turns.clear();
		for (int i = 0; i < 4; i++) {
			body.addFirst(ROWS / 2 * COLUMNS + 4 + i);
		}
		way = 1;
		streak = 0;
		message = "";
		running = true;
		food();
	}

	private void food() {
		do {
			apple = RANDOM.nextInt(COLUMNS * ROWS);
		} while (body.contains(apple));
	}

	/** Ways: 0 up, 1 right, 2 down, 3 left. */
	@Override
	boolean key(int key) {
		int wanted = switch (key) {
			case GLFW.GLFW_KEY_W, GLFW.GLFW_KEY_UP -> 0;
			case GLFW.GLFW_KEY_D, GLFW.GLFW_KEY_RIGHT -> 1;
			case GLFW.GLFW_KEY_S, GLFW.GLFW_KEY_DOWN -> 2;
			case GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_LEFT -> 3;
			default -> -1;
		};
		if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ENTER) {
			if (!running) {
				begin();
			}
			return true;
		}
		if (wanted < 0) {
			return false;
		}
		if (!running) {
			begin();
		}
		int last = turns.isEmpty() ? way : turns.peekLast();
		if (turns.size() < 2 && wanted != last && (wanted + 2) % 4 != last) {
			turns.add(wanted);
		}
		return true;
	}

	private void step() {
		way = turns.isEmpty() ? way : turns.poll();
		int head = body.peekFirst();
		int column = head % COLUMNS + (way == 1 ? 1 : way == 3 ? -1 : 0);
		int row = head / COLUMNS + (way == 2 ? 1 : way == 0 ? -1 : 0);
		int next = row * COLUMNS + column;
		if (column < 0 || column >= COLUMNS || row < 0 || row >= ROWS || body.contains(next) && next != body.peekLast()) {
			running = false;
			int points = streak;
			lost(points + (points == 1 ? " Punkt" : " Punkte"));
			streak = points;
			return;
		}
		body.addFirst(next);
		if (next == apple) {
			streak++;
			grown = 1;
			result(streak);
			SoundFx.menu("select");
			food();
		} else {
			body.pollLast();
		}
	}

	@Override
	void draw(UiContext ui, float x, float y, float width, float height) {
		Canvas canvas = ui.canvas();
		float cell = Math.min(width / COLUMNS, height / ROWS);
		float left = x + (width - cell * COLUMNS) / 2;
		float top = y + (height - cell * ROWS) / 2;
		if (running) {
			wait -= AnimationManager.delta();
			if (wait <= 0) {
				wait = Math.max(0.065F, 0.15F - streak * 0.003F);
				step();
			}
		}
		grown = Math.max(0, grown - AnimationManager.delta() * 3);
		canvas.rect(left - 4, top - 4, cell * COLUMNS + 8, cell * ROWS + 8, 10, 0xFF0D0E17);
		for (int i = 0; i < COLUMNS * ROWS; i++) {
			if ((i % COLUMNS + i / COLUMNS) % 2 == 0) {
				canvas.rect(left + i % COLUMNS * cell, top + i / COLUMNS * cell, cell, cell, 2, 0x09FFFFFF);
			}
		}
		float beat = 0.34F + 0.05F * Mth.sin(AnimationManager.time() * 6);
		float appleX = left + (apple % COLUMNS + 0.5F) * cell;
		float appleY = top + (apple / COLUMNS + 0.5F) * cell;
		canvas.shadow(appleX - cell * 0.3F, appleY - cell * 0.3F, cell * 0.6F, cell * 0.6F, cell * 0.3F, 12, 0xC0FF5C7A);
		canvas.circle(appleX, appleY, cell * beat, 0xFFFF5C7A);
		int number = 0;
		for (int part : body) {
			float share = number / (float) Math.max(1, body.size() - 1);
			int tint = Colors.mix(ThemeManager.accent(0), ThemeManager.accent(1), share);
			float inset = number == 0 ? 0.4F - grown : 1.2F;
			canvas.rect(left + part % COLUMNS * cell + inset, top + part / COLUMNS * cell + inset, cell - 2 * inset, cell - 2 * inset, cell * 0.34F, number == 0 ? Colors.mix(tint, 0xFFFFFFFF, 0.4F) : tint);
			number++;
		}
		if (!running) {
			canvas.rect(left - 4, top - 4, cell * COLUMNS + 8, cell * ROWS + 8, 10, 0x90080910);
			canvas.textMiddle(UiFont.SEMIBOLD, 13, "Leertaste oder Start", x + width / 2, y + height / 2, ThemeManager.TEXT);
		}
	}
}
