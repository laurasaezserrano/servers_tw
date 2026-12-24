package es.deusto.ingenieria.sd.ecoembes.entity;

public enum FillLevel {
	GREEN,   // there is room for more containers
	ORANGE,  // limited space
	RED;     // dumpster full

	/**
	 * IAG - Claude method support
	 * Derives the fill level from the occupancy (containers / capacity):
	 * below 50% -> GREEN, below 100% -> ORANGE, otherwise RED.
	 */
	public static FillLevel fromOccupancy(int containers, int capacity) {
		if (capacity <= 0) {
			return RED;
		}
		double ratio = (double) containers / capacity;
		if (ratio < 0.5) {
			return GREEN;
		}
		return ratio < 1.0 ? ORANGE : RED;
	}
}
