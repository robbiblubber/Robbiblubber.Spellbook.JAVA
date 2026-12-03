package org.robbiblubber.spellbook.encoding;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;



/**
 * Tests for {@link PlainText} and the default methods of {@link Encoder}.
 */
public class PlainTextTest
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Leaves text and numbers readable.
	 */
	@Test
	public void plainText()
	{
		PlainText p = PlainText.DEFAULT;
		assertEquals("ä€", p.encodeString("ä€"));
		assertEquals("ä€", p.decodeToString("ä€"));
		assertEquals("-42", p.encodeInt(-42));
		assertEquals(-42, p.decodeToInt("-42"));
		assertEquals(Long.MIN_VALUE, p.decodeToLong(p.encodeLong(Long.MIN_VALUE)));
		assertEquals(0.1, p.decodeToDouble(p.encodeDouble(0.1)));
		assertArrayEquals("abc".getBytes(StandardCharsets.UTF_8), p.decodeToBytes("abc"));
		assertArrayEquals(new byte[] { 0, 0, 'a' }, p.decodeToBytes("a", 3));
		assertThrows(IllegalArgumentException.class, () -> p.decodeToInt("x"));
		assertThrows(IllegalArgumentException.class, () -> p.decodeToBytes("abcd", 3));
	}


	/**
	 * Encodes numbers little-endian in the default methods.
	 */
	@Test
	public void defaultMethods()
	{
		Encoder hex = new EncoderBase()
		{
			@Override
			public byte[] encode(byte[] data)
			{
				var rval = new StringBuilder();
				for(byte i: data) { rval.append(String.format("%02x", i)); }
				return rval.toString().getBytes(StandardCharsets.US_ASCII);
			}

			@Override
			public byte[] decode(byte[] data)
			{
				String s = new String(data, StandardCharsets.US_ASCII);
				byte[] rval = new byte[s.length() / 2];
				for(int i = 0; i < rval.length; i++) { rval[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16); }
				return rval;
			}
		};

		assertEquals("01000000", hex.encodeInt(1));
		assertEquals(1, hex.decodeToInt("01000000"));
		assertEquals(-2L, hex.decodeToLong(hex.encodeLong(-2L)));
		assertEquals(Math.PI, hex.decodeToDouble(hex.encodeDouble(Math.PI)));
		assertEquals("416263", hex.encodeString("Abc"));
		assertEquals("Abc", hex.decodeToString("416263"));
	}
}
