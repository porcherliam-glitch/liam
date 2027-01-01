package de.novaclient.feature.combat;

import java.util.ArrayDeque;
import java.util.Deque;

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

/** Sends your movements later, in one go. Others see you jump from place to place. */
public final class FakeLagModule extends Module implements WorldEffect {
	private record Waiting(Packet<?> packet, long time) {
	}

	private final NumberSetting delay = number("delay", "Verzögerung (ms)", 200, 50, 1000, 50);
	private final BoolSetting flush = bool("flush", "Beim Angreifen sofort senden", true);
	private final BoolSetting show = bool("show", "Zeigen, wo andere dich sehen", true);
	private final ThemedColor color = themedColor();
	private final Deque<Waiting> packets = new ArrayDeque<>();
	private boolean releasing;
	private Vec3 seen;

	public FakeLagModule() {
		super("fake_lag", "Fake Lag", Category.COMBAT, "Andere sehen dich verzögert und treffen dich schlechter.");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	/** Called for every packet that leaves. Returns true if it must wait. */
	public boolean holds(Packet<?> packet) {
		if (releasing || !isEnabled()) {
			return false;
		}
		if (packet instanceof ServerboundMovePlayerPacket) {
			packets.add(new Waiting(packet, System.nanoTime()));
			return true;
		}
		// Everything else must arrive after the movements before it.
		if (flush.on() && packet instanceof ServerboundInteractPacket) {
			release(0);
		}
		return false;
	}

	/** Movements that wait, for the test. */
	public int waiting() {
		return packets.size();
	}

	@Override
	public void onTick(Minecraft client) {
		if (seen == null) {
			seen = client.player.position();
		}
		release(delay.asInt());
	}

	@Override
	protected void onDisable(Minecraft client) {
		release(0);
		seen = null;
	}

	private void release(int millis) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) {
			packets.clear();
			return;
		}
		releasing = true;
		while (!packets.isEmpty() && System.nanoTime() - packets.peek().time() >= millis * 1_000_000L) {
			ServerboundMovePlayerPacket packet = (ServerboundMovePlayerPacket) packets.poll().packet();
			if (packet.hasPosition()) {
				seen = new Vec3(packet.getX(0), packet.getY(0), packet.getZ(0));
			}
			player.connection.send(packet);
		}
		releasing = false;
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (show.on() && seen != null && seen.distanceTo(client.player.position()) > 0.3) {
			canvas.box(client.player.getDimensions(client.player.getPose()).makeBoundingBox(seen), color.argb(), 0.12F, 0.016F);
		}
	}
}
