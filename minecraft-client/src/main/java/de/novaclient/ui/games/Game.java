package de.novaclient.ui.games;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import de.novaclient.fx.SoundFx;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Button;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import net.minecraft.util.Mth;

abstract class Game {
	protected static final Random RANDOM = new Random();

	/** A piece of confetti. */
	private static final class Bit {
		private float x;
		private float y;
		private float speedX;
		private float speedY;
		private float age;
		private int color;
	}

	private final String title;
	private final String help;
	private final String icon;
	private final List<Bit> confetti = new ArrayList<>();
	protected final List<Button> buttons = new ArrayList<>();
	protected String message = "";
	protected int streak;
	protected int best;
	protected float messageAge;
	private int party;

	Game(String title, String icon, String help) {
		this.title = title;
		this.icon = icon;
		this.help = help;
		best = Records.get(title);
	}

	final String title() {
		return title;
	}

	final String icon() {
		return icon;
	}

	final String help() {
		return help;
	}

	final int best() {
		return best;
	}

	/** What the two numbers at the top count. */
	String counts() {
		return "Serie";
	}

	protected final void button(String label, Runnable action) {
		buttons.add(new Button(null, label, Button.Style.PRIMARY, action));
	}

	/** A new record is kept and celebrated. */
	protected final void result(int value) {
		if (value > best) {
			best = value;
			Records.set(title, value);
			party = Math.max(party, value > 2 ? 46 : 0);
		}
	}

	protected final void say(String text) {
		message = text;
		messageAge = 0;
	}

	protected final void won(String text) {
		say(text);
		streak++;
		party = Math.max(party, 16);
		result(streak);
		SoundFx.menu("on");
	}

	protected final void lost(String text) {
		say(text);
		streak = 0;
		SoundFx.menu("off");
	}

	/** Draws the game into this area. The buttons below are drawn by the screen. */
	abstract void draw(UiContext ui, float x, float y, float width, float height);

	final void drawConfetti(Canvas canvas, float x, float y, float width, float height) {
		for (; party > 0; party--) {
			Bit bit = new Bit();
			bit.x = 0.5F;
			bit.y = 0.55F;
			bit.speedX = (RANDOM.nextFloat() - 0.5F) * 1.5F;
			bit.speedY = -0.5F - RANDOM.nextFloat() * 1.1F;
			bit.color = Colors.fromHsv(RANDOM.nextFloat(), 0.6F, 1, 1);
			confetti.add(bit);
		}
		float time = AnimationManager.delta();
		for (Bit bit : confetti) {
			bit.age += time;
			bit.speedY += time * 2.4F;
			bit.x += bit.speedX * time;
			bit.y += bit.speedY * time;
			float turn = (float) Math.abs(Math.sin(bit.age * 9 + bit.speedX * 20));
			canvas.rect(x + bit.x * width, y + bit.y * height, 5, 1 + 5 * turn, 1, Colors.fade(bit.color, Mth.clamp(1.7F - bit.age, 0, 1)));
		}
		confetti.removeIf(bit -> bit.age > 1.7F);
	}

	/** A click into the area, with positions relative to it. */
	void click(float x, float y) {
	}

	/** A key. Returns true if the game uses it. */
	boolean key(int key) {
		return false;
	}
}
