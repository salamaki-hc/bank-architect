package com.pkoka5.ironmanbankarchitect;

import static org.junit.Assert.*;

import java.lang.reflect.Proxy;
import java.util.*;
import net.runelite.api.*;
import net.runelite.api.events.*;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import org.junit.Test;

public class StashTrackerTest
{
	private static final int JIGGIG = 29021;
	private static final int BRITTLE_ISLE = 58132;
	private final Set<Integer> filledInGame = new HashSet<>();
	private final List<Object[]> checks = new ArrayList<>();
	private boolean chartOpen = true;
	private String saved;
	private final StashTracker tracker = new StashTracker(client(), () -> saved, value -> saved = value);

	@Test public void nothingIsKnownBeforeAChartWasOpened()
	{
		assertNull(tracker.filled());
		search(JIGGIG);
		say("You deposit your items into the STASH unit.");
		assertNull("One deposit does not reveal the other units", tracker.filled());
	}

	@Test public void openingAChartRecordsTheGamesOwnFilledStates()
	{
		filledInGame.add(JIGGIG);
		openChart();
		assertEquals(Collections.singleton(JIGGIG), tracker.filled());
		assertArrayEquals("Server states are passed on", new Object[] {11, 22, 33},
			Arrays.copyOfRange(checks.get(0), 2, 5));
		filledInGame.clear();
		openChart();
		assertEquals("Known to be empty is not the same as unknown", Collections.emptySet(), tracker.filled());
	}

	@Test public void depositsAndWithdrawalsFollowTheSearchedUnit()
	{
		openChart();
		search(JIGGIG);
		say("You deposit your items into the STASH unit.");
		assertEquals(Collections.singleton(JIGGIG), tracker.filled());
		say("You withdraw your items from the STASH unit.");
		assertEquals("Without a new search the unit is unknown", Collections.singleton(JIGGIG), tracker.filled());
		search(JIGGIG);
		say("You withdraw your items from the STASH unit.");
		assertEquals(Collections.emptySet(), tracker.filled());
	}

	@Test public void theUnitTheChartNeverTicksKeepsItsDeposit()
	{
		openChart();
		search(BRITTLE_ISLE);
		say("You deposit your items into the STASH unit.");
		openChart();
		assertEquals(Collections.singleton(BRITTLE_ISLE), tracker.filled());
	}

	@Test public void aClosedChartOrUnexpectedArgumentsChangeNothing()
	{
		filledInGame.add(JIGGIG);
		chartOpen = false;
		openChart();
		assertNull(tracker.filled());
		chartOpen = true;
		StashTracker other = new StashTracker(client(), () -> saved, value -> saved = value);
		other.onScriptPreFired(chartEvent(1475, 1475, 11));
		other.readChart();
		assertNull(other.filled());
		assertFalse(other.isChartScript(1479));
	}

	private void openChart()
	{
		tracker.onScriptPreFired(chartEvent(1475, 1475, 11, 22, 33));
		tracker.readChart();
	}

	private static ScriptPreFired chartEvent(int script, Object... arguments)
	{
		ScriptPreFired event = new ScriptPreFired(script);
		event.setScriptEvent((ScriptEvent) Proxy.newProxyInstance(StashTrackerTest.class.getClassLoader(),
			new Class<?>[] {ScriptEvent.class}, (proxy, method, args) ->
				"getArguments".equals(method.getName()) ? arguments : null));
		return event;
	}

	private void search(int unit)
	{
		MenuEntry entry = (MenuEntry) Proxy.newProxyInstance(getClass().getClassLoader(),
			new Class<?>[] {MenuEntry.class}, (proxy, method, args) -> {
				switch (method.getName())
				{
					case "getOption": return "Search";
					case "getIdentifier": return unit;
					default: throw new UnsupportedOperationException(method.getName());
				}
			});
		tracker.onMenuOptionClicked(new MenuOptionClicked(entry));
	}

	private void say(String message)
	{
		tracker.onChatMessage(new ChatMessage(null, ChatMessageType.GAMEMESSAGE, "", message, "", 0));
	}

	private Client client()
	{
		int[] stack = new int[2];
		Object widget = Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {Widget.class},
			(proxy, method, args) -> null);
		return (Client) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {Client.class},
			(proxy, method, args) -> {
				switch (method.getName())
				{
					case "getWidget":
						assertEquals(InterfaceID.HideyHoles.UNIVERSE, args[0]);
						return chartOpen ? widget : null;
					case "runScript":
						Object[] call = (Object[]) args[0];
						checks.add(call);
						assertEquals(ScriptID.WATSON_STASH_UNIT_CHECK, call[0]);
						stack[0] = 1;
						stack[1] = filledInGame.contains((Integer) call[1]) ? 1 : 0;
						return null;
					case "getIntStack": return stack;
					default: throw new UnsupportedOperationException(method.getName());
				}
			});
	}
}
