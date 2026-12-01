package dev.aurora.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Human-like camera turning. Instead of moving a fixed step toward the target, the angular speed
 * accelerates and slows down (like a hand on a mouse), has a little noise, sometimes overshoots the
 * target and corrects, and every step is rounded to what a mouse at your sensitivity can produce.
 * One instance per module so the speed carries over between ticks.
 */
public final class Aim {
	private double vy, vp;
	private float overYaw, overPitch;
	private int overLeft;

	/** Call when the target changes: maybe plan an overshoot. */
	public void newTarget() {
		ThreadLocalRandom r = ThreadLocalRandom.current();
		if (r.nextDouble() < 0.35) {
			overYaw = (float) ((r.nextBoolean() ? 1 : -1) * (1.2 + r.nextDouble() * 2.3));
			overPitch = (float) ((r.nextBoolean() ? 1 : -1) * (0.4 + r.nextDouble() * 1.1));
			overLeft = 5 + r.nextInt(5);
		} else {
			overLeft = 0;
		}
	}

	public void reset() {
		vy = 0;
		vp = 0;
		overLeft = 0;
	}

	/** rot = {yaw, pitch} to look at; maxSpeed in degrees per tick for yaw (pitch is a bit slower). */
	public void turn(LocalPlayer p, float[] rot, double maxSpeed, boolean gcdSteps) {
		ThreadLocalRandom r = ThreadLocalRandom.current();
		float ty = rot[0];
		float tp = rot[1];
		if (overLeft > 0) {
			overLeft--;
			ty += overYaw;
			tp += overPitch;
		}
		double ey = Mth.wrapDegrees(ty - p.getYRot());
		double ep = tp - p.getXRot();
		vy = accelerate(vy, ey, maxSpeed, r);
		vp = accelerate(vp, ep, maxSpeed * 0.7, r);
		double sy = vy;
		double sp = vp;
		if (gcdSteps) {
			double s = Minecraft.getInstance().options.sensitivity().get() * 0.6 + 0.2;
			double gcd = s * s * s * 8.0 * 0.15;
			sy = Math.round(sy / gcd) * gcd;
			sp = Math.round(sp / gcd) * gcd;
			if (Math.abs(ey) < gcd * 0.6) {
				sy = 0;
				vy *= 0.3;
			}
			if (Math.abs(ep) < gcd * 0.6) {
				sp = 0;
				vp *= 0.3;
			}
		}
		p.setYRot(p.getYRot() + (float) sy);
		p.setXRot(Mth.clamp(p.getXRot() + (float) sp, -90f, 90f));
	}

	private static double accelerate(double v, double err, double max, ThreadLocalRandom r) {
		double desired = Mth.clamp(err * 0.45, -max, max);
		double acc = Math.max(0.5, max * 0.4);
		v += Mth.clamp(desired - v, -acc, acc);
		if (Math.abs(err) > 1.0) {
			v += r.nextGaussian() * 0.04 * max;
		}
		return v;
	}
}
