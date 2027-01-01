package de.novaclient.feature.misc;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import de.novaclient.fx.Model3d;
import de.novaclient.fx.Particles;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Figures that follow you around. Only you see them. */
public final class FakeFriendsModule extends Module {
	private static final String[] NAMES = {"Luna", "Nova", "Milo", "Kira"};

	private final NumberSetting count = number("count", "Anzahl", 2, 1, 4, 1);
	private final BoolSetting hearts = bool("hearts", "Kleine Herzen (Fake Girlfriend)", false);
	private final List<RemotePlayer> friends = new ArrayList<>();

	public FakeFriendsModule() {
		super("fake_friends", "Fake Friends", Category.MISC, "Erfundene Freunde laufen dir hinterher (nur für dich sichtbar).");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	public void onTick(Minecraft client) {
		if (!friends.isEmpty() && (friends.getFirst().level() != client.level || friends.size() != count.asInt())) {
			onDisable(client);
		}
		while (friends.size() < count.asInt()) {
			int index = friends.size();
			RemotePlayer friend = new RemotePlayer(client.level, new GameProfile(UUID.nameUUIDFromBytes(("nova-friend-" + index).getBytes()), NAMES[index]));
			friend.setId(-61400 - index);
			friend.setPos(client.player.position().add(1.5 - index, 0, 1.5));
			client.level.addEntity(friend);
			friends.add(friend);
		}
		for (int i = 0; i < friends.size(); i++) {
			follow(client, friends.get(i), i);
		}
	}

	private void follow(Minecraft client, RemotePlayer friend, int index) {
		double angle = Math.toRadians(client.player.yBodyRot + 130 + index * 100.0 / Math.max(1, friends.size() - 1));
		Vec3 place = client.player.position().add(-Math.sin(angle) * 2.2, 0, Math.cos(angle) * 2.2);
		Vec3 way = place.subtract(friend.position());
		if (way.lengthSqr() > 400) {
			friend.setPos(place);
			return;
		}
		double distance = way.horizontalDistance();
		friend.setOldPosAndRot();
		Vec3 step = distance < 0.4 ? Vec3.ZERO : new Vec3(way.x, 0, way.z).normalize().scale(Math.min(distance, distance > 4 ? 0.36 : 0.22));
		friend.setPos(friend.getX() + step.x, client.player.getY(), friend.getZ() + step.z);
		Vec3 look = client.player.position().subtract(friend.position());
		float yaw = (float) Math.toDegrees(Math.atan2(look.z, look.x)) - 90;
		friend.setYRot(yaw);
		friend.yHeadRot = yaw;
		if (hearts.on() && client.player.getRandom().nextInt(25) == 0) {
			new Particles.Kind(Model3d.HEART).size(0.10F, 0.4F).life(36).gravity(-0.0012F).drag(0.95F).color(0xFFFF7AA8, 0xFFFF4D78).burst(friend.getX(), friend.getY() + 2, friend.getZ(), 1, 0.02);
		}
	}

	@Override
	protected void onDisable(Minecraft client) {
		friends.forEach(Entity::discard);
		friends.clear();
	}
}
