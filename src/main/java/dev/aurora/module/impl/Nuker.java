package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.module.ModuleManager;
import dev.aurora.path.Pathfinder;
import dev.aurora.setting.BoolSetting;
import dev.aurora.setting.ModeSetting;
import dev.aurora.setting.NumberSetting;
import dev.aurora.util.CombatUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Breaks the blocks around you. Survival mining is one block at a time (the game allows nothing
 * else), so it always picks the closest allowed block; in creative it can break several per tick.
 * It never touches containers, unbreakable blocks or anything next to lava, and by default only
 * blocks you could actually see (so anti-cheat reach/visibility checks have less to complain about).
 * Off by default every launch.
 */
public class Nuker extends Module {
	public final ModeSetting mode = add(new ModeSetting("Blocks", "All", "All", "Ores Only", "Same As Looked At", "Flat Layer"));
	public final NumberSetting range = add(new NumberSetting("Range", 4.0, 1.0, 6.0, 0.5));
	public final NumberSetting perTick = add(new NumberSetting("Blocks Per Tick (creative)", 3, 1, 12, 1));
	public final BoolSetting visibleOnly = add(new BoolSetting("Only Visible Blocks", true));
	public final BoolSetting protectBelow = add(new BoolSetting("Never Break Block Under You", true));
	public final BoolSetting skipContainers = add(new BoolSetting("Skip Containers", true));
	public final BoolSetting autoTool = add(new BoolSetting("Auto Tool", true));
	public final BoolSetting rotate = add(new BoolSetting("Rotate", true));
	public final NumberSetting turnSpeed = add(new NumberSetting("Turn Speed", 45, 10, 180, 5));

	private String status = "Idle";
	private BlockPos current;
	private net.minecraft.world.level.block.Block sameAs;

	public Nuker() {
		super("Nuker", "Breaks blocks around you", Category.WORLD);
		perTick.visibleWhen(() -> true);
		turnSpeed.visibleWhen(() -> rotate.value);
	}

	@Override
	public boolean persistEnabled() {
		return false;
	}

	@Override
	public String info() {
		return status;
	}

	@Override
	protected void onEnable() {
		sameAs = null;
		current = null;
	}

	@Override
	public void onTick(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null || mc.level == null || mc.gameMode == null || mc.screen != null || !p.isAlive()
			|| ModuleManager.freecam.isEnabled()) {
			return;
		}
		if (mode.is("Same As Looked At")) {
			if (sameAs == null && mc.hitResult instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK) {
				sameAs = mc.level.getBlockState(bhr.getBlockPos()).getBlock();
			}
			if (sameAs == null) {
				status = "Look at a block";
				return;
			}
		} else {
			sameAs = null;
		}

		boolean creative = p.getAbilities().instabuild;
		int want = creative ? perTick.i() : 1;
		Vec3 eye = p.getEyePosition();
		int r = (int) Math.ceil(range.value);
		BlockPos origin = BlockPos.containing(eye);
		BlockPos feet = p.blockPosition();

		java.util.List<BlockPos> found = new java.util.ArrayList<>();
		for (int dx = -r; dx <= r; dx++) {
			for (int dy = -r; dy <= r; dy++) {
				for (int dz = -r; dz <= r; dz++) {
					BlockPos pos = origin.offset(dx, dy, dz);
					if (eye.distanceTo(Vec3.atCenterOf(pos)) > range.value) {
						continue;
					}
					if (allowed(mc, p, pos, feet)) {
						found.add(pos);
					}
				}
			}
		}
		if (found.isEmpty()) {
			status = "Nothing to break";
			current = null;
			return;
		}
		found.sort(java.util.Comparator.comparingDouble(b -> eye.distanceToSqr(Vec3.atCenterOf(b))));

		int done = 0;
		for (BlockPos pos : found) {
			if (done >= want) {
				break;
			}
			if (visibleOnly.value && !visible(mc, eye, pos)) {
				continue;
			}
			BlockState state = mc.level.getBlockState(pos);
			Vec3 center = Vec3.atCenterOf(pos);
			if (rotate.value && !creative) {
				CombatUtil.turn(p, CombatUtil.rotationsTo(eye, center), turnSpeed.f());
			}
			Direction face = Direction.getApproximateNearest(eye.subtract(center));
			if (creative) {
				mc.gameMode.startDestroyBlock(pos, face);
			} else {
				if (autoTool.value) {
					tool(p, state);
				}
				mc.gameMode.continueDestroyBlock(pos, face);
			}
			p.swing(InteractionHand.MAIN_HAND);
			current = pos;
			status = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
			done++;
		}
		if (done == 0) {
			status = "No visible blocks";
		}
	}

	private boolean allowed(Minecraft mc, LocalPlayer p, BlockPos pos, BlockPos feet) {
		BlockState s = mc.level.getBlockState(pos);
		if (s.isAir() || !s.getFluidState().isEmpty() || s.getDestroySpeed(mc.level, pos) < 0) {
			return false;
		}
		if (skipContainers.value && mc.level.getBlockEntity(pos) != null) {
			return false;
		}
		if (protectBelow.value && pos.getX() == feet.getX() && pos.getZ() == feet.getZ() && pos.getY() < feet.getY()) {
			return false;
		}
		if (mode.is("Flat Layer") && pos.getY() < feet.getY()) {
			return false;
		}
		String id = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
		if (mode.is("Ores Only") && !id.endsWith("_ore") && !id.equals("ancient_debris") && !id.equals("nether_quartz_ore")) {
			return false;
		}
		if (mode.is("Same As Looked At") && s.getBlock() != sameAs) {
			return false;
		}
		if (Pathfinder.hazard(s)) {
			return false;
		}
		for (Direction d : Direction.values()) {
			if (mc.level.getBlockState(pos.relative(d)).getFluidState().is(FluidTags.LAVA)) {
				return false;
			}
		}
		return true;
	}

	/** True if a straight line from the eyes reaches this block first. */
	private boolean visible(Minecraft mc, Vec3 eye, BlockPos pos) {
		Vec3 c = Vec3.atCenterOf(pos);
		BlockHitResult hit = mc.level.clip(new ClipContext(eye, c, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE,
			mc.player));
		return hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(pos);
	}

	private void tool(LocalPlayer p, BlockState state) {
		int best = -1;
		float bestSpeed = 1f;
		for (int i = 0; i < 9; i++) {
			ItemStack st = p.getInventory().getItem(i);
			float speed = st.getDestroySpeed(state);
			if (speed > bestSpeed) {
				bestSpeed = speed;
				best = i;
			}
		}
		if (best >= 0 && p.getInventory().getSelectedSlot() != best) {
			p.getInventory().setSelectedSlot(best);
		}
	}
}
