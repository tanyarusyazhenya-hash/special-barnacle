package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.setting.BoolSetting;
import dev.aurora.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Client-side flight: hover in place, move with the movement keys, jump goes up and sneak goes down. Many servers kick for this. */
public class Fly extends Module {
	public final NumberSetting speed = add(new NumberSetting("Speed", 1.0, 0.1, 5.0, 0.1));
	public final NumberSetting vertical = add(new NumberSetting("Vertical Speed", 0.6, 0.1, 3.0, 0.1));
	public final BoolSetting antiKick = add(new BoolSetting("Anti-Kick Drop", true));
	private int tick;

	public Fly() {
		super("Fly", "Hover and fly with the movement keys", Category.UTILITY);
	}

	@Override
	public void onTick(Minecraft mc) {
		var p = mc.player;
		if (p == null || mc.screen != null || p.isFallFlying()) {
			return;
		}
		double vy = 0;
		if (mc.options.keyJump.isDown()) {
			vy = vertical.value;
		} else if (mc.options.keyShift.isDown()) {
			vy = -vertical.value;
		}
		if (antiKick.value && vy == 0 && ++tick % 20 == 0) {
			vy = -0.04;
		}
		Vec3 h = MoveUtil.horizontal(mc, speed.value);
		p.setDeltaMovement(h.x, vy, h.z);
		p.fallDistance = 0;
	}
}
