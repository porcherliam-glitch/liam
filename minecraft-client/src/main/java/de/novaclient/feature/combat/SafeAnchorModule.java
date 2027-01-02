package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Explosions;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class SafeAnchorModule extends Module {
	private final ModeSetting block = mode("block", "Schutzblock", "Glowstone zuerst", "Obsidian zuerst", "Irgendein Block");
	private final BoolSetting loaded = bool("loaded", "Erst wenn der Anker geladen ist", true);
	private final NumberSetting least = number("least", "Nur, wenn er dir so viel Schaden macht", 4, 0, 20, 0.5);
	private final BoolSetting high = bool("high", "Zwei Blöcke hoch", false);

	public SafeAnchorModule() {
		super("safe_anchor", "Safe Anchor", Category.COMBAT, "Setzt einen Schutzblock zwischen dich und den geladenen Seelenanker.");
	}

	private int slot(Minecraft client) {
		if (block.index() == 2) {
			return Hotbar.blocks(client);
		}
		int first = Hotbar.find(client, stack -> stack.is(block.index() == 0 ? Items.GLOWSTONE : Items.OBSIDIAN));
		return first >= 0 ? first : Hotbar.find(client, stack -> stack.is(Items.GLOWSTONE) || stack.is(Items.OBSIDIAN) || stack.is(Items.COBBLESTONE));
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.screen != null || !(client.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
			return;
		}
		BlockState state = client.level.getBlockState(hit.getBlockPos());
		if (!state.is(Blocks.RESPAWN_ANCHOR) || loaded.on() && state.getValue(RespawnAnchorBlock.CHARGE) == 0) {
			return;
		}
		if (Explosions.damage(client.player, Vec3.atCenterOf(hit.getBlockPos()), Explosions.ANCHOR) < least.get()) {
			return; // Far enough away or protected already
		}
		Vec3 way = client.player.position().subtract(Vec3.atBottomCenterOf(hit.getBlockPos()));
		BlockPos shield = hit.getBlockPos().relative(Direction.getApproximateNearest(way.x, 0, way.z));
		for (int up = 0; up <= (high.on() ? 1 : 0); up++) {
			BlockPos pos = shield.above(up);
			if (client.level.getBlockState(pos).canBeReplaced() && !client.player.getBoundingBox().intersects(new AABB(pos))) {
				Hotbar.place(client, pos, slot(client));
				return;
			}
		}
	}
}
