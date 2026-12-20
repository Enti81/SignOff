package dev.signoff.client;

public final class DistanceCheck {
	private DistanceCheck() {
	}

	/**
	 * Returns true when the point is farther than maxDistance from the second point.
	 * A value of 0 or less disables the check.
	 */
	public static boolean isBeyond(
		final double x,
		final double y,
		final double z,
		final double otherX,
		final double otherY,
		final double otherZ,
		final double maxDistance
	) {
		if (maxDistance <= 0.0) {
			return false;
		}

		double dx = x - otherX;
		double dy = y - otherY;
		double dz = z - otherZ;
		return dx * dx + dy * dy + dz * dz > maxDistance * maxDistance;
	}
}
