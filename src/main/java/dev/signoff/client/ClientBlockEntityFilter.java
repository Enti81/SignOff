package dev.signoff.client;

import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BellBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ConduitBlockEntity;
import net.minecraft.world.level.block.entity.CopperGolemStatueBlockEntity;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.entity.EnchantingTableBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.entity.PotentSulfurBlockEntity;
import net.minecraft.world.level.block.entity.ShelfBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;

/**
 * Selects the client-only visual block entities that SignOff can skip.
 */
public final class ClientBlockEntityFilter {
	private ClientBlockEntityFilter() {
	}

	public static boolean isDistantVisual(final BlockEntity blockEntity) {
		return blockEntity instanceof ChestBlockEntity
			|| blockEntity instanceof EnderChestBlockEntity
			|| blockEntity instanceof ShulkerBoxBlockEntity
			|| blockEntity instanceof BellBlockEntity
			|| blockEntity instanceof EnchantingTableBlockEntity
			|| blockEntity instanceof CampfireBlockEntity
			|| blockEntity instanceof ConduitBlockEntity
			|| blockEntity instanceof SpawnerBlockEntity
			|| blockEntity instanceof TrialSpawnerBlockEntity
			|| blockEntity instanceof VaultBlockEntity
			|| blockEntity instanceof SkullBlockEntity
			|| blockEntity instanceof PotentSulfurBlockEntity;
	}

	/**
	 * Decorative block entities whose renderer has no visible purpose far from
	 * the camera. Signs are not in this list because sign text has its own
	 * distance setting.
	 */
	public static boolean isDrawDistanceLimited(final BlockEntity blockEntity) {
		return blockEntity instanceof ChestBlockEntity
			|| blockEntity instanceof EnderChestBlockEntity
			|| blockEntity instanceof ShulkerBoxBlockEntity
			|| blockEntity instanceof BellBlockEntity
			|| blockEntity instanceof EnchantingTableBlockEntity
			|| blockEntity instanceof LecternBlockEntity
			|| blockEntity instanceof CampfireBlockEntity
			|| blockEntity instanceof ConduitBlockEntity
			|| blockEntity instanceof SpawnerBlockEntity
			|| blockEntity instanceof TrialSpawnerBlockEntity
			|| blockEntity instanceof VaultBlockEntity
			|| blockEntity instanceof SkullBlockEntity
			|| blockEntity instanceof BannerBlockEntity
			|| blockEntity instanceof DecoratedPotBlockEntity
			|| blockEntity instanceof BrushableBlockEntity
			|| blockEntity instanceof CopperGolemStatueBlockEntity
			|| blockEntity instanceof ShelfBlockEntity;
	}

	/**
	 * Block entities whose renderers show something that can be seen through
	 * blocks or at long range. They must not be hidden by the occlusion check.
	 */
	public static boolean isOcclusionExcluded(final BlockEntity blockEntity) {
		BlockEntityType<?> type = blockEntity.getType();
		return type == BlockEntityTypes.BEACON
			|| type == BlockEntityTypes.END_GATEWAY
			|| type == BlockEntityTypes.STRUCTURE_BLOCK
			|| type == BlockEntityTypes.PISTON
			|| type == BlockEntityTypes.TEST_INSTANCE_BLOCK;
	}
}
