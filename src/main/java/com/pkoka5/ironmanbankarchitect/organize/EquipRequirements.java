package com.pkoka5.ironmanbankarchitect.organize;

import java.util.function.IntUnaryOperator;
import java.util.function.ToIntFunction;
import net.runelite.api.Skill;

/** Level requirements for equipping an item, as the game's own item params list them. */
public final class EquipRequirements
{
	// Skill param and level param pairs; skill values follow the Skill enum's order.
	private static final int[][] PARAMS = {
		{434, 436}, {435, 437}, {191, 613}, {579, 614}, {610, 615}, {611, 616}, {612, 617}};

	private EquipRequirements() { }

	/** True unless a listed level is missing: many items list nothing, and that must not block them. */
	public static boolean met(IntUnaryOperator params, ToIntFunction<Skill> realLevel)
	{
		for (int[] pair : PARAMS)
		{
			int skill = params.applyAsInt(pair[0]);
			// Battlestaves and blowpipes use the same params for the level to make them,
			// so only skills that really gate equipment count.
			if ((skill >= 0 && skill <= Skill.MAGIC.ordinal()
				|| skill == Skill.AGILITY.ordinal() || skill == Skill.SLAYER.ordinal())
				&& realLevel.applyAsInt(Skill.values()[skill]) < params.applyAsInt(pair[1])) return false;
		}
		return true;
	}
}
