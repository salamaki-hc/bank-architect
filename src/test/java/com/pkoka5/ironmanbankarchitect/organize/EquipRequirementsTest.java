package com.pkoka5.ironmanbankarchitect.organize;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.pkoka5.ironmanbankarchitect.bank.BankItemSnapshot;
import com.pkoka5.ironmanbankarchitect.bank.BankSnapshot;
import com.pkoka5.ironmanbankarchitect.catalog.CompositeItemCatalog;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.runelite.api.Skill;
import org.junit.Test;

public class EquipRequirementsTest
{
	private static final int RED_BODY = 2501, BLACK_BODY = 2503, RUNE_SCIMITAR = 1333, WHIP = 4151;
	private static final BankPreset PRESET = BankPresets.forType(BankPresetType.IRONMAN);

	@Test
	public void everyListedLevelMustBeMet()
	{
		Map<Integer, Integer> blackBody = params(434, 4, 436, 70, 435, 1, 437, 40);
		assertFalse(met(blackBody, 63, 70));
		assertFalse(met(blackBody, 70, 39));
		assertTrue(met(blackBody, 70, 40));
		// Void lists its seventh requirement in the last pair.
		assertFalse(met(params(434, 0, 436, 1, 612, 4, 617, 42), 41, 99));
	}

	@Test
	public void missingAndCreationRequirementsNeverBlock()
	{
		assertTrue(met(params(), 1, 1));
		assertTrue("a level without a skill", met(params(436, 97), 1, 1));
		assertTrue("Crafting level to make a battlestaff", met(params(434, 12, 436, 62), 1, 1));
		assertTrue("Fletching level to make a blowpipe", met(params(434, 9, 436, 84), 1, 1));
		assertTrue("unknown skill", met(params(434, 99, 436, 84), 1, 1));
	}

	@Test
	public void theBestGearColumnUsesTheStrongestWearableItem()
	{
		assertEquals(BLACK_BODY, firstBody(true));
		assertEquals(RED_BODY, firstBody(false));
	}

	@Test
	public void unwearableGearStaysInCombatGearAndSaysWhy()
	{
		BankOrganizationPreview preview = build(hides(false), RED_BODY, BLACK_BODY);
		assertEquals(2, preview.getPlannedItemCount());
		assertEquals("gear", item(preview, BLACK_BODY).getLayoutTagKey());
		assertTrue(item(preview, BLACK_BODY).getPlacementReason().contains("levels to equip"));
		assertFalse(item(preview, RED_BODY).getPlacementReason().contains("levels to equip"));
	}

	@Test
	public void unwearableGearDoesNotSendItsPredecessorToAlch()
	{
		assertEquals("alch", item(build(hides(true), RED_BODY, BLACK_BODY), RED_BODY).getLayoutTagKey());
		assertEquals("gear", item(build(hides(false), RED_BODY, BLACK_BODY), RED_BODY).getLayoutTagKey());
	}

	@Test
	public void reviewedReplacementsMustBeWearableToo()
	{
		GearStats whip = new GearStats(GearSlot.WEAPON, 0, 82, 0, 0, 0, 82, 0, 0, 0, 0, 0, 0, 0, 0, 4);
		Map<Integer, GearStats> stats = new HashMap<>();
		stats.put(WHIP, whip);
		assertEquals("alch", item(build(stats, RUNE_SCIMITAR, WHIP), RUNE_SCIMITAR).getLayoutTagKey());
		stats.put(WHIP, whip.unwearable());
		assertFalse("alch".equals(item(build(stats, RUNE_SCIMITAR, WHIP), RUNE_SCIMITAR).getLayoutTagKey()));
	}

	private static int firstBody(boolean wearable)
	{
		List<BankPreviewItem> items = new ArrayList<>();
		for (int id : new int[] {RED_BODY, BLACK_BODY})
			items.add(new BankPreviewItem(CompositeItemCatalog.DEFAULT.describeOrUnknown(id), 1));
		Map<Integer, GearStats> stats = hides(wearable);
		return GearItemSorter.plan(items, id -> Optional.ofNullable(stats.get(id))).getSetupRows().get(0).getItemId();
	}

	private static Map<Integer, GearStats> hides(boolean blackWearable)
	{
		Map<Integer, GearStats> stats = new HashMap<>();
		stats.put(RED_BODY, new GearStats(GearSlot.BODY, 0, 0, 0, -15, 25, 0, 0, 0, 26, 34, 36, 36, 45, 0, 0));
		GearStats black = new GearStats(GearSlot.BODY, 0, 0, 0, -15, 30, 0, 0, 0, 30, 38, 45, 45, 50, 0, 0);
		stats.put(BLACK_BODY, blackWearable ? black : black.unwearable());
		return stats;
	}

	private static BankOrganizationPreview build(Map<Integer, GearStats> stats, int... ids)
	{
		List<BankItemSnapshot> items = new ArrayList<>();
		for (int id : ids) items.add(new BankItemSnapshot(id, 1, items.size()));
		return BankOrganizationPreviewBuilder.build(new BankSnapshot(items), CompositeItemCatalog.DEFAULT, PRESET,
			id -> Optional.ofNullable(stats.get(id)), id -> 25000, CategoryOverrideSource.NONE,
			BankLayoutPlan.defaultFor(PRESET), BankLayoutOptions.defaultFor(PRESET));
	}

	private static BankPreviewItem item(BankOrganizationPreview preview, int id)
	{
		return preview.getPlannedItems().stream().filter(item -> item.getItemId() == id).findFirst()
			.orElseThrow(AssertionError::new);
	}

	private static boolean met(Map<Integer, Integer> params, int ranged, int defence)
	{
		// The game's own defaults: no skill, level 0.
		return EquipRequirements.met(id -> params.getOrDefault(id, id == 436 || id == 437 || id >= 613 ? 0 : -1),
			skill -> skill == Skill.RANGED ? ranged : skill == Skill.DEFENCE ? defence : 1);
	}

	private static Map<Integer, Integer> params(int... pairs)
	{
		Map<Integer, Integer> params = new HashMap<>();
		for (int i = 0; i < pairs.length; i += 2) params.put(pairs[i], pairs[i + 1]);
		return params;
	}
}
