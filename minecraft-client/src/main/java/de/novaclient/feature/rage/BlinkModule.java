package de.novaclient.feature.rage;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

import de.novaclient.fx.Marks;
import de.novaclient.fx.ScreenOverlay;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.phys.Vec3;

/** Holds all your movements back. Others see you stand still until you suddenly are somewhere else. */
public final class BlinkModule extends Module implements WorldEffect, ScreenOverlay {
	private final NumberSetting most = number("most", "Spätestens nach (Ticks)", 60, 10, 200, 5);
	private final BoolSetting attack = bool("attack", "Beim Zuschlagen nachschicken", true);
	private final BoolSetting hurt = bool("hurt", "Nachschicken, wenn du getroffen wirst", true);
	private final ModeSetting off = mode("off", "Beim Ausschalten", "Dort ankommen, wo du bist", "Zurück zum Anfang");
	private final BoolSetting gauge = bool("gauge", "Restzeit am Fadenkreuz", true);
	private final BoolSetting again = bool("again", "Danach wieder von vorne", false);
	private final ThemedColor color = themedColor();
	private final Deque<ServerboundMovePlayerPacket> packets = new ArrayDeque<>();
	private final List<Vec3> trail = new ArrayList<>();
	private boolean passing;
	private boolean leaving;
	private int ticks;

	public BlinkModule() {
		super("blink", "Blink", Category.RAGE, "Andere sehen dich stehen bleiben, dann bist du plötzlich woanders.");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	/** Called for every packet that leaves. Returns true if it must wait. */
	public boolean holds(Packet<?> packet) {
		if (passing || !isEnabled() && packets.isEmpty()) {
			return false;
		}
		if (packet instanceof ServerboundMovePlayerPacket move) {
			packets.add(move);
			return true;
		}
		if (attack.on() && packet instanceof ServerboundInteractPacket) {
			leaving = true;
			// As much as a server takes at once, so that the hit comes from the right place
			send(5);
		}
		return false;
	}

	/** For the test. */
	public int waiting() {
		return packets.size();
	}

	@Override
	protected void onEnable(Minecraft client) {
		trail.clear();
		ticks = 0;
		leaving = false;
		if (client.player != null) {
			trail.add(client.player.position());
		}
	}

	@Override
	protected void onDisable(Minecraft client) {
		// Nobody has seen the way, so it can simply be forgotten.
		if (off.index() == 1 && !leaving && !packets.isEmpty() && !trail.isEmpty() && client.player != null) {
			packets.clear();
			client.player.setPos(trail.getFirst());
			client.player.setDeltaMovement(Vec3.ZERO);
		}
	}

	@Override
	public void renderScreen(Canvas canvas, Minecraft client, float width, float height, float partialTick) {
		if (gauge.on() && !packets.isEmpty()) {
			float share = Math.max(0, 1 - ticks / most.asFloat());
			Marks.gauge(canvas, width, height, share, "ghost", String.format(Locale.GERMANY, "%.1f s", Math.max(0, most.asInt() - ticks) / 20F), share < 0.25F ? ThemeManager.ERROR : color.argb());
		}
	}

	@Override
	public void onTick(Minecraft client) {
		ticks++;
		if (trail.isEmpty() || trail.getLast().distanceTo(client.player.position()) > 0.25) {
			trail.add(client.player.position());
		}
		if (ticks >= most.asInt() || hurt.on() && client.player.hurtTime > 0) {
			leaving = true;
		}
	}

	@Override
	public void alwaysTick(Minecraft client) {
		if (client.player == null) {
			packets.clear();
			return;
		}
		if (packets.isEmpty() || isEnabled() && !leaving) {
			return;
		}
		// A server counts at most five movements per tick.
		send(4);
		if (packets.isEmpty() && isEnabled()) {
			leaving = false;
			if (again.on()) {
				onEnable(client);
			} else {
				setEnabled(false);
			}
		}
	}

	private void send(int count) {
		LocalPlayer player = Minecraft.getInstance().player;
		passing = true;
		for (int i = 0; i < count && !packets.isEmpty() && player != null; i++) {
			player.connection.send(packets.poll());
		}
		passing = false;
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (trail.isEmpty()) {
			return;
		}
		Vec3 first = trail.getFirst();
		Marks.figure(canvas, client.player, first, color.argb(), 1);
		Marks.path(canvas, trail, 0.1, 0.03F, color.argb(), 1);
	}
}
