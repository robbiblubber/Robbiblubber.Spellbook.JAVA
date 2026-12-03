package org.robbiblubber.spellbook.security;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.robbiblubber.spellbook.ddn.Ddn;
import org.robbiblubber.spellbook.ddn.DdnElement;
import org.robbiblubber.spellbook.encoding.Base62;
import org.robbiblubber.spellbook.encoding.Base64;
import org.robbiblubber.spellbook.encoding.Hex;
import org.robbiblubber.spellbook.encoding.PlainText;



/**
 * Tests for FunnelCake; expected values are taken from the .NET library.
 */
public class FunnelCakeTest
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private constants                                                                                                //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Long test text.
	 */
	private static final String _LONG = "Lorem ipsum dolor sit amet, 0123456789. ".repeat(12);



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Results are identical to Spellbook.NET.
	 * @param s String.
	 * @param b62 Base62 result.
	 * @param b64 Base64 result.
	 * @param hex Hexadecimal result.
	 * @param ib62 Inverted Base62 result.
	 * @param secret62 Base62 result with secret "geheim".
	 * @param static64 Base64 result of the static method with secret "geheim".
	 */
	@ParameterizedTest
	@CsvSource(delimiter = '|', value = {
		"Hello|45aOwIE|NhdSOTI|3617523932|45AoWie|7x2wKcS|aSs8WFA",
		"Passwort123!|IXo33VLPA1nSKnDR|LhNNJipeP1sMWHxF|2e134d262a5e3f5b0c587c45|ixO33vlpa1NskNdr|jYUyHOnNBCwq2Q5x|cS8jR0hOJy8QBAxJ",
		"äöü€ Spellbook|6YjFoTCQnWLbTp02dU6FOt9KSu|vdb9456Nr62RShwURUxcVgFPOA|bdd6fde39e8dafad914a1c14454c5c56014f38|6yJfOtcqNwlBtP02Du6foT9ksU|7qAHwiZWyxre0W47IqZnjrrH8C|4uqTgvydt9mNFmwYHR5CCVM/CA"
	})
	public void compatible(String s, String b62, String b64, String hex, String ib62, String secret62, String static64)
	{
		assertEquals(b62, FunnelCake.BASE62.encodeString(s));
		assertEquals(b64, FunnelCake.BASE64.encodeString(s));
		assertEquals(hex, FunnelCake.HEX.encodeString(s));
		assertEquals(ib62, FunnelCake.INVERTED_BASE62.encodeString(s));
		assertEquals(secret62, new FunnelCake(Base62.DEFAULT, "geheim").encodeString(s));
		assertEquals(static64, FunnelCake.encrypt(s, "geheim", Base64.DEFAULT));

		assertEquals(s, FunnelCake.BASE62.decodeToString(b62));
		assertEquals(s, FunnelCake.BASE64.decodeToString(b64));
		assertEquals(s, FunnelCake.HEX.decodeToString(hex));
		assertEquals(s, FunnelCake.INVERTED_BASE62.decodeToString(ib62));
		assertEquals(s, new FunnelCake(Base62.DEFAULT, "geheim").decodeToString(secret62));
		assertEquals(s, FunnelCake.decrypt(static64, "geheim", Base64.DEFAULT));
	}


	/**
	 * Long text results are identical to Spellbook.NET.
	 */
	@Test
	public void compatibleLongText()
	{
		assertEquals("7577af534c5e20cc29ea3ab7539d69918b9934f6e1effbf44741845864ee4769", SHA256.getHash(FunnelCake.BASE62.encodeString(_LONG)));
		assertEquals("10fdab2b03d6bc3ac0d2634ded7759928a48260878893ca566223e354bd04d4d", SHA256.getHash(FunnelCake.BASE64.encodeString(_LONG)));
		assertEquals("483b243a2634945b9be677e0b1bb4ea376a5ca805b1a4c9d670b9481142f6950", SHA256.getHash(FunnelCake.HEX.encodeString(_LONG)));
		assertEquals("716dd22b6b761c38a41d285c2391ff3f7b552b17e5c82366ff99378221def7da",
					 SHA256.getHash(FunnelCake.INVERTED_BASE62.encodeString(_LONG)));
		assertEquals("fd1fafaac19af1c603d36aa6b636454f33acbc477a0c969f4e0b1df19b7a833e",
					 SHA256.getHash(new FunnelCake(Base62.DEFAULT, "geheim").encodeString(_LONG)));
		assertEquals("ce0282e78fb86b8487dffc548aaa450201c742be7789d05a9d814238a064b1af",
					 SHA256.getHash(FunnelCake.encrypt(_LONG, "geheim", Base64.DEFAULT)));
		assertEquals(_LONG, FunnelCake.BASE62.decodeToString(FunnelCake.BASE62.encodeString(_LONG)));
	}


	/**
	 * Byte and number results are identical to Spellbook.NET.
	 */
	@Test
	public void compatibleBytesAndNumbers()
	{
		byte[] data = new byte[300];
		for(int i = 0; i < data.length; i++) { data[i] = (byte) i; }

		assertEquals("8b9b8dbd686c3299188d6e63c520fd489478153b22c7a9469b34523242c768e7", SHA256.getHash(Hex.fromBytes(FunnelCake.encrypt(data, "k"))));
		assertArrayEquals(data, FunnelCake.decrypt(FunnelCake.encrypt(data, "k"), "k"));
		assertEquals("1yKwl8", FunnelCake.BASE62.encodeInt(123456789));
		assertEquals("858dc1aaa2ceb2d0", FunnelCake.HEX.encodeLong(-5));
		assertEquals(123456789, FunnelCake.BASE62.decodeToInt("1yKwl8"));
		assertEquals("~r>U]1M/=jOd  04n SOklvt[;fPNFmr[9jRF/PEr)bq)C!iE\\TN=y4viKVD",
					 new String(FunnelCake.encrypt(new byte[60], "hUZ6wwgC20Qy"), StandardCharsets.US_ASCII));
	}


	/**
	 * Plain text results are identical to Spellbook.NET.
	 */
	@Test
	public void compatiblePlainText()
	{
		assertEquals("692B3C5850011408627F76", Hex.UPPER.encodeBytes(FunnelCake.encrypt("Hello ASCII", "geheim").getBytes(StandardCharsets.UTF_8)));
		assertEquals("3617523932110C7C7E2306", Hex.UPPER.encodeBytes(FunnelCake.PLAINTEXT.encodeString("Hello ASCII").getBytes(StandardCharsets.UTF_8)));
		assertEquals("Hello ASCII", FunnelCake.decrypt(FunnelCake.encrypt("Hello ASCII", "geheim"), "geheim"));
		assertEquals("Hello ASCII", FunnelCake.PLAINTEXT.decodeToString(FunnelCake.PLAINTEXT.encodeString("Hello ASCII")));
	}


	/**
	 * Plain text output that cannot be restored throws.
	 */
	@Test
	public void plainTextNonAsciiThrows()
	{
		assertThrows(IllegalArgumentException.class, () -> FunnelCake.encrypt("äöü€ Spellbook", "geheim"));
		assertThrows(IllegalArgumentException.class, () -> FunnelCake.PLAINTEXT.encodeString("äöü€ Spellbook"));
		assertThrows(IllegalArgumentException.class, () -> new FunnelCake("geheim").encodeString("äöü€ Spellbook"));
	}


	/**
	 * Leading zero bytes are restored.
	 */
	@Test
	public void leadingZeroRoundTrip()
	{
		assertEquals(0, FunnelCake.encrypt("~abc".getBytes(StandardCharsets.US_ASCII), "hUZ6wwgC20Qy")[0]);
		assertEquals("~abc", FunnelCake.BASE62.decodeToString(FunnelCake.BASE62.encodeString("~abc")));
		assertEquals("~abc", FunnelCake.INVERTED_BASE62.decodeToString(FunnelCake.INVERTED_BASE62.encodeString("~abc")));
	}


	/**
	 * FunnelCake works as encrypter and ddn encoder.
	 * @throws IOException Not expected.
	 */
	@Test
	public void encrypter() throws IOException
	{
		Encrypter e = new FunnelCake(Base64.DEFAULT, "geheim");
		byte[] data = { 1, 2, 3, (byte) 250 };

		assertSame(Base64.DEFAULT, e.getEncoder());
		assertArrayEquals(data, e.decrypt(e.encrypt(data)));
		assertArrayEquals(FunnelCake.encrypt(data, "geheim"), e.encrypt(data));
		assertSame(PlainText.DEFAULT, new FunnelCake().getEncoder());

		DdnElement ddn = Ddn.create("a = 1; s { b = text; }");
		String enc = ddn.toString(e);
		assertFalse(enc.contains("text"));
		DdnElement r = Ddn.open(new ByteArrayInputStream(enc.getBytes(StandardCharsets.UTF_8)), new Ddn.Options(e));
		assertEquals("text", r.get("s/b").getValue());
	}


	/**
	 * Results are the same in several threads.
	 */
	@Test
	public void parallelSameResult()
	{
		String expected = FunnelCake.BASE62.encodeString(_LONG);

		IntStream.range(0, 50).parallel().forEach(m -> assertEquals(expected, FunnelCake.BASE62.encodeString(_LONG)));
	}
}
