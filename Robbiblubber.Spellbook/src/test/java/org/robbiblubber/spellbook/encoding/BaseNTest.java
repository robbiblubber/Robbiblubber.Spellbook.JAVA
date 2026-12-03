package org.robbiblubber.spellbook.encoding;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Random;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;



/**
 * Tests for the BaseN encoders; expected values are taken from the .NET library.
 */
public class BaseNTest
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets test data.
	 * @param name Name.
	 * @return Returns the data.
	 */
	private static byte[] _data(String name)
	{
		return switch(name)
		{
			case "single" -> new byte[] { 1 };
			case "ff" -> new byte[] { (byte) 255 };
			case "text" -> "Hello Spellbook, äöü €!".getBytes(StandardCharsets.UTF_8);
			case "rand40" ->
			{
				byte[] rval = new byte[40];
				for(int i = 0; i < 40; i++) { rval[i] = (byte) (((i * 73) + 11) % 256); }
				yield rval;
			}
			case "max" ->
			{
				byte[] rval = new byte[17];
				Arrays.fill(rval, (byte) 255);
				yield rval;
			}
			default -> throw new IllegalArgumentException(name);
		};
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Bytes are encoded like in .NET.
	 * @param name Data name.
	 * @param b62 Base62.
	 * @param ib62 Inverted Base62.
	 * @param b92 Base92.
	 */
	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '`', value = {
		"single | 1 | 1 | !",
		"ff | 47 | 47 | #j",
		"text | 3f2Cm8GnRPWGuSLxCDDqMCb15yvZnT91ct5NhJ | 3F2cM8gNrpwgUslXcddQmcB15YVzNt91CT5nHj | `!=K^hvgK6I;fCb+<\\nzcru^Y9)?C42 dV*d`",
		"rand40 | x3HK5i3EI0CLACUiGGqBvL1zA7RVSzsxXGcYv5UwGkAvsgzJSDzKc | X3hk5I3ei0clacuIggQbVl1Za7rvsZSXxgCyV5uWgKaVSGZjsdZkC | `&1|Fa%KMF}rA|1od&$UWP>jKM\\,@[Om,{OsAO;L8A(\\,<YCB}`",
		"max | WAaf8lXCcWT8aQuHrZwq5R1 | waAF8LxcCwt8AqUhRzWQ5r1 | `P1;W5D+?C9%C!S~j#ydJ1`"
	})
	public void bytesCompatible(String name, String b62, String ib62, String b92)
	{
		byte[] data = _data(name);

		assertEquals(b62, Base62.fromBytes(data));
		assertEquals(ib62, InvertedBase62.fromBytes(data));
		assertEquals(b92, new BaseN(92).encodeBytes(data));
		assertArrayEquals(data, Base62.toBytes(b62));
		assertArrayEquals(data, InvertedBase62.toBytes(ib62));
		assertArrayEquals(data, new BaseN(92).decodeToBytes(b92));
	}


	/**
	 * Integers are encoded like in .NET.
	 * @param value Value.
	 * @param b62 Base62.
	 * @param ib62 Inverted Base62.
	 */
	@ParameterizedTest
	@CsvSource({ "0, 0, 0", "1, 18OWG, 18owg", "-1, 4gfFC3, 4GFfc3", "256, H32, h32", "65536, 48, 48", "2147483647, 4gfF9z, 4GFf9Z",
				 "-2147483648, 24, 24", "123456789, Okm0t, oKM0T" })
	public void intCompatible(int value, String b62, String ib62)
	{
		assertEquals(b62, Base62.fromInt(value));
		assertEquals(ib62, InvertedBase62.fromInt(value));
		assertEquals(value, Base62.toInt(b62));
		assertEquals(value, InvertedBase62.toInt(ib62));
	}


	/**
	 * Long integers are encoded like in .NET.
	 * @param value Value.
	 * @param b62 Base62.
	 */
	@ParameterizedTest
	@CsvSource({ "0, 0", "-1, LygHa16AHYF", "9223372036854775807, LygHa16AHWB", "1234567890123456789, 1qTzXuT1O4n" })
	public void longCompatible(long value, String b62)
	{
		assertEquals(b62, Base62.fromLong(value));
		assertEquals(value, Base62.toLong(b62));
	}


	/**
	 * Doubles are encoded like in .NET.
	 * @param value Value.
	 * @param b62 Base62.
	 */
	@ParameterizedTest
	@CsvSource({ "0.0, 0", "3.14159, 9UJaRsSjo8m", "-2.5e-300, 43BxPj9RXPN" })
	public void doubleCompatible(double value, String b62)
	{
		assertEquals(b62, Base62.fromDouble(value));
		assertEquals(value, Base62.toDouble(b62));
	}


	/**
	 * Strings are encoded like in .NET.
	 */
	@Test
	public void stringCompatible()
	{
		assertEquals("3f2Cm8GnRPWGuSLxCDDqMCb15yvZnT91ct5NhJ", Base62.fromString("Hello Spellbook, äöü €!"));
		assertEquals("Hello Spellbook, äöü €!", Base62.decode("3f2Cm8GnRPWGuSLxCDDqMCb15yvZnT91ct5NhJ"));
	}


	/**
	 * Leading zero digits are allowed for numbers.
	 */
	@Test
	public void intLeadingZeroDigits()
	{
		assertEquals(256, Base62.toInt("0H32"));
		assertEquals(0, Base62.toInt("0000"));
	}


	/**
	 * Leading zero bytes survive a round trip.
	 */
	@Test
	public void leadingZerosRoundTrip()
	{
		assertEquals("007", Base62.fromBytes(new byte[] { 0, 0, 7 }));
		assertArrayEquals(new byte[] { 0, 0, 7 }, Base62.toBytes("007"));
		assertArrayEquals(new byte[3], Base62.toBytes(Base62.fromBytes(new byte[3])));
		assertEquals("0", Base62.fromBytes(new byte[1]));
		assertEquals("", Base62.fromBytes(new byte[0]));
		assertEquals(0, Base62.toBytes("").length);
		assertEquals("7", Base62.DEFAULT.encodeNumber(new byte[] { 0, 0, 7 }));
	}


	/**
	 * Random data survives a round trip in all bases.
	 * @param b Base.
	 */
	@ParameterizedTest
	@ValueSource(ints = { 2, 3, 10, 16, 58, 62, 92, 129, 200, 255, 256 })
	public void randomRoundTrip(int b)
	{
		StringBuilder alphabet = new StringBuilder();
		for(int i = 0; i < 256; i++) { alphabet.append((char) (0x100 + i)); }

		BaseN enc = new BaseN(b, alphabet.toString());
		Random rnd = new Random(b);

		for(int t = 0; t < 200; t++)
		{
			byte[] data = new byte[rnd.nextInt(300)];
			rnd.nextBytes(data);
			for(int z = Math.min(rnd.nextInt(3), data.length); z > 0; z--) { data[z - 1] = 0; }

			assertArrayEquals(data, enc.decodeToBytes(enc.encodeBytes(data)));

			int i = rnd.nextInt();
			assertEquals(i, enc.decodeToInt(enc.encodeInt(i)));

			long l = rnd.nextLong();
			assertEquals(l, enc.decodeToLong(enc.encodeLong(l)));
		}
	}


	/**
	 * Large data survives a round trip.
	 */
	@Test
	public void largeDataRoundTrip()
	{
		byte[] data = new byte[20000];
		new Random(1).nextBytes(data);

		assertArrayEquals(data, Base62.toBytes(Base62.fromBytes(data)));
	}


	/**
	 * Invalid characters throw an exception with the position.
	 */
	@Test
	public void invalidCharacterThrows()
	{
		IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> Base62.toBytes("ab!c"));
		assertTrue(ex.getMessage().contains("position 2"));
		assertThrows(IllegalArgumentException.class, () -> Base62.toBytes("abc€"));
	}


	/**
	 * Invalid bases and alphabets throw an exception.
	 */
	@Test
	public void invalidAlphabetThrows()
	{
		assertThrows(IllegalArgumentException.class, () -> new BaseN(1));
		assertThrows(IllegalArgumentException.class, () -> new BaseN(257, "x".repeat(300)));
		assertThrows(IllegalArgumentException.class, () -> new BaseN(93));
		assertThrows(IllegalArgumentException.class, () -> new BaseN(3, "aab"));
		assertThrows(IllegalArgumentException.class, () -> new Base62("0123456789"));
	}


	/**
	 * Values that are too long for the type throw an exception.
	 */
	@Test
	public void tooLongThrows()
	{
		assertThrows(IllegalArgumentException.class, () -> Base62.toInt(Base62.fromLong(Long.MAX_VALUE)));
	}


	/**
	 * Custom alphabets are used.
	 */
	@Test
	public void customAlphabet()
	{
		Base62 enc = new Base62(InvertedBase62.ALPHABET);

		assertEquals(InvertedBase62.ALPHABET, enc.getAlphabet());
		assertEquals(62, enc.getBase());
		assertEquals(InvertedBase62.fromInt(123456789), enc.encodeInt(123456789));
	}
}
