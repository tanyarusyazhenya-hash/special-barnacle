package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.setting.BoolSetting;
import dev.aurora.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Faster ground movement: bunny hops with a boosted horizontal speed. */
public class Speed extends Module {
	public final NumberSetting speed = add(new NumberSetting("Speed", 0.35, 0.15, 1.0, 0.01));
	public final BoolSetting autoJump = add(new BoolSetting("Auto Jump", true));

	public Speed() {
		super("Speed", "Bunny hop with a speed boost", Category.UTILITY);
	}

	@Override
	public void onTick(Minecraft mc) {
		var p = mc.player;
		if (p == null || mc.screen != null || p.isFallFlying() || p.isInWater() || p.onClimbable()) {
			return;
		}
		if (!MoveUtil.moving(mc)) {
			return;
		}
		if (autoJump.value && p.onGround()) {
			mc.options.keyJump.setDown(true);
		}
		Vec3 h = MoveUtil.horizontal(mc, speed.value);
		Vec3 v = p.getDeltaMovement();
		p.setDeltaMovement(h.x, v.y, h.z);
	}
}
