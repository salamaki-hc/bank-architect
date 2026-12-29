package com.pkoka5.ironmanbankarchitect.overlay;

import static org.junit.Assert.*;

import com.pkoka5.ironmanbankarchitect.IronmanBankArchitectConfig;
import java.lang.reflect.Proxy;
import java.util.*;
import net.runelite.api.*;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.ui.overlay.tooltip.*;
import org.junit.Test;

public class BankClueTooltipOverlayTest
{
	private int widgetId = InterfaceID.Bankmain.ITEMS;
	private boolean menuOpen;
	private boolean enabled = true;
	private Set<Integer> filled = Collections.emptySet();
	private final BankOverlayReservations reservations = new BankOverlayReservations();

	@Test public void hoveringANeededClueItemInTheBankAddsOneLine()
	{
		assertEquals(Collections.singletonList("Clues: keep 2 (East of the Level 19 Wilderness Obelisk, Jiggig)"), hover());
	}

	@Test public void nothingIsAddedElsewhereOrWhileUnavailable()
	{
		widgetId = InterfaceID.Inventory.ITEMS;
		assertTrue(hover().isEmpty());
		widgetId = InterfaceID.Bankmain.ITEMS;
		menuOpen = true;
		assertTrue(hover().isEmpty());
		menuOpen = false;
		enabled = false;
		assertTrue(hover().isEmpty());
		enabled = true;
		reservations.previewActive = true;
		assertTrue(hover().isEmpty());
		reservations.previewActive = false;
		filled = null;
		assertTrue(hover().isEmpty());
		filled = new HashSet<>(Arrays.asList(29009, 29021));
		assertTrue(hover().isEmpty());
	}

	private List<String> hover()
	{
		List<String> shown = new ArrayList<>();
		TooltipManager tooltips = new TooltipManager()
		{
			@Override public void add(Tooltip tooltip) { shown.add(tooltip.getText()); }
		};
		Widget widget = proxy(Widget.class, "getId", widgetId, "getItemId", 1079);
		MenuEntry entry = proxy(MenuEntry.class, "getWidget", widget);
		Client client = proxy(Client.class, "isMenuOpen", menuOpen, "getMenuEntries", new MenuEntry[] {entry});
		IronmanBankArchitectConfig config = proxy(IronmanBankArchitectConfig.class, "showClueNotes", enabled);
		new BankClueTooltipOverlay(null, client, config, tooltips, reservations, () -> filled).render(null);
		return shown;
	}

	private static <T> T proxy(Class<T> type, Object... answers)
	{
		return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, (self, method, args) -> {
			for (int index = 0; index < answers.length; index += 2)
				if (answers[index].equals(method.getName())) return answers[index + 1];
			return null;
		}));
	}
}
