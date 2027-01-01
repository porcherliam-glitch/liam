package de.novaclient.ui.games;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import de.novaclient.fx.SoundFx;
import de.novaclient.ui.component.Button;
import de.novaclient.ui.component.UiContext;

/** One small game. Everything is fair: the computer uses the same chance as you. */
abstract class Game {
	protected static final Random RANDOM = new Random();

	private final String title;
	private final String help;
	protected final List<Button> buttons = new ArrayList<>();
	protected String message = "";
	protected int streak;
	protected int best;
	protected float messageAge;

	Game(String title, String help) {
		this.title = title;
		this.help = help;
	}

	final String title() {
		return title;
	}

	final String help() {
		return help;
	}

	final int best() {
		return best;
	}

	protected final void button(String label, Runnable action) {
		buttons.add(new Button(null, label, Button.Style.PRIMARY, action));
	}

	protected final void won(String text) {
		message = text;
		messageAge = 0;
		streak++;
		best = Math.max(best, streak);
		SoundFx.menu("on");
	}

	protected final void lost(String text) {
		message = text;
		messageAge = 0;
		streak = 0;
		SoundFx.menu("off");
	}

	/** Draws the game into this area. The buttons below are drawn by the screen. */
	abstract void draw(UiContext ui, float x, float y, float width, float height);

	/** A click into the area, with positions relative to it. */
	void click(float x, float y) {
	}
}
