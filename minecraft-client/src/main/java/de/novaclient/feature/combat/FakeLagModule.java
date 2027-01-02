package de.novaclient.feature.combat;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.Combat;
import de.novaclient.fx.Marks;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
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
	private final NumberSetting vary = number("vary", "Zufällig mehr oder weniger (ms)", 0, 0, 300, 10);
	private final BoolSetting fight = bool("fight", "Nur im Kampf", false);
	private final BoolSetting hurt = bool("hurt", "Sofort senden, wenn du getroffen wirst", false);
	private final BoolSetting show = bool("show", "Zeigen, wo andere dich sehen", true);
	private final ThemedColor color = themedColor();
	private final Deque<Waiting> packets = new ArrayDeque<>();
	private boolean releasing;
	private int now;
	private Vec3 seen;

	public FakeLagModule() {
		super("fake_lag", "Fake Lag", Category.RAGE, "Andere sehen dich verzögert und treffen dich schlechter.");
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
		if (client.player.tickCount % 10 == 0 || now == 0) {
			now = Math.max(20, delay.asInt() + (vary.get() > 0 ? ThreadLocalRandom.current().nextInt(-vary.asInt(), vary.asInt() + 1) : 0));
		}
		release(fight.on() && Combat.target() == null || hurt.on() && client.player.hurtTime > 8 ? 0 : now);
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
			Marks.figure(canvas, client.player, seen, color.argb(), 0.85F);
			Vec3 you = client.player.getPosition(partialTick);
			canvas.ribbon(seen.add(0, 0.08, 0), you.add(0, 0.08, 0), 0.03F, 0.03F, color.argb(), Colors.fade(color.argb(), 0.15F), 1);
		}
	}
}
