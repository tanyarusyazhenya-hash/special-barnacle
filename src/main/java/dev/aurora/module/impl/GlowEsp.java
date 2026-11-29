package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.module.ModuleManager;
import dev.aurora.setting.BoolSetting;
import dev.aurora.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.HashSet;
import java.util.Set;

/**
 * The game's own glow outline on players (and optionally mobs), through walls. It only changes how
 * you see them; the colour comes from the player's team, so it is white without teams.
 */
public class GlowEsp extends Module {
	public final BoolSetting players = add(new BoolSetting("Players", true));
	public final BoolSetting friendsToo = add(new BoolSetting("Friends", true));
	public final BoolSetting mobs = add(new BoolSetting("Mobs", false));
	public final NumberSetting range = add(new NumberSetting("Range", 64, 8, 128, 4));

	private final Set<Entity> glowing = new HashSet<>();

	public GlowEsp() {
		super("GlowEsp", "Game glow outline on players through walls", Category.RENDER);
	}

	@Override
	protected void onDisable() {
		for (Entity e : glowing) {
			e.setGlowingTag(false);
		}
		glowing.clear();
	}

	@Override
	public void onTick(Minecraft mc) {
		if (mc.level == null || mc.player == null) {
			glowing.clear();
			return;
		}
		Set<Entity> now = new HashSet<>();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e == mc.player || !(e instanceof LivingEntity) || e.distanceTo(mc.player) > range.value) {
				continue;
			}
			boolean ok;
			if (e instanceof Player p) {
				ok = players.value && (friendsToo.value || !ModuleManager.friends.isFriend(p));
			} else {
				ok = mobs.value;
			}
			if (ok) {
				e.setGlowingTag(true);
				now.add(e);
			}
		}
		for (Entity e : glowing) {
			if (!now.contains(e)) {
				e.setGlowingTag(false);
			}
		}
		glowing.clear();
		glowing.addAll(now);
	}
}
