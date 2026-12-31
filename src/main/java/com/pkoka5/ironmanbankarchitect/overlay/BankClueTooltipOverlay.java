package com.pkoka5.ironmanbankarchitect.overlay;

import com.pkoka5.ironmanbankarchitect.IronmanBankArchitectConfig;
import com.pkoka5.ironmanbankarchitect.organize.ClueStashItems;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.util.*;
import java.util.function.Supplier;
import net.runelite.api.*;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.ui.overlay.*;
import net.runelite.client.ui.overlay.tooltip.*;

/** Says on the bank hover how many copies unfilled STASH units still need, and what the player decided. */
public final class BankClueTooltipOverlay extends Overlay
{
	private final Client client;
	private final IronmanBankArchitectConfig config;
	private final TooltipManager tooltips;
	private final BankOverlayReservations reservations;
	private final Supplier<Set<Integer>> filledUnits;
	private final Supplier<Map<String, String>> itemNotes;

	public BankClueTooltipOverlay(Plugin plugin, Client client, IronmanBankArchitectConfig config,
		TooltipManager tooltips, BankOverlayReservations reservations, Supplier<Set<Integer>> filledUnits,
		Supplier<Map<String, String>> itemNotes)
	{
		super(plugin);
		this.client = client;
		this.config = config;
		this.tooltips = tooltips;
		this.reservations = reservations;
		this.filledUnits = filledUnits;
		this.itemNotes = itemNotes;
		setLayer(OverlayLayer.ABOVE_WIDGETS);
		setPosition(OverlayPosition.DYNAMIC);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		// The blueprint preview draws other items over the bank's own.
		if (!config.showClueNotes() && !config.showItemNotes() || reservations.previewActive || client.isMenuOpen()) return null;
		MenuEntry[] menu = client.getMenuEntries();
		Widget item = menu.length == 0 ? null : menu[menu.length - 1].getWidget();
		if (item == null || item.getId() != InterfaceID.Bankmain.ITEMS) return null;
		List<String> lines = new ArrayList<>();
		if (config.showClueNotes()) lines.add(clueNote(item.getItemId()));
		if (config.showItemNotes()) lines.add(itemNote(item.getItemId()));
		lines.removeIf(String::isEmpty);
		if (!lines.isEmpty()) tooltips.add(new Tooltip(String.join("</br>", lines)));
		return null;
	}

	private String clueNote(int itemId)
	{
		ItemContainer bank = client.getItemContainer(InventoryID.BANK);
		return ClueStashItems.shortNote(itemId, id -> bank != null && bank.count(id) > 0, filledUnits.get());
	}

	private String itemNote(int itemId)
	{
		// Tab headings and empty slots report item -1.
		ItemComposition item = itemId <= 0 ? null : client.getItemDefinition(itemId);
		// A placeholder shares its item's name, but there is nothing in the slot to decide about.
		return item == null || item.getPlaceholderTemplateId() != -1 ? "" : itemNotes.get().getOrDefault(item.getName(), "");
	}
}
