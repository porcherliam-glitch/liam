package de.novaclient.feature.rage;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.feature.combat.AimPoint;
import de.novaclient.feature.combat.TargetingModule;
import de.novaclient.fx.Combat;
import de.novaclient.fx.Marks;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.RangeSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.Aim;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Rotations;
import de.novaclient.util.Targets;
import de.novaclient.util.Warp;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The kill aura for hacker against hacker: silent, all around, through walls, and your camera never moves. */
public final class RageAuraModule extends TargetingModule implements WorldEffect {
	private final ModeSetting mode = mode("mode", "Ziele", "Ein Ziel", "Wechselt reihum", "Alle auf einmal");
	private final NumberSetting range = number("range", "Reichweite", 4.5, 2.5, 6, 0.1);
	private final BoolSetting walls = bool("walls", "Durch Wände", true);
	private final NumberSetting field = number("field", "Nur im Blickwinkel (Grad)", 360, 30, 360, 10);
	private final NumberSetting most = number("most", "Höchstens so viele Ziele", 5, 2, 12, 1);
	private final ModeSetting timing = mode("timing", "Tempo", "Voll geladen", "So schnell es geht", "Eigene Pause", "Sobald er wieder verletzbar ist");
	private final RangeSetting delay = range("delay", "Pause (Ticks)", 8, 11, 1, 20, 1);
	private final NumberSetting early = number("early", "Zuschlagen ab Ladung (%)", 92, 50, 100, 1);
	private final ModeSetting kind = mode("kind", "Treffer", "Kritisch ohne Springen", "Starker Rückstoß", "Normal");
	private final BoolSetting weapon = bool("weapon", "Beste Waffe von selbst", true);
	private final BoolSetting axe = bool("axe", "Axt gegen Schilde", true);
	private final BoolSetting back = bool("back", "Danach altes Item in die Hand", false);
	private final BoolSetting eating = bool("eating", "Auch beim Essen zuschlagen", true);
	private final NumberSetting predict = number("predict", "Bewegung vorausberechnen (Ticks)", 1, 0, 6, 0.5);
	private final ModeSetting look;
	private final ModeSetting point;
	private final BoolSetting show;
	private final ModeSetting mark;
	private final ThemedColor color;
	private final List<LivingEntity> targets = new ArrayList<>();
	private int wait;
	private int turn;
	private float flash;

	public RageAuraModule() {
		super("rage_aura", "Rage Aura", Category.RAGE, "Silent Kill Aura für HvH: trifft ringsum, auch durch Wände, deine Kamera bleibt frei.");
		delay.showIf(() -> timing.index() == 2);
		most.showIf(() -> mode.index() > 0);
		early.showIf(() -> timing.index() == 0);
		heading("Silent Aim");
		look = mode("look", "Für andere schaust du", "Auf den Gegner", "Nur im Moment des Treffers", "Gar nicht");
		point = mode("point", "Zielen auf", AimPoint.NAMES);
		heading("Anzeige");
		show = bool("show", "Ziele markieren", true);
		mark = mode("mark", "Markierung", "Ecken und Bodenring", "Kasten", "Nur Bodenring", "Linie dorthin");
		mark.showIf(show::on);
		color = themedColor();
	}

	@Override
	protected void onDisable(Minecraft client) {
		super.onDisable(client);
		targets.clear();
	}

	/** The opponent right now, for the other rage modules. */
	public LivingEntity target() {
		return targets.isEmpty() ? null : targets.getFirst();
	}

	private boolean inField(LocalPlayer player, Entity entity) {
		if (field.get() >= 360) {
			return true;
		}
		float yaw = Aim.angles(player.getEyePosition(), entity.getBoundingBox().getCenter())[0];
		return Math.abs(Mth.wrapDegrees(yaw - player.getYRot())) <= field.get() / 2;
	}

	/** Collects everybody in reach, the most important one first. */
	private void search(Minecraft client) {
		LivingEntity first = pick(client, range.get(), walls.on());
		targets.clear();
		if (first == null) {
			return;
		}
		if (inField(client.player, first)) {
			targets.add(first);
		}
		if (mode.index() > 0) {
			for (Entity entity : client.level.entitiesForRendering()) {
				if (targets.size() < most.asInt() && entity != first && entity instanceof LivingEntity living && isTarget(entity) && inField(client.player, entity) && Targets.reachDistance(client.player, entity) <= range.get()
						&& (walls.on() || client.player.hasLineOfSight(entity))) {
					targets.add(living);
				}
			}
		}
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		wait--;
		flash = Math.max(0, flash - 0.12F);
		if (client.screen != null && !(client.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) || player.isSpectator()) {
			targets.clear();
			return;
		}
		search(client);
		if (targets.isEmpty()) {
			return;
		}
		LivingEntity aimed = targets.get(mode.index() == 1 ? turn % targets.size() : 0);
		Combat.fight(aimed);
		float[] rotation = rotation(player, aimed);
		if (look.index() == 0) {
			Rotations.look(rotation[0], rotation[1]);
		}
		if (player.isUsingItem() && !eating.on()) {
			return;
		}
		boolean ready = switch (timing.index()) {
			case 1 -> true;
			case 2 -> wait <= 0;
			case 3 -> aimed.invulnerableTime <= 10 && aimed.hurtTime <= 1 && player.getAttackStrengthScale(0.5F) > 0.45F;
			default -> player.getAttackStrengthScale(0.5F) * 100 >= early.get();
		};
		if (!ready) {
			return;
		}
		int before = player.getInventory().getSelectedSlot();
		boolean shield = axe.on() && aimed instanceof Player enemy && enemy.isBlocking();
		if (weapon.on() && !player.isUsingItem()) {
			arm(client, shield);
		}
		boolean changed = player.getInventory().getSelectedSlot() != before;
		for (LivingEntity target : mode.index() == 2 ? List.copyOf(targets) : List.of(aimed)) {
			hit(client, player, target);
		}
		if (back.on() && changed) {
			Hotbar.select(client, before);
		}
		turn++;
		wait = delay.randomInt();
		flash = 1;
	}

	private float[] rotation(LocalPlayer player, LivingEntity target) {
		return Aim.angles(player.getEyePosition(), AimPoint.of(target, point.index(), predict.get()).at(1));
	}

	private void hit(Minecraft client, LocalPlayer player, LivingEntity target) {
		if (look.index() < 2) {
			float[] rotation = rotation(player, target);
			Rotations.send(player, rotation[0], rotation[1]);
		}
		boolean stands = player.onGround() && !player.isInWater() && !player.onClimbable() && !player.isPassenger();
		if (kind.index() == 0 && stands) {
			if (player.isSprinting()) {
				player.connection.send(new ServerboundPlayerCommandPacket(player, ServerboundPlayerCommandPacket.Action.STOP_SPRINTING));
			}
			// The server thinks you are falling for a moment.
			Warp.send(player, player.position().add(0, 0.0625, 0));
			Warp.send(player, player.position());
		} else if (kind.index() == 1) {
			player.connection.send(new ServerboundPlayerCommandPacket(player, ServerboundPlayerCommandPacket.Action.STOP_SPRINTING));
			player.connection.send(new ServerboundPlayerCommandPacket(player, ServerboundPlayerCommandPacket.Action.START_SPRINTING));
		}
		boolean sprinting = player.isSprinting();
		Targets.attack(client, target);
		if (sprinting) {
			player.setSprinting(true);
			if (kind.index() == 0 && stands) {
				player.connection.send(new ServerboundPlayerCommandPacket(player, ServerboundPlayerCommandPacket.Action.START_SPRINTING));
			}
		}
	}

	private static void arm(Minecraft client, boolean axeFirst) {
		int slot = axeFirst ? Hotbar.find(client, stack -> stack.is(ItemTags.AXES)) : -1;
		if (slot < 0) {
			slot = de.novaclient.util.Items.bestHotbarSlot(client, stack -> stack.has(DataComponents.WEAPON)
					? stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).compute(Attributes.ATTACK_DAMAGE, 1, EquipmentSlot.MAINHAND)
							* (stack.is(ItemTags.SWORDS) ? 1.5 : 1)
					: 0);
		}
		if (slot >= 0 && slot != client.player.getInventory().getSelectedSlot()) {
			Hotbar.select(client, slot);
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (!show.on()) {
			return;
		}
		canvas.throughWalls(true);
		for (int i = 0; i < targets.size(); i++) {
			LivingEntity target = targets.get(i);
			Vec3 at = target.getPosition(partialTick);
			int tint = Colors.mix(color.argb(), 0xFFFFFFFF, i == 0 ? flash * 0.7F : 0);
AABB box = target.getDimensions(target.getPose()).makeBoundingBox(at).inflate(0.05 + 0.06 * (i == 0 ? flash : 0));
			float strength = i == 0 ? 1 : 0.45F;
			if (mark.index() == 1) {
				canvas.box(box, tint, i == 0 ? 0.16F + 0.2F * flash : 0.06F, 0.02F);
			} else {
				if (mark.index() == 0) {
					canvas.box(box, Colors.fade(tint, strength), 0.05F + 0.22F * flash * strength, 0);
					Marks.corners(canvas, box, Colors.fade(tint, strength), 0.28F);
				}
				canvas.ground(Shape.RING, at.x, at.y + 0.04, at.z, target.getBbWidth() * (1.5F + 0.5F * flash), 0, Colors.fade(tint, strength), 1, 0.86F, 0.045F, 0);
				if (i == 0) {
					canvas.ground(Shape.ARC, at.x, at.y + 0.045, at.z, target.getBbWidth() * 1.9F, AnimationManager.time() * 2.4F, tint, 1, 0.88F, 0.05F, 0.3F);
				}
			}
			if (mark.index() == 3 && i == 0) {
				canvas.tracer(box.getCenter(), 2, Colors.fade(tint, 0.7F));
			}
		}
	}
}
