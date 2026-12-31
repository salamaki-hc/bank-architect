package com.pkoka5.ironmanbankarchitect.organize;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * The player's own keep, alch and drop decisions, read from a local JSON file that maps an item name
 * to its verdict and reason: {"Rune mace": {"verdict": "alch", "reason": "No clue needs it"}}.
 */
public final class BankItemNotes
{
	private static final int LINE_LENGTH = 60;

	private BankItemNotes() { }

	/** Hover text per item name; empty when there is no file. */
	public static Map<String, String> read(Path file, Gson gson) throws IOException
	{
		if (!Files.isRegularFile(file)) return Collections.emptyMap();
		Entries entries;
		try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8))
		{
			entries = gson.fromJson(reader, Entries.class);
		}
		catch (JsonParseException ex)
		{
			throw new IOException("Cannot read item notes", ex);
		}
		Map<String, String> notes = new HashMap<>();
		if (entries != null) entries.forEach((name, entry) -> {
			if (entry != null && entry.verdict != null && !entry.verdict.isEmpty()) notes.put(name, wrap(text(entry)));
		});
		return notes;
	}

	private static String text(Entry entry)
	{
		String verdict = entry.verdict.equals("user_keep") ? "keep" : entry.verdict.replace('_', ' ');
		String label = Character.toUpperCase(verdict.charAt(0)) + verdict.substring(1);
		return entry.reason == null || entry.reason.isEmpty() ? label : label + ": " + entry.reason;
	}

	/** RuneLite tooltips only break lines where they are told to. */
	private static String wrap(String text)
	{
		StringBuilder wrapped = new StringBuilder();
		int length = 0;
		for (String word : text.split(" "))
		{
			if (length > 0 && length + 1 + word.length() > LINE_LENGTH)
			{
				wrapped.append("</br>");
				length = 0;
			}
			else if (length > 0)
			{
				wrapped.append(' ');
				length++;
			}
			wrapped.append(word);
			length += word.length();
		}
		return wrapped.toString();
	}

	private static final class Entries extends HashMap<String, Entry> { }

	private static final class Entry
	{
		private String verdict;
		private String reason;
	}
}
