package de.novaclient.feature.movement;

import de.novaclient.fx.SoundFx;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Water bucket in the last moment before hitting the ground. */
public final class AutoMlgModule extends Module {
	private final NumberSetting height = number("height", "Ab Fallhöhe", 4, 3, 20, 1);
	private final BoolSetting others = bool("others", "Sonst Pulverschnee, Netz, Heuballen oder Schleim", true);
	private final BoolSetting sound = bool("sound", "Ton, wenn es geklappt hat", true);
	private final BoolSetting pickUp = bool("pick_up", "Wasser wieder aufheben", true);
	private int waterTicks;

	public AutoMlgModule() {
		super("auto_mlg", "Auto MLG", Category.MOVEMENT, "Rettet dich beim Fallen mit Wassereimer, Pulverschnee, Spinnennetz, Heuballen oder Schleimblock, auch im Nether.");
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (waterTicks > 0) {
			waterTicks--;
			int bucket = Hotbar.find(client, stack -> stack.is(Items.BUCKET));
			if (pickUp.on() && waterTicks < 12 && bucket >= 0 && (player.isInWater() || player.getInBlockState().is(Blocks.POWDER_SNOW))) {
				Hotbar.useLooking(client, bucket, player.getYRot(), 90);
				waterTicks = 0;
			}
			return;
		}
		if (player.onGround() || player.fallDistance < height.get() || player.isFallFlying() || player.isInWater()) {
			return;
		}
		// Water vanishes at once in the Nether.
		int slot = client.level.dimension() == Level.NETHER ? -1 : Hotbar.find(client, stack -> stack.is(Items.WATER_BUCKET));
		for (Item item : new Item[] {Items.POWDER_SNOW_BUCKET, Items.COBWEB, Items.SLIME_BLOCK, Items.HAY_BLOCK, Items.HONEY_BLOCK}) {
			slot = slot < 0 && others.on() ? Hotbar.find(client, stack -> stack.is(item)) : slot;
		}
		if (slot < 0) {
			return;
		}
		Vec3 eyes = player.getEyePosition();
		Vec3 below = eyes.subtract(0, 4.3 + Math.min(0, player.getDeltaMovement().y + 1) * -0.2, 0);
		BlockHitResult hit = client.level.clip(new ClipContext(eyes, below, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
		if (hit.getType() == HitResult.Type.BLOCK) {
			Hotbar.useLooking(client, slot, player.getYRot(), 90);
			waterTicks = 20;
			if (sound.on()) {
				SoundFx.play("hit.pling", 0.4F, 1.3F);
			}
		}
	}
}
