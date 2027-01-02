package de.novaclient.feature.misc;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import de.novaclient.fx.Model3d;
import de.novaclient.fx.Particles;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Figures that follow you around. Only you see them. */
public final class FakeFriendsModule extends Module implements WorldEffect {
	private static final String[] NAMES = {"Luna", "Nova", "Milo", "Kira", "Finn", "Mia", "Leo", "Ella"};
	private static final String[] WORDS = {"Los geht's!", "Warte auf mich!", "Wo wollen wir hin?", "Schöner Ort hier", "Ich hab Hunger", "Pass auf dich auf", "Hast du Diamanten?", "Haha", "Du bist der Beste!", "Creeper hinter dir ... Spaß"};
	private final NumberSetting count = number("count", "Anzahl", 2, 1, 8, 1);
	private final TextSetting names = text("names", "Eigene Namen", "", "zum Beispiel Tom, Lisa");
	private final BoolSetting talk = bool("talk", "Sie sagen ab und zu etwas", true);
	private final BoolSetting copy = bool("copy", "Sie springen und schleichen mit dir", true);
	private final BoolSetting wear = bool("wear", "Sie tragen deine Rüstung", false);
	private final Map<RemotePlayer, String> words = new HashMap<>();
	private final Map<RemotePlayer, Integer> until = new HashMap<>();
	private double jump;
	private double jumpSpeed;
	private final BoolSetting hearts = bool("hearts", "Kleine Herzen (Fake Girlfriend)", false);
	private final List<RemotePlayer> friends = new ArrayList<>();

	public FakeFriendsModule() {
		super("fake_friends", "Fake Friends", Category.MISC, "Erfundene Freunde laufen dir hinterher, springen mit und reden (nur für dich sichtbar).");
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
		// All of them jump with the same curve as a player
		if (copy.on() && client.player.getDeltaMovement().y > 0.3 && jump == 0) {
			jumpSpeed = 0.42;
		}
		jump = Math.max(0, jump + jumpSpeed);
		jumpSpeed = jump == 0 ? 0 : (jumpSpeed - 0.08) * 0.98;
		String[] own = Arrays.stream(names.get().split(",")).map(String::trim).filter(part -> !part.isEmpty()).toArray(String[]::new);
		while (friends.size() < count.asInt()) {
			int index = friends.size();
			RemotePlayer friend = new RemotePlayer(client.level, new GameProfile(UUID.nameUUIDFromBytes(("nova-friend-" + index).getBytes()), index < own.length ? own[index] : NAMES[index]));
			friend.setId(-61400 - index);
			friend.setPos(client.player.position().add(1.5 - index, 0, 1.5));
			client.level.addEntity(friend);
			friends.add(friend);
		}
		for (int i = 0; i < friends.size(); i++) {
			follow(client, friends.get(i), i);
		}
	}

	/** The height of the ground next to you, so that they neither float nor sink. */
	private static double ground(Minecraft client, RemotePlayer friend) {
		double high = client.player.getY();
		for (int i = 0; i < 4; i++) {
			BlockPos pos = BlockPos.containing(friend.getX(), high + 1 - i, friend.getZ());
			double top = client.level.getBlockState(pos).getCollisionShape(client.level, pos).max(Direction.Axis.Y);
			if (top > 0) {
				return pos.getY() + top;
			}
		}
		return high;
	}

	private void follow(Minecraft client, RemotePlayer friend, int index) {
		// In two rows behind you, so that nobody stands inside another one
		int inFront = Math.min(friends.size(), 4);
		boolean second = index >= inFront;
		int here = second ? friends.size() - inFront : inFront;
		double share = here == 1 ? 0.5 : (second ? index - inFront : index) / (double) (here - 1);
		double angle = Math.toRadians(client.player.yBodyRot + 180 + (share - 0.5) * (second ? 110 : 190));
		double far = second ? 4.0 : 2.4;
		Vec3 place = client.player.position().add(-Math.sin(angle) * far, 0, Math.cos(angle) * far);
		Vec3 way = place.subtract(friend.position());
		if (way.lengthSqr() > 400) {
			friend.setPos(place);
			return;
		}
		double distance = way.horizontalDistance();
		friend.setOldPosAndRot();
		Vec3 step = distance < 0.4 ? Vec3.ZERO : new Vec3(way.x, 0, way.z).normalize().scale(Math.min(distance, distance > 4 ? 0.36 : 0.22));
		friend.setPos(friend.getX() + step.x, ground(client, friend) + jump, friend.getZ() + step.z);
		friend.setShiftKeyDown(copy.on() && client.player.isShiftKeyDown());
		friend.setPose(copy.on() && client.player.isCrouching() ? Pose.CROUCHING : Pose.STANDING);
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			if (slot.isArmor()) {
				friend.setItemSlot(slot, wear.on() ? client.player.getItemBySlot(slot).copy() : ItemStack.EMPTY);
			}
		}
		if (talk.on() && client.player.getRandom().nextInt(260) == 0) {
			words.put(friend, WORDS[client.player.getRandom().nextInt(WORDS.length)]);
			until.put(friend, client.player.tickCount + 70);
		}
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
		words.clear();
		until.clear();
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		for (RemotePlayer friend : friends) {
			int left = until.getOrDefault(friend, 0) - client.player.tickCount;
			if (talk.on() && left > 0) {
				Vec3 at = friend.getPosition(partialTick);
				canvas.label(at.add(0, 2.55, 0), words.get(friend), null, Colors.fade(ThemeManager.primary(), Math.min(1, left / 12F)));
			}
		}
	}
}
