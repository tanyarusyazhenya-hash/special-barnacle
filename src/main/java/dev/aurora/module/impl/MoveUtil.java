package dev.aurora.module.impl;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Helpers for modules that move the player from the pressed keys. */
final class MoveUtil {
	private MoveUtil() {
	}

	static boolean moving(Minecraft mc) {
		var o = mc.options;
		return o.keyUp.isDown() || o.keyDown.isDown() || o.keyLeft.isDown() || o.keyRight.isDown();
	}

	/** Horizontal velocity of the given speed in the direction of the pressed movement keys. */
	static Vec3 horizontal(Minecraft mc, double speed) {
		var o = mc.options;
		double f = (o.keyUp.isDown() ? 1 : 0) - (o.keyDown.isDown() ? 1 : 0);
		double s = (o.keyLeft.isDown() ? 1 : 0) - (o.keyRight.isDown() ? 1 : 0);
		if (f == 0 && s == 0) {
			return Vec3.ZERO;
		}
		double len = Math.sqrt(f * f + s * s);
		f /= len;
		s /= len;
		double yaw = Math.toRadians(mc.player.getYRot());
		double sin = Math.sin(yaw);
		double cos = Math.cos(yaw);
		return new Vec3((s * cos - f * sin) * speed, 0, (f * cos + s * sin) * speed);
	}
}
