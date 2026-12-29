package com.pkoka5.ironmanbankarchitect.overlay;

import com.pkoka5.ironmanbankarchitect.IronmanBankArchitectConfig;
import com.pkoka5.ironmanbankarchitect.organize.ClueStashItems;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.util.Set;
import java.util.function.Supplier;
import net.runelite.api.*;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.ui.overlay.*;
import net.runelite.client.ui.overlay.tooltip.*;

/** Says on the bank hover how many copies of an item its unfilled STASH units still need. */
public final class BankClueTooltipOverlay extends Overlay
{
	private final Client client;
	private final IronmanBankArchitectConfig config;
	private final TooltipManager tooltips;
	private final BankOverlayReservations reservations;
	private final Supplier<Set<Integer>> filledUnits;

	public BankClueTooltipOverlay(Plugin plugin, Client client, IronmanBankArchitectConfig config,
		TooltipManager tooltips, BankOverlayReservations reservations, Supplier<Set<Integer>> filledUnits)
	{
		super(plugin);
		this.client = client;
		this.config = config;
		this.tooltips = tooltips;
		this.reservations = reservations;
		this.filledUnits = filledUnits;
		setLayer(OverlayLayer.ABOVE_WIDGETS);
		setPosition(OverlayPosition.DYNAMIC);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		// The blueprint preview draws other items over the bank's own.
		if (!config.showClueNotes() || reservations.previewActive || client.isMenuOpen()) return null;
		MenuEntry[] menu = client.getMenuEntries();
		Widget item = menu.length == 0 ? null : menu[menu.length - 1].getWidget();
		if (item == null || item.getId() != InterfaceID.Bankmain.ITEMS) return null;
		ItemContainer bank = client.getItemContainer(InventoryID.BANK);
		String note = ClueStashItems.shortNote(item.getItemId(), id -> bank != null && bank.count(id) > 0,
			filledUnits.get());
		if (!note.isEmpty()) tooltips.add(new Tooltip(note));
		return null;
	}
}
