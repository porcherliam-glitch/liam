package de.novaclient.feature.misc;

import java.util.UUID;

import com.mojang.authlib.GameProfile;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;

/** A copy of yourself to try out effects and combat modules. Only you see it. */
public final class FakePlayerModule extends Module {
	private static final int ID = -61337;

	private final ModeSetting move = mode("move", "Bewegung", "Steht still", "Läuft im Kreis", "Läuft hin und her", "Springt");
	private final NumberSetting speed = number("speed", "Tempo (Blöcke/s)", 4, 1, 10, 0.5);
	private final NumberSetting size = number("size", "Radius", 4, 1, 12, 0.5);
	private RemotePlayer copy;
	private Vec3 home;
	private double way;

	public FakePlayerModule() {
		super("fake_player", "Fake Player", Category.MISC, "Stellt eine Kopie von dir in die Welt, zum Ausprobieren.");
		speed.showIf(() -> move.index() > 0);
		size.showIf(() -> move.index() == 1 || move.index() == 2);
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	public void onTick(Minecraft client) {
		if (copy != null && copy.level() == client.level && !copy.isRemoved()) {
			walk();
			return;
		}
		LocalPlayer player = client.player;
		copy = new RemotePlayer(client.level, new GameProfile(UUID.nameUUIDFromBytes("nova-copy".getBytes()), player.getGameProfile().name(), player.getGameProfile().properties()));
		copy.setId(ID);
		copy.copyPosition(player);
		copy.yHeadRot = copy.yHeadRotO = player.yHeadRot;
		copy.yBodyRot = copy.yBodyRotO = player.yBodyRot;
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			copy.setItemSlot(slot, player.getItemBySlot(slot).copy());
		}
		client.level.addEntity(copy);
		home = player.position();
		way = 0;
	}

	/** A moving opponent for practising. */
	private void walk() {
		if (move.index() == 0) {
			return;
		}
		way += speed.get() / 20;
		double radius = size.get();
		Vec3 place = switch (move.index()) {
			case 1 -> home.add(Math.cos(way / radius) * radius - radius, 0, Math.sin(way / radius) * radius);
			case 2 -> home.add(Math.sin(way / radius) * radius, 0, 0);
			default -> home.add(0, Math.abs(Math.sin(way * 0.9)) * 1.25, 0);
		};
		Vec3 step = place.subtract(copy.position());
		float yaw = step.horizontalDistance() > 1.0E-3 ? (float) Math.toDegrees(Math.atan2(step.z, step.x)) - 90 : copy.getYRot();
		// Like a player of a server, so that the steps between two ticks are smooth
		copy.moveOrInterpolateTo(place, yaw, 0);
		copy.lerpHeadTo(yaw, 3);
	}

	@Override
	protected void onDisable(Minecraft client) {
		if (copy != null) {
			copy.discard();
			copy = null;
		}
	}
}
