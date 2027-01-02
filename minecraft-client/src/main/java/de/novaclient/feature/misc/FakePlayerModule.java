package de.novaclient.feature.misc;

import java.util.UUID;

import com.mojang.authlib.GameProfile;
import de.novaclient.Modules;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Rotations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** A copy of yourself to try out effects and combat modules. Only you see it. */
public final class FakePlayerModule extends Module {
	private static final int ID = -61337;

	private final ModeSetting move = mode("move", "Bewegung", "Steht still", "Läuft im Kreis", "Läuft hin und her", "Springt");
	private final NumberSetting speed = number("speed", "Tempo (Blöcke/s)", 4, 1, 10, 0.5);
	private final NumberSetting size = number("size", "Radius", 4, 1, 12, 0.5);
	private final ModeSetting wear = mode("wear", "Ausrüstung", "Wie du", "Netherit", "Diamant", "Keine");
	private final BoolSetting look = bool("look", "Schaut dich an", true);
	private final BoolSetting block = bool("block", "Hält einen Schild hoch", false);
	private final NumberSetting lives = number("lives", "Umfallen nach so vielen Treffern (0 = nie)", 10, 0, 50, 1);
	private int hits;
	private int away;
	private RemotePlayer copy;
	private Vec3 home;
	private double way;

	public FakePlayerModule() {
		super("fake_player", "Fake Player", Category.MISC, "Stellt eine Kopie von dir in die Welt: zum Üben, mit Treffern, Umfallen und Wiederkommen.");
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
			if (look.on() && move.index() != 1 && move.index() != 2) {
				float[] rotation = Rotations.to(client.player, copy.getEyePosition());
				float yaw = Mth.wrapDegrees(rotation[0] + 180);
				copy.lerpHeadTo(yaw, 3);
				copy.setYRot(yaw);
				copy.setXRot(-rotation[1]);
			}
			return;
		}
		if (--away > 0) {
			return;
		}
		LocalPlayer player = client.player;
		copy = new RemotePlayer(client.level, new GameProfile(UUID.nameUUIDFromBytes("nova-copy".getBytes()), player.getGameProfile().name(), player.getGameProfile().properties()));
		copy.setId(ID);
		copy.copyPosition(player);
		copy.yHeadRot = copy.yHeadRotO = player.yHeadRot;
		copy.yBodyRot = copy.yBodyRotO = player.yBodyRot;
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			copy.setItemSlot(slot, wear.index() == 3 ? ItemStack.EMPTY : player.getItemBySlot(slot).copy());
		}
		if (wear.index() == 1 || wear.index() == 2) {
			boolean best = wear.index() == 1;
			copy.setItemSlot(EquipmentSlot.HEAD, new ItemStack(best ? Items.NETHERITE_HELMET : Items.DIAMOND_HELMET));
			copy.setItemSlot(EquipmentSlot.CHEST, new ItemStack(best ? Items.NETHERITE_CHESTPLATE : Items.DIAMOND_CHESTPLATE));
			copy.setItemSlot(EquipmentSlot.LEGS, new ItemStack(best ? Items.NETHERITE_LEGGINGS : Items.DIAMOND_LEGGINGS));
			copy.setItemSlot(EquipmentSlot.FEET, new ItemStack(best ? Items.NETHERITE_BOOTS : Items.DIAMOND_BOOTS));
			copy.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(best ? Items.NETHERITE_SWORD : Items.DIAMOND_SWORD));
		}
		if (block.on()) {
			copy.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
			copy.startUsingItem(InteractionHand.OFF_HAND);
		}
		hits = 0;
		client.level.addEntity(copy);
		home = home == null ? player.position() : home;
		copy.setPos(home);
		way = 0;
	}

	/** The server knows nothing of this figure, so the client shows by itself how a hit feels. */
	public void onHit(LivingEntity target) {
		if (target != copy || copy == null) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		copy.animateHurt(client.player.getYRot());
		copy.hurtTime = copy.hurtDuration = 10;
		client.level.playLocalSound(copy.getX(), copy.getY(), copy.getZ(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 0.8F, 1, false);
		if (lives.get() > 0 && ++hits >= lives.asInt()) {
			Modules.KILL_EFFECT.onKill(copy);
			Modules.HIT_SOUNDS.onKill();
			Modules.HIT_IMPACT.onKill();
			copy.discard();
			copy = null;
			away = 40;
		}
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
		home = null;
		away = 0;
	}
}
