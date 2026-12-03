package org.robbiblubber.spellbook.encoding;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.robbiblubber.spellbook.ddn.Ddn;
import org.robbiblubber.spellbook.ddn.DdnElement;



/**
 * Tests for the Base64, hexadecimal and GZip encoders; expected values are taken from the .NET library.
 */
public class EncoderTest
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private constants                                                                                                //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Test text.
	 */
	private static final String _TEXT = "Hello Spellbook, äöü €!";



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private fields                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Temporary directory.
	 */
	@TempDir
	private Path _dir;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Base64 is compatible with .NET.
	 */
	@Test
	public void base64Compatible()
	{
		assertEquals("SGVsbG8gU3BlbGxib29rLCDDpMO2w7wg4oKsIQ", Base64.fromString(_TEXT));
		assertEquals("Fc1bBw", Base64.fromInt(123456789));
		assertEquals(123456789, Base64.toInt("Fc1bBw"));
		assertEquals(_TEXT, Base64.decode("SGVsbG8gU3BlbGxib29rLCDDpMO2w7wg4oKsIQ"));
	}


	/**
	 * Padding is optional.
	 */
	@Test
	public void base64Padding()
	{
		assertEquals("YWI", Base64.fromString("ab"));
		assertEquals("YWI=", Base64.fromString("ab", true));
		assertEquals("AQ==", Base64.fromBytes(new byte[] { 1 }, true));
		assertEquals("ab", Base64.decode("YWI="));
		assertEquals("ab", Base64.decode("YWI"));
	}


	/**
	 * The URL-safe alphabet is written on request and always read.
	 */
	@Test
	public void base64UrlSafe()
	{
		byte[] data = new byte[] { (byte) 251, (byte) 255, (byte) 191 };

		assertEquals("+/+/", Base64.fromBytes(data));
		assertEquals("-_-_", Base64.URL.encodeBytes(data));
		assertTrue(Base64.URL.isUrlSafe());
		assertArrayEquals(data, Base64.toBytes("-_-_"));
		assertArrayEquals(data, Base64.toBytes("+/ +/\r\n"));
	}


	/**
	 * Invalid Base64 strings throw an exception.
	 */
	@Test
	public void base64InvalidThrows()
	{
		assertThrows(IllegalArgumentException.class, () -> Base64.toBytes("abcde"));
		assertThrows(IllegalArgumentException.class, () -> Base64.toBytes("ab$d"));
	}


	/**
	 * Hexadecimal encoding is compatible with .NET.
	 */
	@Test
	public void hexEncoding()
	{
		assertEquals("15cd5b07", Hex.fromInt(123456789));
		assertEquals("486921", Hex.fromString("Hi!"));
		assertEquals("ABCD", Hex.UPPER.encodeBytes(new byte[] { (byte) 171, (byte) 205 }));
		assertArrayEquals(new byte[] { (byte) 171, (byte) 205 }, Hex.toBytes("abCD"));
		assertEquals(123456789, Hex.toInt("15CD5B07"));
	}


	/**
	 * Single bytes and characters are encoded.
	 */
	@Test
	public void hexBytesAndChars()
	{
		assertEquals("0a", Hex.DEFAULT.encodeByte((byte) 10));
		assertEquals("a", Hex.DEFAULT.encodeByte((byte) 10, false));
		assertEquals("FF", Hex.UPPER.encodeByte((byte) 255));
		assertEquals("41", Hex.DEFAULT.encodeChar('A'));
		assertEquals("20ac", Hex.DEFAULT.encodeChar('€'));
		assertEquals((byte) 255, Hex.DEFAULT.decodeToByte("ff"));
		assertEquals('€', Hex.DEFAULT.decodeToChar("20AC"));
		assertThrows(IllegalArgumentException.class, () -> Hex.DEFAULT.decodeToByte("1ff"));
		assertThrows(IllegalArgumentException.class, () -> Hex.DEFAULT.decodeToByte("g"));
	}


	/**
	 * Invalid hexadecimal strings throw an exception.
	 */
	@Test
	public void hexInvalidThrows()
	{
		assertThrows(IllegalArgumentException.class, () -> Hex.toBytes("abc"));
		assertThrows(IllegalArgumentException.class, () -> Hex.toBytes("zz"));
	}


	/**
	 * GZip round trips work with all inner encoders.
	 */
	@Test
	public void gzipRoundTrip()
	{
		String text = (_TEXT + " ").repeat(50);
		byte[] data = text.getBytes(StandardCharsets.UTF_8);

		for(GZip i: new GZip[] { GZip.BASE64, GZip.BASE62, GZip.INVERTED_BASE62, GZip.HEX, GZip.PLAINTEXT, new GZip() })
		{
			String enc = i.encodeString(text);

			assertTrue(enc.length() < text.length());
			assertEquals(text, i.decodeToString(enc));
			assertArrayEquals(data, i.decode(i.encode(data)));
			assertEquals(-17, i.decodeToInt(i.encodeInt(-17)));
		}
	}


	/**
	 * The static GZip methods compress and decompress.
	 */
	@Test
	public void gzipStatic()
	{
		String text = "abc".repeat(100);

		assertEquals(text, GZip.decompress(GZip.compress(text)));
		assertEquals(text, GZip.decompress(GZip.compress(text, Base62.DEFAULT), Base62.DEFAULT));
		assertArrayEquals(new byte[] { 1, 2, 3 }, GZip.decompress(GZip.compress(new byte[] { 1, 2, 3 })));
		assertThrows(IllegalArgumentException.class, () -> GZip.decompress(new byte[] { 1, 2, 3 }));
	}


	/**
	 * GZip data written by other implementations is read.
	 */
	@Test
	public void gzipForeignData()
	{
		assertEquals(_TEXT, GZip.decompress("H4sIAAAAAAAC//NIzcnJVwguAFJJ+fnZOgqHlxzedniPwqOmNYoASHnwWhwAAAA"));
	}


	/**
	 * GZip works as ddn encoder.
	 * @throws IOException Not expected.
	 */
	@Test
	public void gzipDdn() throws IOException
	{
		DdnElement ddn = Ddn.create("a = 1; s { b = text; }");
		String enc = ddn.toString(GZip.PLAINTEXT);

		DdnElement r = Ddn.open(new ByteArrayInputStream(enc.getBytes(StandardCharsets.UTF_8)), new Ddn.Options(GZip.PLAINTEXT));
		assertEquals("text", r.get("s/b").getValue());
	}


	/**
	 * Files are encoded.
	 * @throws IOException Not expected.
	 */
	@Test
	public void encodeFile() throws IOException
	{
		Path f = _dir.resolve("data.bin");
		Files.write(f, new byte[] { 0, 0, 7 });

		assertEquals("007", Base62.fromFile(f));
		assertEquals("000007", Hex.fromFile(f));
		assertEquals("AAAH", Base64.fromFile(f));
	}
}
