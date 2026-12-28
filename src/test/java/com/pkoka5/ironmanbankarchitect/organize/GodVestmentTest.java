package com.pkoka5.ironmanbankarchitect.organize;

import static org.junit.Assert.*;

import com.pkoka5.ironmanbankarchitect.catalog.*;
import java.util.*;
import java.util.stream.Collectors;
import org.junit.Test;

/** Treasure Trails god vestments are prayer gear. Bonuses: https://oldschool.runescape.wiki/w/Vestment_robes. */
public class GodVestmentTest
{
	private static final int MONK_TOP = 1035, MONK_BOTTOM = 1033, WIZARD_TOP = 577;
	private static final int[] TOPS = {10458, 10460, 10462, 12193, 12253, 12265};
	private static final int[] LEGS = {10464, 10466, 10468, 12195, 12255, 12267};
	private static final Map<Integer,GearStats> STATS = new HashMap<>();
	static
	{
		STATS.put(MONK_TOP, robe(GearSlot.BODY,2,3,3));
		STATS.put(MONK_BOTTOM, robe(GearSlot.LEGS,2,3,3));
		STATS.put(WIZARD_TOP, robe(GearSlot.BODY,10,10,0));
		for (int id : TOPS) STATS.put(id, robe(GearSlot.BODY,4,4,6));
		for (int id : LEGS) STATS.put(id, robe(GearSlot.LEGS,4,4,5));
	}

	@Test
	public void vestmentsBeatZamorakMonkRobes()
	{
		for (int id : TOPS) assertEquals(id, selected(MONK_TOP, id));
		for (int id : LEGS) assertEquals(id, selected(MONK_BOTTOM, id));
	}

	@Test
	public void reviewedMagicArmourStillBeatsVestments()
	{
		for (int id : TOPS) assertEquals(WIZARD_TOP, selected(WIZARD_TOP, id));
	}

	/** The first armour piece in the Magic column, from the items the Ironman preset sends to Combat gear. */
	private static int selected(int... ids)
	{
		List<BankPreviewItem> gear = Arrays.stream(ids).mapToObj(CompositeItemCatalog.DEFAULT::describeOrUnknown)
			.filter(item -> PresetCategoryMapper.map(BankPresets.IRONMAN,item).getKey().equals("combat-gear"))
			.map(item -> new BankPreviewItem(item,1)).collect(Collectors.toList());
		GearItemSorter.GearLayout layout = GearItemSorter.plan(gear,id -> Optional.ofNullable(STATS.get(id)));
		Map<Integer,Integer> targets = GearItemSorter.setupTargets(layout,1000);
		return layout.getSetupRows().stream().map(BankPreviewItem::getItemId)
			.filter(id -> targets.get(id) % GearItemSorter.GRID_COLUMNS == GearStyle.MAGIC.ordinal()).findFirst().orElse(-1);
	}

	private static GearStats robe(GearSlot slot, int magicAttack, int magicDefence, int prayer)
	{
		return new GearStats(slot,0,0,0,magicAttack,0,0,0,prayer,0,0,0,magicDefence,0,0,0);
	}
}
