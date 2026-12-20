package dev.signoff.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.player.Player;

/**
 * Selects which entities can use the decoration draw distance and the hidden
 * object check.
 */
public final class EntityRenderFilter {
	private EntityRenderFilter() {
	}

	/**
	 * Static decorations that are small or unreadable at long range.
	 */
	public static boolean isDecoration(final Entity entity) {
		return entity instanceof ArmorStand
			|| entity instanceof ItemFrame
			|| entity instanceof Painting
			|| entity instanceof LeashFenceKnotEntity;
	}

	/**
	 * Entities that can be hidden when solid blocks block every view of them.
	 * Players, named entities, glowing entities, leashed entities, and vehicles
	 * stay visible so that gameplay information is not lost.
	 */
	public static boolean canBeOccluded(final Entity entity) {
		if (entity instanceof Player
			|| entity.isPassenger()
			|| entity.isVehicle()
			|| entity.isInvisible()
			|| entity.hasCustomName()
			|| entity.isCurrentlyGlowing()) {
			return false;
		}

		if (entity instanceof Leashable leashable && leashable.getLeashHolder() != null) {
			return false;
		}

		return entity != Minecraft.getInstance().getCameraEntity();
	}
}
