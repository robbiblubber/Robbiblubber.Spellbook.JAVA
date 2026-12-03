package org.robbiblubber.spellbook.ddn;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Base64;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.robbiblubber.spellbook.encoding.EncoderBase;
import org.robbiblubber.spellbook.encoding.PlainText;



/**
 * Tests for reading and writing ddn files and streams.
 */
public class DdnFileTest
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// package static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Concatenates byte arrays.
	 * @param a First array.
	 * @param b Second array.
	 * @return Returns the concatenated array.
	 */
	static byte[] concat(byte[] a, byte[] b)
	{
		byte[] rval = Arrays.copyOf(a, a.length + b.length);
		System.arraycopy(b, 0, rval, a.length, b.length);

		return rval;
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// package fields                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Temporary directory.
	 */
	@TempDir
	Path _dir;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Saves and opens a file.
	 * @throws IOException Thrown when a file operation fails.
	 */
	@Test
	public void saveAndOpenFile() throws IOException
	{
		Path file = _dir.resolve("sub").resolve("test.ddn");
		DdnElement ddn = Ddn.create();
		ddn.set("a/b", "ä€");
		ddn.save(file);

		assertEquals("ä€", Ddn.open(file).get("a/b").getString());
		assertArrayEquals(new byte[] { (byte) 0xEF, (byte) 0xBB, (byte) 0xBF }, Arrays.copyOf(Files.readAllBytes(file), 3));
		assertEquals(1, Files.list(file.getParent()).count());
	}


	/**
	 * Opens a missing file.
	 */
	@Test
	public void openMissingFile()
	{
		Path file = _dir.resolve("missing.ddn");

		assertThrows(NoSuchFileException.class, () -> Ddn.open(file));
		assertEquals(0, Ddn.openOrEmpty(file).getElementCount());
	}


	/**
	 * Appends to a file.
	 * @throws IOException Thrown when a file operation fails.
	 */
	@Test
	public void saveAppend() throws IOException
	{
		Path file = _dir.resolve("append.ddn");
		Ddn.create("a = 1;").save(file);
		Ddn.create("b = 2;").save(file, Ddn.Options.DEFAULT.withAppend(true));

		DdnElement ddn = Ddn.open(file);
		assertEquals(1, ddn.get("a").getInt());
		assertEquals(2, ddn.get("b").getInt());

		Path other = _dir.resolve("new.ddn");
		Ddn.create("c = 3;").save(other, Ddn.Options.DEFAULT.withAppend(true));
		assertEquals(3, Ddn.open(other).get("c").getInt());
	}


	/**
	 * Saves to and opens from a stream.
	 * @throws IOException Thrown when a stream operation fails.
	 */
	@Test
	public void saveAndOpenStream() throws IOException
	{
		var out = new ByteArrayOutputStream();
		Ddn.create("a = 1; s { b = 2; }").save(out);

		assertEquals('a', out.toByteArray()[0]);
		assertEquals(2, Ddn.open(new ByteArrayInputStream(out.toByteArray())).get("s/b").getInt());
	}


	/**
	 * Reads files written by .NET, with byte order marks.
	 * @throws IOException Thrown when a file operation fails.
	 */
	@Test
	public void openWithByteOrderMarks() throws IOException
	{
		Path utf8 = _dir.resolve("utf8.ddn");
		Files.write(utf8, concat(new byte[] { (byte) 0xEF, (byte) 0xBB, (byte) 0xBF }, "a = ä;".getBytes(StandardCharsets.UTF_8)));
		Path utf16 = _dir.resolve("utf16.ddn");
		Files.write(utf16, concat(new byte[] { (byte) 0xFF, (byte) 0xFE }, "a = ä;".getBytes(StandardCharsets.UTF_16LE)));

		assertEquals("ä", Ddn.open(utf8).get("a").getString());
		assertEquals("ä", Ddn.open(utf16).get("a").getString());
		assertEquals(1, Ddn.open(utf8).getElementCount());
	}


	/**
	 * Encodes the whole document.
	 * @throws IOException Thrown when a file operation fails.
	 */
	@Test
	public void encoder() throws IOException
	{
		var b64 = new EncoderBase()
		{
			@Override
			public byte[] encode(byte[] data)
			{
				return Base64.getEncoder().encode(data);
			}

			@Override
			public byte[] decode(byte[] data)
			{
				return Base64.getDecoder().decode(data);
			}
		};

		Path file = _dir.resolve("encoded.ddn");
		var options = new Ddn.Options(b64);
		Ddn.create("a = 1; s { b = Text; }").save(file, options);

		assertFalse(Files.readString(file).contains("Text"));
		assertEquals("Text", Ddn.open(file, options).get("s/b").getString());
		Path plain = _dir.resolve("plain.ddn");
		Ddn.create("a = 1;").save(plain);
		assertThrows(IllegalArgumentException.class, () -> Ddn.open(plain, options));
		assertEquals(0, Ddn.openOrEmpty(plain, options).getElementCount());
		assertTrue(Ddn.create("x = 1;").toString(b64).startsWith("eCA9IDE7"));
	}


	/**
	 * Writes plain text with the plain text encoder.
	 * @throws IOException Thrown when a file operation fails.
	 */
	@Test
	public void encoderPlainText() throws IOException
	{
		Path file = _dir.resolve("plain.ddn");
		Ddn.create("a = 1;").save(file, new Ddn.Options(PlainText.DEFAULT));

		assertEquals("﻿a = 1;\r\n", Files.readString(file));
	}


	/**
	 * Lists duplicates of a file.
	 * @throws IOException Thrown when a file operation fails.
	 */
	@Test
	public void openDuplicates() throws IOException
	{
		Path file = _dir.resolve("dup.ddn");
		Files.writeString(file, "a = 1; a = 2;");

		DdnElement ddn = Ddn.open(file);
		assertEquals(2, ddn.get("a").getInt());
		assertEquals(1, ddn.getParsedDuplicates().size());
	}
}
