package com.pkoka5.ironmanbankarchitect.organize;

import static org.junit.Assert.*;

import com.pkoka5.ironmanbankarchitect.bank.BankItemSnapshot;
import com.pkoka5.ironmanbankarchitect.bank.BankSnapshot;
import com.pkoka5.ironmanbankarchitect.catalog.CatalogItem;
import com.pkoka5.ironmanbankarchitect.catalog.CompositeItemCatalog;
import com.pkoka5.ironmanbankarchitect.catalog.GearTierCatalog;
import com.pkoka5.ironmanbankarchitect.catalog.ItemCategory;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

/**
 * Issue #54: the Zarosian imbued god cape (Pete Kayer's Challenges, 7 October 2026) must count as the Magic cape.
 * IDs from RuneLite 1.13.10 gameval ItemID and the Imbued_ancient_cape Wiki infobox.
 */
@RunWith(Parameterized.class)
public class ImbuedAncientCapeTest
{
	private static final int ZAMORAK = 21795, SARADOMIN_CAPE = 2412, ANCIENT = 34633, ANCIENT_LOCKED = 34637, ANCIENT_MAX = 34625;
	private static final Object[][] FACTS = {
		{ANCIENT, "Imbued ancient cape", ItemCategory.GEAR},
		{34635, "Imbued ancient cape (broken)", ItemCategory.GEAR},
		{ANCIENT_LOCKED, "Imbued ancient cape (l)", ItemCategory.GEAR},
		{ANCIENT_MAX, "Imbued ancient max cape", ItemCategory.GEAR},
		{34629, "Imbued ancient max cape (broken)", ItemCategory.GEAR},
		{34607, "Imbued ancient cape (deadman)", ItemCategory.GEAR},
		{34627, "Imbued ancient max hood", ItemCategory.CLUE}
	};
	private final BankPreset preset;
	private final BankLayoutPlan plan;
	private final Map<Integer,CatalogItem> catalog = new LinkedHashMap<>();
	private final Map<Integer,GearStats> stats = new LinkedHashMap<>();
	private final List<Integer> source = new ArrayList<>();

	@Parameterized.Parameters(name="{0}")
	public static Collection<Object[]> presets()
	{
		return Arrays.asList(new Object[] {BankPresets.IRONMAN},new Object[] {BankPresets.MAIN});
	}

	public ImbuedAncientCapeTest(BankPreset preset) throws Exception
	{
		this.preset = preset; plan = BankLayoutPlan.defaultFor(preset);
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(
			ImbuedAncientCapeTest.class.getResourceAsStream("reported-midgame-combat-85.tsv"),StandardCharsets.UTF_8)))
		{
			for (String line = reader.readLine(); line != null; line = reader.readLine())
			{
				if (line.startsWith("#") || line.isEmpty()) continue;
				String[] row = line.split("\t",-1); int id = Integer.parseInt(row[0]);
				source.add(id);
				catalog.put(id,new CatalogItem(id,row[1],ItemCategory.valueOf(row[2]),row[3],Collections.emptySet(),null));
				int[] v = Arrays.stream(row[5].split(",")).mapToInt(Integer::parseInt).toArray();
				stats.put(id,new GearStats(GearSlot.fromRuneLiteSlot(v[0]),v[1],v[2],v[3],v[4],v[5],v[6],v[7],v[8],
					v[9],v[10],v[11],v[12],v[13],v[14],v[15]));
			}
		}
	}

	@Test
	public void everyAncientCapeStateIsAKnownItem()
	{
		for (Object[] fact : FACTS)
		{
			CatalogItem item = CompositeItemCatalog.DEFAULT.describeOrUnknown((int) fact[0]);
			assertEquals("Name " + fact[0], fact[1], item.getDisplayName());
			assertEquals("Category " + fact[0], fact[2], item.getCategory());
		}
		assertEquals("Same stage as the best imbued god cape",
			GearTierCatalog.INSTANCE.tierOf(21791), GearTierCatalog.INSTANCE.tierOf(ANCIENT));
	}

	/** The reported bank also holds a Mage Arena 1 god cape, which used to win the slot over the unrecognised cape. */
	@Test
	public void ancientCapeBeatsTheMageArenaOneGodCapeWithOrWithoutRuneLiteStats()
	{
		for (int cape : new int[] {ANCIENT, ANCIENT_LOCKED, ANCIENT_MAX})
			for (boolean capeStatsKnown : new boolean[] {true, false})
			{
				List<Integer> ids = new ArrayList<>(source);
				ids.set(ids.indexOf(ZAMORAK), cape);
				ids.add(SARADOMIN_CAPE);
				Map<Integer,GearStats> withCapes = new LinkedHashMap<>(stats);
				withCapes.remove(ZAMORAK);
				// Saradomin_cape Wiki bonuses: +10 magic attack, 1/1/2/10/0 defence.
				withCapes.put(SARADOMIN_CAPE, new GearStats(GearSlot.fromRuneLiteSlot(1),0,0,0,10,0,0,0,0,1,1,2,10,0,0,0));
				// Imbued_ancient_cape Wiki bonuses equal the imbued god capes: +15 magic, 2% magic damage.
				if (capeStatsKnown) withCapes.put(cape, stats.get(ZAMORAK));
				List<Integer> actual = gearTab(ids, withCapes);
				assertEquals("Magic cape " + cape + " stats known=" + capeStatsKnown, Integer.valueOf(cape), actual.get(26));
			}
	}

	private List<Integer> gearTab(List<Integer> ids, Map<Integer,GearStats> gearStats)
	{
		List<BankItemSnapshot> items = new ArrayList<>();
		for (int id : ids) items.add(new BankItemSnapshot(id,1,items.size(),false));
		BankOrganizationPreview preview = PreviewFixtureBuilder.build(new BankSnapshot(items),
			id -> Optional.ofNullable(catalog.containsKey(id) ? catalog.get(id) : CompositeItemCatalog.DEFAULT.describeOrUnknown(id)),
			preset, id -> Optional.ofNullable(gearStats.get(id)), ItemValueSource.NONE, CategoryOverrideSource.NONE, plan,
			BankLayoutOptions.defaultFor(preset));
		return preview.getCategories().get(plan.destinationOf("gear")).getItems().stream()
			.map(BankPreviewItem::getItemId).collect(Collectors.toList());
	}
}
