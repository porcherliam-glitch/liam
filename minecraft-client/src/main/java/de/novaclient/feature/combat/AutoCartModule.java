package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.OneShotModule;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Explosions;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Rail, TNT minecart and bow in one go. */
public final class AutoCartModule extends OneShotModule {
	private final BoolSetting bow = bool("bow", "Danach den Bogen nehmen", true);
	private final NumberSetting carts = number("carts", "Anzahl Loren", 1, 1, 4, 1);
	private final BoolSetting safe = bool("safe", "Warnen, wenn du zu nah stehst", true);
	private final BoolSetting back = bool("back", "Ohne Bogen: altes Item zurück", true);
	private BlockPos rail;
	private int before;

	public AutoCartModule() {
		super("auto_cart", "AutoCart", Category.COMBAT, "Eigene Taste: setzt Schiene und TNT-Lore, wo du hinschaust, und nimmt den Bogen.");
	}

	@Override
	protected boolean step(Minecraft client, int step) {
		if (step == 0) {
			int slot = Hotbar.find(client, stack -> stack.is(ItemTags.RAILS));
			if (slot < 0 || !(client.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
				return fail(slot < 0 ? "Keine Schiene in der Hotbar" : "Schau auf einen Block");
			}
			double hurts = Explosions.damage(client.player, Vec3.atBottomCenterOf(hit.getBlockPos().above()), 4) * carts.get();
			if (safe.on() && hurts >= client.player.getHealth() + client.player.getAbsorptionAmount()) {
				Toasts.error(name(), "Geh weg, bevor du zündest: Die Explosion würde dich töten");
			}
			before = client.player.getInventory().getSelectedSlot();
			boolean onRail = client.level.getBlockState(hit.getBlockPos()).is(BlockTags.RAILS);
			rail = onRail ? hit.getBlockPos() : hit.getBlockPos().above();
			if (!onRail) {
				Hotbar.useOn(client, hit.getBlockPos(), Direction.UP, slot);
			}
			return true;
		}
		if (step <= carts.asInt()) {
			int slot = Hotbar.find(client, stack -> stack.is(Items.TNT_MINECART));
			if (slot < 0) {
				return fail("Keine TNT-Lore in der Hotbar");
			}
			Hotbar.useOn(client, rail, Direction.UP, slot);
			return true;
		}
		int slot = Hotbar.find(client, stack -> stack.is(Items.BOW) || stack.is(Items.CROSSBOW));
		if (bow.on() && slot >= 0) {
			Hotbar.select(client, slot);
		} else if (back.on()) {
			Hotbar.select(client, before);
		}
		return false;
	}
}
