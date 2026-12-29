package com.pkoka5.ironmanbankarchitect.organize;

import static org.junit.Assert.*;

import java.util.*;
import org.junit.Test;

public class ClueStashItemsTest
{
	private static final int RUNE_PLATELEGS = 1079;
	private static final int JIGGIG = 29021;
	private static final int OBELISK = 29009;
	private static final int CLIMBING_BOOTS = 3105;
	private static final int GILDED_CLIMBING_BOOTS = 23413;
	private static final int SHADOW_DUNGEON = 29027;

	@Test public void eachUnfilledUnitNeedsItsOwnCopy()
	{
		String both = note(RUNE_PLATELEGS, 3);
		assertTrue(both, both.startsWith("Clues: keep 2 of your 3 for unfilled STASH units ("));
		assertTrue(both, both.contains("Hard: Jiggig"));
		assertTrue(note(RUNE_PLATELEGS, 2), note(RUNE_PLATELEGS, 2).startsWith("Clues: keep 2 for unfilled STASH units ("));
		assertTrue(note(RUNE_PLATELEGS, 1), note(RUNE_PLATELEGS, 1).startsWith("Clues: keep 2, you have 1 here for"));
	}

	@Test public void filledUnitsNoLongerReserveACopy()
	{
		String one = note(RUNE_PLATELEGS, 3, JIGGIG);
		assertTrue(one, one.startsWith("Clues: keep 1 of your 3 for unfilled STASH unit ("));
		assertFalse(one, one.contains("Jiggig"));
		assertEquals("Clues: no need to keep one, every STASH unit that uses it is filled.",
			note(RUNE_PLATELEGS, 3, JIGGIG, OBELISK));
	}

	@Test public void anUnreadChartIsReportedInsteadOfGuessed()
	{
		String unknown = ClueStashItems.note(RUNE_PLATELEGS, 3, id -> true, null);
		assertTrue(unknown, unknown.startsWith("Clues: used by 2 STASH units ("));
		assertTrue(unknown, unknown.contains("Turn on the STASH Tracker plugin"));
		assertFalse(unknown, unknown.contains("keep"));
	}

	@Test public void onlyOneAcceptedAlternativeIsReserved()
	{
		Set<Integer> filled = new HashSet<>(ClueStashItems.unitIds());
		filled.remove(SHADOW_DUNGEON);
		Set<Integer> bank = new HashSet<>(Arrays.asList(CLIMBING_BOOTS, GILDED_CLIMBING_BOOTS));
		assertTrue(ClueStashItems.note(CLIMBING_BOOTS, 1, bank::contains, filled).startsWith("Clues: keep 1 "));
		assertTrue(ClueStashItems.note(GILDED_CLIMBING_BOOTS, 1, bank::contains, filled).contains("another item in your bank covers it"));
		bank.remove(CLIMBING_BOOTS);
		assertTrue(ClueStashItems.note(GILDED_CLIMBING_BOOTS, 1, bank::contains, filled).startsWith("Clues: keep 1 "));
	}

	@Test public void itemsNoStashUnitUsesHaveNoNote()
	{
		assertEquals("", note(995, 1));
		assertEquals("", note(1139, 3));
		assertEquals(119, ClueStashItems.unitIds().size());
	}

	@Test public void filledUnitsComeFromTheTrackersSavedLists()
	{
		assertNull("Nothing saved is not the same as nothing filled", ClueStashItems.filledUnits(null, null));
		assertEquals(Collections.emptySet(), ClueStashItems.filledUnits("LIMESTONE_MINE", null));
		assertEquals(new HashSet<>(Arrays.asList(28965, 55403)),
			ClueStashItems.filledUnits("", "AL_KHARID_SCORPION_MINE,TWILIGHT_TEMPLE_MINE,A_FUTURE_UNIT"));
	}

	@Test public void theBankHoverOnlyShowsWhatIsStillNeeded()
	{
		assertEquals("Clues: keep 2 (East of the Level 19 Wilderness Obelisk, Jiggig)", hover(RUNE_PLATELEGS));
		assertEquals("Clues: keep 1 (Jiggig)", hover(RUNE_PLATELEGS, OBELISK));
		assertEquals("", hover(RUNE_PLATELEGS, JIGGIG, OBELISK));
		assertEquals("", hover(995));
		assertEquals("Unknown units", "", ClueStashItems.shortNote(RUNE_PLATELEGS, id -> true, null));
	}

	@Test public void aSlotWithoutAnItemHasNoNotes()
	{
		// The bank briefly reports item -1 for a slot while it is redrawn after a withdrawal.
		assertEquals("", ClueStashItems.shortNote(-1, id -> false, Collections.emptySet()));
	}

	private static String hover(int id, Integer... filled)
	{
		return ClueStashItems.shortNote(id, owned -> owned == id, new HashSet<>(Arrays.asList(filled)));
	}

	private static String note(int id, int quantity, Integer... filled)
	{
		return ClueStashItems.note(id, quantity, owned -> owned == id, new HashSet<>(Arrays.asList(filled)));
	}
}
