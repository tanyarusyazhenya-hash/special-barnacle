package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.setting.BoolSetting;
import dev.aurora.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Tells the server you are on the ground shortly before a hard landing. Off while MaceAura is on, because the mace needs the fall height. */
public class NoFall extends Module {
	public final NumberSetting distance = add(new NumberSetting("Min Fall Distance", 3.0, 2.0, 10.0, 0.5));

	public NoFall() {
		super("NoFall", "Cancels fall damage", Category.UTILITY);
	}

	@Override
	public void onTick(Minecraft mc) {
		var p = mc.player;
		if (p == null || p.connection == null || p.isFallFlying() || p.getAbilities().flying
			|| dev.aurora.module.ModuleManager.maceAura.isEnabled()) {
			return;
		}
		if (p.fallDistance > distance.value && !p.onGround()) {
			p.connection.send(new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.StatusOnly(true, p.horizontalCollision));
		}
	}
}
