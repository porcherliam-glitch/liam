package de.novaclient.feature.bot;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.fx.Marks;
import de.novaclient.fx.Shape;
import de.novaclient.fx.SoundFx;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Aim;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Miner;
import de.novaclient.util.Rotations;
import de.novaclient.util.Targets;
import de.novaclient.util.Work;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Takes your spawners down when a stranger comes near. */
public final class SpawnerProtectModule extends Module implements WorldEffect {
	private final NumberSetting range = number("range", "Fremde näher als", 32, 8, 100, 4);
	private final BoolSetting silk = bool("silk", "Spitzhacke mit Behutsamkeit nehmen", true);
	private final BoolSetting boxes = bool("boxes", "Auch Shulker-Kisten und Enderkisten einpacken", true);
	private final ModeSetting after = mode("after", "Danach", "Server verlassen", "Befehl schicken", "Nichts");
	private final TextSetting command = text("command", "Befehl", "/home", "zum Beispiel /home");
	private final BoolSetting show = bool("show", "Bewachte Blöcke und Umkreis zeigen", true);
	private final ThemedColor color = themedColor();
	private final List<BlockPos> guarded = new ArrayList<>();
	private boolean alarm;
	private int saved;
	private int look;

	public SpawnerProtectModule() {
		super("spawner_protect", "SpawnerProtect", Category.BOTS, "Baut deine Spawner und Shulker-Kisten ab, sobald ein Fremder kommt, und bringt dich in Sicherheit.");
		command.showIf(() -> after.index() == 1);
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		alarm = false;
		saved = 0;
		look = 0;
		guarded.clear();
	}

	private boolean isGuarded(BlockState state) {
		return state.is(Blocks.SPAWNER) || boxes.on() && (state.is(BlockTags.SHULKER_BOXES) || state.is(Blocks.ENDER_CHEST));
	}

	private static boolean hasSilk(ItemStack stack) {
		return stack.getEnchantments().entrySet().stream().anyMatch(entry -> entry.getKey().is(Enchantments.SILK_TOUCH));
	}

	@Override
	public void onTick(Minecraft client) {
		if (--look <= 0 || alarm) {
			look = 10;
			guarded.clear();
			BlockPos center = client.player.blockPosition();
			for (BlockPos pos : BlockPos.betweenClosed(center.offset(-5, -5, -5), center.offset(5, 5, 5))) {
				if (isGuarded(client.level.getBlockState(pos))) {
					guarded.add(pos.immutable());
				}
			}
		}
		if (!alarm) {
			for (Player player : client.level.players()) {
				// Negative numbers are figures of this client, which are not real.
				if (player != client.player && player.getId() >= 0 && !Targets.isFriend(player) && player.distanceTo(client.player) < range.get()) {
					alarm = true;
					Toasts.error(name(), player.getGameProfile().name() + " ist in der Nähe, packt ein");
					SoundFx.play("hit.bell", 0.8F, 0.7F);
				}
			}
			return;
		}
		for (BlockPos pos : guarded) {
			if (!Miner.inReach(client, pos)) {
				continue;
			}
			int tool = silk.on() ? Hotbar.find(client, stack -> stack.is(ItemTags.PICKAXES) && hasSilk(stack)) : -1;
			if (tool < 0) {
				Work.mine(client, pos, 80);
			} else {
				Hotbar.select(client, tool);
				float[] rotation = Aim.angles(client.player.getEyePosition(), Vec3.atCenterOf(pos));
				Rotations.look(rotation[0], rotation[1]);
				Miner.dig(client, pos);
			}
			if (client.level.getBlockState(pos).isAir()) {
				saved++;
			}
			return;
		}
		setEnabled(false);
		if (after.index() == 0) {
			client.getConnection().getConnection().disconnect(Component.literal("SpawnerProtect: ein Fremder war in der Nähe"));
		} else {
			Toasts.success(name(), "Alles eingepackt");
			String text = command.get().trim();
			if (after.index() == 1 && !text.isEmpty()) {
				client.player.connection.sendCommand(text.startsWith("/") ? text.substring(1) : text);
			}
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (!show.on()) {
			return;
		}
		int tint = alarm ? ThemeManager.ERROR : color.argb();
		Vec3 feet = client.player.getPosition(partialTick);
		float time = AnimationManager.time();
		canvas.ground(Shape.RING, feet.x, feet.y + 0.04, feet.z, range.asFloat(), 0, Colors.fade(tint, 0.35F), 1, 0.985F, 0.006F, 0);
		float wave = time * 0.35F % 1;
		canvas.ground(Shape.RING, feet.x, feet.y + 0.04, feet.z, range.asFloat(), 0, Colors.fade(tint, 0.35F * (1 - wave)), 1, 0.98F * wave, 0.012F, 0);
		canvas.throughWalls(true);
		for (BlockPos pos : guarded) {
			AABB box = new AABB(pos).inflate(0.02);
			canvas.box(box, tint, 0.08F + 0.05F * Mth.sin(time * (alarm ? 14 : 3)), 0);
			Marks.corners(canvas, box, tint, 0.3F);
		}
	}
}
