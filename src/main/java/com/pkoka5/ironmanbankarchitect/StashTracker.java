package com.pkoka5.ironmanbankarchitect;

import com.pkoka5.ironmanbankarchitect.organize.ClueStashItems;
import java.util.*;
import java.util.function.*;
import java.util.stream.Collectors;
import net.runelite.api.*;
import net.runelite.api.events.*;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.client.config.ConfigManager;
import org.slf4j.*;

/**
 * Remembers which STASH units are filled, per account. The game only tells the client
 * when a STASH chart is opened, so a chart is the starting point; deposits and
 * withdrawals after that are followed from their chat messages.
 */
final class StashTracker
{
	static final String FILLED_KEY = "filledStashUnits";
	private static final Logger log = LoggerFactory.getLogger(StashTracker.class);
	/** Draws the chart; its three arguments carry filled states the client cannot look up itself. */
	private static final int CHART_OPEN_SCRIPT = 1475;
	private static final int CHART_REDRAW_SCRIPT = 1476;
	/** The game never ticks this unit as filled on the chart, so an empty box there proves nothing. */
	private static final int BRITTLE_ISLE = 58132;

	private final Client client;
	private final Supplier<String> reader;
	private final Consumer<String> writer;
	private int[] chartStates;
	private int searchedUnit;

	StashTracker(Client client, ConfigManager manager)
	{
		this(client, () -> manager.getRSProfileConfiguration(IronmanBankArchitectConfig.GROUP, FILLED_KEY),
			value -> manager.setRSProfileConfiguration(IronmanBankArchitectConfig.GROUP, FILLED_KEY, value));
	}

	StashTracker(Client client, Supplier<String> reader, Consumer<String> writer)
	{
		this.client = client;
		this.reader = reader;
		this.writer = writer;
	}

	/** Object IDs of filled units, or null when this account has never opened a chart. */
	Set<Integer> filled()
	{
		String saved = reader.get();
		if (saved == null) return null;
		Set<Integer> units = new TreeSet<>();
		for (String id : saved.split(","))
			if (id.matches("[1-9][0-9]{0,8}")) units.add(Integer.parseInt(id));
		return units;
	}

	boolean isChartScript(int scriptId)
	{
		return scriptId == CHART_OPEN_SCRIPT || scriptId == CHART_REDRAW_SCRIPT;
	}

	void onScriptPreFired(ScriptPreFired event)
	{
		if (!isChartScript(event.getScriptId()) || event.getScriptEvent() == null) return;
		// The first argument is the script itself.
		Object[] arguments = event.getScriptEvent().getArguments();
		if (arguments == null || arguments.length < 4 || !(arguments[1] instanceof Integer)
			|| !(arguments[2] instanceof Integer) || !(arguments[3] instanceof Integer)) return;
		chartStates = new int[] {(Integer) arguments[1], (Integer) arguments[2], (Integer) arguments[3]};
	}

	/** Asks the game's own check about every unit while the chart is open. Client thread, outside any script. */
	void readChart()
	{
		if (chartStates == null || client.getWidget(InterfaceID.HideyHoles.UNIVERSE) == null) return;
		Set<Integer> before = filled();
		Set<Integer> units = new TreeSet<>();
		for (int unit : ClueStashItems.unitIds())
		{
			client.runScript(ScriptID.WATSON_STASH_UNIT_CHECK, unit, chartStates[0], chartStates[1], chartStates[2]);
			// Returns whether the unit is built, then whether it is filled.
			if (client.getIntStack()[1] == 1 || unit == BRITTLE_ISLE && before != null && before.contains(unit))
				units.add(unit);
		}
		log.debug("STASH chart read: {} filled units", units.size());
		if (!units.equals(before)) save(units);
	}

	void onMenuOptionClicked(MenuOptionClicked event)
	{
		if ("Search".equals(event.getMenuOption()) && ClueStashItems.unitIds().contains(event.getId()))
			searchedUnit = event.getId();
	}

	void onChatMessage(ChatMessage event)
	{
		if (event.getType() != ChatMessageType.GAMEMESSAGE && event.getType() != ChatMessageType.SPAM) return;
		boolean deposit = "You deposit your items into the STASH unit.".equals(event.getMessage());
		if (!deposit && !"You withdraw your items from the STASH unit.".equals(event.getMessage())) return;
		Set<Integer> units = filled();
		// Without a chart the other units are unknown, so one deposit must not claim they are empty.
		if (units != null && searchedUnit != 0 && (deposit ? units.add(searchedUnit) : units.remove(searchedUnit))) save(units);
		searchedUnit = 0;
	}

	private void save(Set<Integer> units)
	{
		writer.accept(units.stream().map(String::valueOf).collect(Collectors.joining(",")));
	}
}
