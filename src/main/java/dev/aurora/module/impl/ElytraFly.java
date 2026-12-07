package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.setting.BoolSetting;
import dev.aurora.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Extra control while gliding: hold forward to accelerate, jump to climb, sneak to brake. */
public class ElytraFly extends Module {
	public final NumberSetting boost = add(new NumberSetting("Boost", 0.04, 0.01, 0.2, 0.01));
	public final NumberSetting maxSpeed = add(new NumberSetting("Max Speed", 2.0, 0.8, 4.0, 0.1));
	public final BoolSetting brake = add(new BoolSetting("Sneak To Brake", true));
	public final BoolSetting climb = add(new BoolSetting("Jump To Climb", true));

	public ElytraFly() {
		super("ElytraFly", "Faster, steerable elytra flight", Category.UTILITY);
	}

	@Override
	public void onTick(Minecraft mc) {
		var p = mc.player;
		if (p == null || mc.screen != null || !p.isFallFlying()) {
			return;
		}
		Vec3 v = p.getDeltaMovement();
		Vec3 look = p.getLookAngle();
		if (mc.options.keyUp.isDown() && v.length() < maxSpeed.value) {
			v = v.add(look.scale(boost.value));
		}
		if (climb.value && mc.options.keyJump.isDown()) {
			v = new Vec3(v.x, Math.max(v.y, 0.0) + 0.05, v.z);
		}
		if (brake.value && mc.options.keyShift.isDown()) {
			v = v.scale(0.85);
		}
		p.setDeltaMovement(v);
	}
}
