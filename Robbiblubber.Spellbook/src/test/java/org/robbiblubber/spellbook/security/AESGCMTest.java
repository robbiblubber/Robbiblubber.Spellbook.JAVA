package org.robbiblubber.spellbook.security;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.stream.IntStream;

import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.robbiblubber.spellbook.ddn.Ddn;
import org.robbiblubber.spellbook.ddn.DdnElement;
import org.robbiblubber.spellbook.encoding.Base62;
import org.robbiblubber.spellbook.encoding.Base64;
import org.robbiblubber.spellbook.encoding.PlainText;



/**
 * Tests for AES-GCM encryption; the format is checked against the JCE directly.
 */
public class AESGCMTest
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private constants                                                                                                //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Small number of iterations for fast tests.
	 */
	private static final int _FAST = 1000;

	/**
	 * Test text.
	 */
	private static final String _TEXT = "Hello Spellbook, äöü €!";



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Decrypts with the JCE.
	 * @param key Key.
	 * @param enc Encrypted data.
	 * @param h Header length.
	 * @return Returns the data.
	 * @throws Exception Not expected.
	 */
	private static byte[] _jceDecrypt(byte[] key, byte[] enc, int h) throws Exception
	{
		Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
		c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, enc, h, 12));
		c.updateAAD(enc, 0, h);
		return c.doFinal(enc, h + 12, enc.length - h - 12);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Data encrypted with a key is restored.
	 * @param size Key size.
	 */
	@ParameterizedTest
	@ValueSource(ints = { 16, 24, 32 })
	public void keyRoundTrip(int size)
	{
		byte[] key = AESGCM.generateKey(size);
		byte[] data = _TEXT.getBytes(StandardCharsets.UTF_8);
		byte[] enc = AESGCM.encrypt(data, key);

		assertEquals(1 + 12 + data.length + 16, enc.length);
		assertEquals(1, enc[0]);
		assertArrayEquals(data, AESGCM.decrypt(enc, key));
		assertEquals(0, AESGCM.decrypt(AESGCM.encrypt(new byte[0], key), key).length);
	}


	/**
	 * Every encryption uses a new nonce.
	 */
	@Test
	public void keyRandomNonce()
	{
		byte[] key = AESGCM.generateKey();
		byte[] data = { 1, 2, 3 };

		assertFalse(Arrays.equals(AESGCM.encrypt(data, key), AESGCM.encrypt(data, key)));
	}


	/**
	 * The key format can be read with plain AES-GCM.
	 * @throws Exception Not expected.
	 */
	@Test
	public void keyStandardFormat() throws Exception
	{
		byte[] key = AESGCM.generateKey();
		byte[] data = "interop".getBytes(StandardCharsets.UTF_8);

		assertArrayEquals(data, _jceDecrypt(key, AESGCM.encrypt(data, key), 1));
	}


	/**
	 * Modified data, wrong keys and truncated data are detected.
	 */
	@Test
	public void keyTamperedThrows()
	{
		byte[] key = AESGCM.generateKey();
		byte[] enc = AESGCM.encrypt("secret data".getBytes(StandardCharsets.UTF_8), key);

		for(int i = 0; i < enc.length; i++)
		{
			byte[] t = enc.clone();
			t[i] ^= 1;
			assertThrows(CryptographicException.class, () -> AESGCM.decrypt(t, key));
		}

		assertThrows(CryptographicException.class, () -> AESGCM.decrypt(enc, AESGCM.generateKey()));
		assertThrows(CryptographicException.class, () -> AESGCM.decrypt(Arrays.copyOf(enc, enc.length - 1), key));
		assertThrows(CryptographicException.class, () -> AESGCM.decrypt(new byte[0], key));
		assertThrows(CryptographicException.class, () -> AESGCM.decrypt(new byte[20], key));
	}


	/**
	 * Data encrypted with a password is restored, also by another instance.
	 */
	@Test
	public void passwordRoundTrip()
	{
		AESGCM a = new AESGCM("geheim", null, _FAST);
		AESGCM b = new AESGCM("geheim", null, _FAST);
		String enc = a.encodeString(_TEXT);

		assertEquals(_TEXT, a.decodeToString(enc));
		assertEquals(_TEXT, b.decodeToString(enc));
		assertNotEquals(a.encodeString("x"), a.encodeString("x"));
		assertEquals(-42, a.decodeToInt(a.encodeInt(-42)));
		assertEquals(_FAST, a.getIterations());
	}


	/**
	 * The password format can be read with plain PBKDF2 and AES-GCM.
	 * @throws Exception Not expected.
	 */
	@Test
	public void passwordStandardFormat() throws Exception
	{
		AESGCM a = new AESGCM("geheim", null, _FAST);
		byte[] data = "interop".getBytes(StandardCharsets.UTF_8);
		byte[] enc = a.encrypt(data);

		assertEquals(2, enc[0]);
		assertArrayEquals(new byte[] { 0, 0, 0x03, (byte) 0xe8 }, Arrays.copyOfRange(enc, 1, 5));

		PBEKeySpec spec = new PBEKeySpec("geheim".toCharArray(), Arrays.copyOfRange(enc, 5, 21), _FAST, 256);
		byte[] key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();

		assertArrayEquals(data, _jceDecrypt(key, enc, 21));
	}


	/**
	 * A wrong password is detected.
	 */
	@Test
	public void passwordWrongThrows()
	{
		String enc = new AESGCM("geheim", null, _FAST).encodeString("data");

		assertThrows(CryptographicException.class, () -> new AESGCM("Geheim", null, _FAST).decodeToString(enc));
	}


	/**
	 * Key and password formats are not mixed.
	 */
	@Test
	public void formatsNotMixed()
	{
		AESGCM k = new AESGCM(AESGCM.generateKey());
		AESGCM p = new AESGCM("geheim", null, _FAST);

		assertThrows(CryptographicException.class, () -> p.decrypt(k.encrypt(new byte[] { 1 })));
		assertThrows(CryptographicException.class, () -> k.decrypt(p.encrypt(new byte[] { 1 })));
	}


	/**
	 * The static string methods use the default iterations.
	 */
	@Test
	public void staticStrings()
	{
		String enc = AESGCM.encrypt("Hello", "geheim");
		byte[] raw = Base64.toBytes(enc);

		assertEquals(2, raw[0]);
		assertArrayEquals(new byte[] { 0x00, 0x09, 0x27, (byte) 0xc0 }, Arrays.copyOfRange(raw, 1, 5));
		assertEquals("Hello", AESGCM.decrypt(enc, "geheim"));
		assertEquals("Hello", AESGCM.decrypt(AESGCM.encrypt("Hello", "geheim", Base62.DEFAULT), "geheim", Base62.DEFAULT));
	}


	/**
	 * Ddn files are encrypted.
	 * @throws IOException Not expected.
	 */
	@Test
	public void ddnEncrypted() throws IOException
	{
		AESGCM c = new AESGCM(AESGCM.generateKey(), Base62.DEFAULT);
		DdnElement ddn = Ddn.create("a = 1; s { b = text; }");
		String enc = ddn.toString(c);

		assertFalse(enc.contains("text"));
		DdnElement r = Ddn.open(new ByteArrayInputStream(enc.getBytes(StandardCharsets.UTF_8)), new Ddn.Options(c));
		assertEquals("text", r.get("s/b").getValue());
	}


	/**
	 * Invalid parameters throw.
	 */
	@Test
	public void invalidParametersThrow()
	{
		assertThrows(IllegalArgumentException.class, () -> new AESGCM(new byte[15]));
		assertThrows(IllegalArgumentException.class, () -> new AESGCM(AESGCM.generateKey(), PlainText.DEFAULT));
		assertThrows(IllegalArgumentException.class, () -> new AESGCM("x", PlainText.DEFAULT));
		assertThrows(IllegalArgumentException.class, () -> new AESGCM("x", null, 0));
		assertThrows(IllegalArgumentException.class, () -> new AESGCM("x", null, AESGCM.MAX_ITERATIONS + 1));
		assertThrows(IllegalArgumentException.class, () -> AESGCM.generateKey(20));
	}


	/**
	 * An instance can be used by several threads.
	 */
	@Test
	public void parallelRoundTrip()
	{
		AESGCM c = new AESGCM("geheim", null, _FAST);

		IntStream.range(0, 50).parallel().forEach(m -> assertEquals("v" + m, c.decodeToString(c.encodeString("v" + m))));
	}
}
