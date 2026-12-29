package com.pkoka5.ironmanbankarchitect.organize;

import com.pkoka5.ironmanbankarchitect.util.BundledTable;
import java.io.IOException;
import java.util.*;
import java.util.function.IntPredicate;
import java.util.stream.Collectors;

/** How many copies of an item its emote-clue STASH units still need. */
public final class ClueStashItems
{
	private static final List<Unit> UNITS = load();

	private ClueStashItems() { }

	/** Object IDs of every STASH unit in the table. */
	public static Set<Integer> unitIds()
	{
		return UNITS.stream().map(unit -> unit.id).collect(Collectors.toCollection(LinkedHashSet::new));
	}

	/**
	 * Reads the lists the STASH Tracker plugin saves for an account. It removes a list that becomes
	 * empty, so built units alone still prove that none are filled.
	 *
	 * @return object IDs of filled units, or null when the tracker has saved nothing
	 */
	public static Set<Integer> filledUnits(String trackerBuilt, String trackerFilled)
	{
		if (trackerBuilt == null && trackerFilled == null) return null;
		Set<String> names = trackerFilled == null ? Collections.emptySet()
			: new HashSet<>(Arrays.asList(trackerFilled.split(",")));
		return UNITS.stream().filter(unit -> names.contains(unit.trackerName)).map(unit -> unit.id)
			.collect(Collectors.toSet());
	}

	/**
	 * Advice for one bank item, or an empty string when no STASH unit uses it.
	 * Each unit holds its own copy, so an item shared by two empty units is needed twice.
	 * Where a clue accepts alternatives, only the first one in the bank is reserved for it.
	 *
	 * @param filled object IDs of filled units, or null when they are unknown
	 */
	public static String note(int itemId, int quantity, IntPredicate inBank, Set<Integer> filled)
	{
		List<Unit> unfilled = UNITS.stream().filter(unit -> unit.uses(itemId))
			.filter(unit -> filled == null || !filled.contains(unit.id)).collect(Collectors.toList());
		if (unfilled.isEmpty()) return UNITS.stream().noneMatch(unit -> unit.uses(itemId)) ? ""
			: "Clues: no need to keep one, every STASH unit that uses it is filled.";
		List<Unit> needed = unfilled.stream().filter(unit -> unit.reserves(itemId, inBank)).collect(Collectors.toList());
		if (needed.isEmpty()) return "Clues: no need to keep this one, another item in your bank covers it.";
		int count = needed.size();
		String places = " (" + needed.stream().map(unit -> unit.tier + ": " + unit.place).collect(Collectors.joining("; ")) + ").";
		if (filled == null) return "Clues: used by " + count + " STASH unit" + (count == 1 ? "" : "s") + places
			+ "\nTurn on the STASH Tracker plugin and open a STASH chart once to leave out the filled ones.";
		return (quantity > count ? "Clues: keep " + count + " of your " + quantity
			: "Clues: keep " + count + (quantity < count ? ", you have " + quantity + " here" : ""))
			+ " for unfilled STASH unit" + (count == 1 ? "" : "s") + places;
	}

	/** One line for the bank hover, only while a unit still needs the item; empty when that is unknown. */
	public static String shortNote(int itemId, IntPredicate inBank, Set<Integer> filled)
	{
		if (filled == null) return "";
		List<String> places = UNITS.stream().filter(unit -> !filled.contains(unit.id) && unit.reserves(itemId, inBank))
			.map(unit -> unit.place).collect(Collectors.toList());
		return places.isEmpty() ? "" : "Clues: keep " + places.size() + " (" + String.join(", ", places) + ")";
	}

	private static List<Unit> load()
	{
		List<Unit> units = new ArrayList<>();
		try
		{
			BundledTable.read(ClueStashItems.class.getResourceAsStream("clue-stash-items.tsv"),
				"clue STASH items", false, true, (line, fields) -> {
					if (fields.length != 5) throw new IOException("Invalid clue STASH row: " + line);
					List<int[]> items = new ArrayList<>();
					for (String alternatives : fields[3].split(";"))
						items.add(Arrays.stream(alternatives.split(",")).mapToInt(Integer::parseInt).toArray());
					units.add(new Unit(Integer.parseInt(fields[0]), fields[1], fields[2], items, fields[4]));
				});
		}
		catch (IOException | NumberFormatException ex)
		{
			throw new IllegalStateException("Cannot read clue STASH items", ex);
		}
		return Collections.unmodifiableList(units);
	}

	private static final class Unit
	{
		private final int id;
		private final String tier;
		private final String place;
		private final List<int[]> items;
		private final String trackerName;

		private Unit(int id, String tier, String place, List<int[]> items, String trackerName)
		{
			this.id = id;
			this.tier = tier;
			this.place = place;
			this.items = items;
			this.trackerName = trackerName;
		}

		private boolean uses(int itemId)
		{
			return items.stream().anyMatch(alternatives -> Arrays.stream(alternatives).anyMatch(id -> id == itemId));
		}

		/** Whether this item, rather than a preferred alternative in the bank, is the one to keep. */
		private boolean reserves(int itemId, IntPredicate inBank)
		{
			return items.stream().anyMatch(alternatives -> Arrays.stream(alternatives)
				.filter(id -> id == itemId || inBank.test(id)).limit(1).anyMatch(id -> id == itemId));
		}
	}
}
