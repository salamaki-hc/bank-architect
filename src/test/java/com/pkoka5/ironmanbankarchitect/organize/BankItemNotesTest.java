package com.pkoka5.ironmanbankarchitect.organize;

import static org.junit.Assert.*;

import com.google.gson.Gson;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Map;
import org.junit.*;
import org.junit.rules.TemporaryFolder;

public class BankItemNotesTest
{
	@Rule public final TemporaryFolder folder = new TemporaryFolder();

	@Test public void showsTheVerdictAndReason() throws IOException
	{
		Map<String, String> notes = read("{\"Rune mace\": {\"verdict\": \"alch\", \"reason\": \"No clue needs it\", \"checked\": \"x\"},"
			+ "\"Bread\": {\"verdict\": \"use_up\"}, \"Rope\": {\"verdict\": \"user_keep\", \"reason\": \"Handy\"},"
			+ "\"Odd\": {\"reason\": \"No verdict\"}}");
		assertEquals("Alch: No clue needs it", notes.get("Rune mace"));
		assertEquals("Use up", notes.get("Bread"));
		assertEquals("Keep: Handy", notes.get("Rope"));
		assertFalse(notes.containsKey("Odd"));
	}

	@Test public void wrapsLongReasons() throws IOException
	{
		String note = read("{\"A\": {\"verdict\": \"keep\", \"reason\": \"Range body upgrade at 70 Ranged; two master"
			+ " emote clues need it; 84 Crafting to make\"}}").get("A");
		assertEquals("Keep: Range body upgrade at 70 Ranged; two master emote</br>clues need it; 84 Crafting to make", note);
	}

	@Test public void aMissingFileMeansNoNotes() throws IOException
	{
		assertTrue(BankItemNotes.read(folder.getRoot().toPath().resolve("none.json"), new Gson()).isEmpty());
		assertTrue(read("").isEmpty());
	}

	@Test(expected = IOException.class) public void aBrokenFileIsReported() throws IOException
	{
		read("{\"A\": ");
	}

	private Map<String, String> read(String json) throws IOException
	{
		Path file = folder.newFile().toPath();
		Files.write(file, json.getBytes(StandardCharsets.UTF_8));
		return BankItemNotes.read(file, new Gson());
	}
}
