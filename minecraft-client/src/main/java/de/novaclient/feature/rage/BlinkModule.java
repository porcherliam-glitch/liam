package de.novaclient.feature.rage;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.phys.Vec3;

/** Holds all your movements back. Others see you stand still until you suddenly are somewhere else. */
public final class BlinkModule extends Module implements WorldEffect {
	private final NumberSetting most = number("most", "Spätestens nach (Ticks)", 60, 10, 200, 5);
	private final BoolSetting attack = bool("attack", "Beim Zuschlagen nachschicken", true);
	private final BoolSetting hurt = bool("hurt", "Nachschicken, wenn du getroffen wirst", true);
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
		canvas.box(client.player.getDimensions(client.player.getPose()).makeBoundingBox(first), color.argb(), 0.14F, 0.018F);
		for (int i = 1; i < trail.size(); i++) {
			canvas.ribbon(trail.get(i - 1).add(0, 0.1, 0), trail.get(i).add(0, 0.1, 0), 0.03F, 0.03F, color.argb(), color.argb(), 0.8F);
		}
	}
}
