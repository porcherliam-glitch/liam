package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.OneShotModule;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Obsidian, crystal, hit: the whole sequence with one key. */
public final class AutoHitCrystalModule extends OneShotModule {
	private final NumberSetting delay = number("delay", "Pause zwischen den Schritten (Ticks)", 1, 1, 10, 1);
	private BlockPos base;

	public AutoHitCrystalModule() {
		super("auto_hit_crystal", "Auto Hit Crystal", Category.COMBAT, "Eigene Taste: Obsidian setzen, Kristall darauf, zünden.");
	}

	@Override
	protected boolean step(Minecraft client, int step) {
		pause(delay.asInt());
		if (step == 0) {
			if (!(client.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
				return fail("Schau auf einen Block");
			}
			if (AutoCrystalModule.canPlace(client, hit.getBlockPos())) {
				base = hit.getBlockPos();
				return true;
			}
			int slot = Hotbar.find(client, stack -> stack.is(Items.OBSIDIAN));
			if (slot < 0) {
				return fail("Kein Obsidian in der Hotbar");
			}
			base = hit.getBlockPos().relative(hit.getDirection());
			Hotbar.with(client, slot, () -> client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit));
			client.player.swing(InteractionHand.MAIN_HAND);
			return true;
		}
		if (step == 1) {
			int slot = Hotbar.find(client, stack -> stack.is(Items.END_CRYSTAL));
			if (slot < 0) {
				return fail("Keine Endkristalle in der Hotbar");
			}
			Hotbar.select(client, slot);
			Hotbar.useOn(client, base, Direction.UP, slot);
			return true;
		}
		for (Entity entity : client.level.getEntities(client.player, new AABB(base.above()).inflate(0.5), EndCrystal.class::isInstance)) {
			client.gameMode.attack(client.player, entity);
			client.player.swing(InteractionHand.MAIN_HAND);
			return false;
		}
		// The crystal comes from the server, which takes a moment.
		return step < 20;
	}
}
