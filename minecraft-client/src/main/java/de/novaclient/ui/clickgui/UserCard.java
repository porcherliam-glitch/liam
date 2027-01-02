package de.novaclient.ui.clickgui;

import java.util.function.Supplier;

import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.component.Component;
import de.novaclient.ui.component.Glow;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.PlayerSkin;

/** Who is playing and where, at the lower end of the sidebar. */
final class UserCard extends Component {
	static final float HEIGHT = 40;
	private static Supplier<PlayerSkin> lookup;
	private final Runnable click;
	private final Anim hover = new Anim(0);

	UserCard(Runnable click) {
		this.click = click;
	}

	static PlayerSkin skin() {
		Minecraft client = Minecraft.getInstance();
		if (client.player != null) {
			return client.player.getSkin();
		}
		if (lookup == null) {
			lookup = client.getSkinManager().createLookup(client.getGameProfile(), false);
		}
		return lookup.get();
	}

	static String place() {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null) {
			return "Hauptmenü";
		}
		return client.getCurrentServer() != null ? client.getCurrentServer().name : client.hasSingleplayerServer() ? "Einzelspieler" : "Mehrspieler";
	}

	@Override
	public void render(UiContext ui) {
		Canvas canvas = ui.canvas();
		boolean over = ui.isOver(this);
		if (over) {
			ui.hand();
		}
		float glow = hover.to(over, Anim.FAST);
		boolean narrow = width < 80;
		canvas.rect(x, y, width, height, 11, Colors.mix(ThemeManager.SURFACE, ThemeManager.SURFACE_HOVER, glow));
		canvas.outline(x, y, width, height, 11, canvas.hairline(), Colors.mix(ThemeManager.LINE, ThemeManager.LINE_STRONG, glow));
		Glow.mouse(ui, x, y, width, height, 11);
		float face = narrow ? x + (width - 24) / 2 : x + 8;
		canvas.rect(face - 1, y + 7, 26, 26, 6, Colors.fade(ThemeManager.accent(0), 0.55F));
		canvas.face(skin(), face, y + 8, 24);
		if (narrow) {
			return;
		}
		String name = Minecraft.getInstance().getUser().getName();
		canvas.textCentered(UiFont.SEMIBOLD, 11.5F, UiFont.SEMIBOLD.fit(name, 11.5F, width - 50), x + 41, y + 14.5F, ThemeManager.TEXT);
		canvas.circle(x + 43.5F, y + 27, 2.2F, ThemeManager.SUCCESS);
		canvas.textCentered(UiFont.MEDIUM, 9.5F, UiFont.MEDIUM.fit(place(), 9.5F, width - 60), x + 49, y + 27, ThemeManager.MUTED);
	}

	@Override
	public boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
		if (!contains(mouseX, mouseY)) {
			return false;
		}
		click.run();
		return true;
	}
}
