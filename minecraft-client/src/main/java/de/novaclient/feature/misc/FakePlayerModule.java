package de.novaclient.feature.misc;

import java.util.UUID;

import com.mojang.authlib.GameProfile;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.EquipmentSlot;

/** A copy of yourself to try out effects and combat modules. Only you see it. */
public final class FakePlayerModule extends Module {
	private static final int ID = -61337;

	private RemotePlayer copy;

	public FakePlayerModule() {
		super("fake_player", "Fake Player", Category.MISC, "Stellt eine Kopie von dir in die Welt, zum Ausprobieren.");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	public void onTick(Minecraft client) {
		if (copy != null && copy.level() == client.level && !copy.isRemoved()) {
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
	}

	@Override
	protected void onDisable(Minecraft client) {
		if (copy != null) {
			copy.discard();
			copy = null;
		}
	}
}
