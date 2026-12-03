package org.robbiblubber.spellbook.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.robbiblubber.spellbook.encoding.Base62;
import org.robbiblubber.spellbook.encoding.Base64;
import org.robbiblubber.spellbook.encoding.Hex;
import org.robbiblubber.spellbook.encoding.PlainText;



/**
 * Tests for the hash classes and PBKDF2; expected values are taken from the .NET library and the test vectors.
 */
public class HashTest
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private fields                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Temporary directory.
	 */
	@TempDir
	Path _dir;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Returns little-endian bytes of a long value.
	 * @param value Value.
	 * @return Returns the bytes.
	 */
	private static byte[] _bytes(long value)
	{
		return ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putLong(value).array();
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Hashes are identical to Spellbook.NET.
	 * @param value Value.
	 * @param hex SHA-256 hexadecimal.
	 * @param b62 SHA-256 Base62.
	 * @param ib62 SHA-256 inverted Base62.
	 * @param b64 SHA-256 Base64.
	 * @param md5 MD5 Base62.
	 * @param sha1 SHA-1 Base62.
	 */
	@ParameterizedTest
	@CsvSource(delimiter = '|', value = {
		"abc|ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad|iDUK5mbjE0q8kxKur8d0acwb3mlMY7nzH5i6WpR5bav|Iduk5MBJe0Q8KXkUR8D0ACWB3MLmy7NZh5I6wPr5BAV|ungWv48Bz+pBQUDeXa4iI7ADYaOWF3qctBD/YfIAFa0|4NjUkTaz87FZto8hbWIO6E|OCL0sP18XM6bXxMmNhRtCAUAlXJ",
		"''|e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855|rzWtdMwJelxEeMmeB0EiiEGkAYggupnSUjWEepHLxI5|RZwTDmWjELXeEmMEb0eIIegKayGGUPNsuJweEPhlXi5|47DEQpj8HBSa+/TImW+5JCeuQeRkm5NMpJWZG3hSuFU|6SFsQFoWZKg7DZ3I6vLDPK|V8Va6wNpvtoe1O39WAnfvMaQejJ",
		"Passwort123!|034c0f8ac5ab8ef39e1c25af63b4f8d40e9488ebb5ff03af3c583b4e4db2aa3d|mTPzcu1xQPPO6Gi3W0nXLYzGC4SSHyORwn3N6KfJtd|MtpZCU1Xqppo6gI3w0NxlyZgc4sshYorWN3n6kFjTD|A0wPisWrjvOeHCWvY7T41A6UiOu1/wOvPFg7Tk2yqj0|o5xw6RfYUKj3cwuE4nyvH|Al18ZGloY5WciMI9teXA1CgmUF4",
		"äöü€|1dd197a44296eb8305cc81951cbf2ade302ca09d5924013631e2e42103e0f2b6|74OgG812x8sQX8fIp5UpCZFIew0ZJI2Aj8ZhRfY562A|74oGg812X8Sqx8FiP5uPczfiEW0zji2aJ8zHrFy562a|HdGXpEKW64MFzIGVHL8q3jAsoJ1ZJAE2MeLkIQPg8rY|6ojuBiClwuVpNGTJbp1j1h|72lDoyNryddlsobXRKP4ZmX6OYT",
		"pw142|00dba10ee7253edc99748d5b0435e5516c52b09d263737fef1733a7f7d61446c|Cc1csipN5OIWDk6jflFtilwBKxcxG4r4e6CtZFU5fA|cC1CSIPn5oiwdK6JFLfTILWbkXCXg4R4E6cTzfu5Fa|ANuhDuclPtyZdI1bBDXlUWxSsJ0mNzf+8XM6f31hRGw|2x0JqRN9EGfDZFVVkxYR3S|3uBIH5aPl24rK58fiKB1T8kL6a",
		"pw280|0070b0c577e77657071706ac8312d37648632a00408ccb3d7d9c7d5936f8b867|6TFi6cBbf0RUlU1g8UBBM4KgP9vlOyLqzH4pdPchUt|6tfI6CbBF0ruLu1G8ubbm4kGp9VLoYlQZh4PDpCHuT|AHCwxXfndlcHFwasgxLTdkhjKgBAjMs9fZx9WTb4uGc|33YP6fHrCQRXUHe7rRDwoK|EdTxLzlutO4IxFpyAo6zqSPAckH"
	})
	public void compatible(String value, String hex, String b62, String ib62, String b64, String md5, String sha1)
	{
		assertEquals(hex, SHA256.HEX.hashString(value));
		assertEquals(b62, SHA256.BASE62.hashString(value));
		assertEquals(ib62, SHA256.INVERTED_BASE62.hashString(value));
		assertEquals(b64, SHA256.BASE64.hashString(value));
		assertEquals(md5, MD5.BASE62.hashString(value));
		assertEquals(sha1, SHA1.BASE62.hashString(value));
		assertTrue(SHA256.BASE62.verify(value, b62));
		assertTrue(SHA256.HEX.verify(value, hex));
	}


	/**
	 * Other hashes are identical to Spellbook.NET.
	 */
	@Test
	public void compatibleOther()
	{
		assertEquals("pTB2uLHVjZnV5fgkAz4uofSJjsROB6qP8qQxoESSwuId4xoouXhO04gZe5T1XQYXLu9yRVqEEe3fmp5Wlbvy6J", SHA512.BASE62.hashString("abc"));
		assertEquals("e8a4b2ee7ede79a3afb332b5b6cc3d952a65fd8cffb897f5d18016577c33d7cc", SHA256.HEX.hashInt(42));
		assertEquals("tALa6HuT3qdyWwpSWow1x3JOo9vgJkkG0k8fmnbq2FI", SHA256.BASE62.hashInt(42));
		assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", SHA256.getHash("abc"));
	}


	/**
	 * Standard test vectors.
	 */
	@Test
	public void testVectors()
	{
		assertEquals("900150983cd24fb0d6963f7d28e17f72", MD5.getHash("abc"));
		assertEquals("a9993e364706816aba3e25717850c26c9cd0d89d", SHA1.getHash("abc"));
		assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", SHA256.getHash("abc"));
		assertEquals("cb00753f45a35e8bb5a03d699ac65007272c32ab0eded1631a8b605a43ff5bed8086072ba1e7cc2358baeca134c825a7", SHA384.getHash("abc"));
		assertEquals("ddaf35a193617abacc417349ae20413112e6fa4e89a97ea20a9eeee64b55d39a2192992a274fc1a836ba3c23a3feebbd454d4423643ce80e2a9ac94fa54ca49f",
					 SHA512.getHash("abc"));
	}


	/**
	 * Different inputs give the same hashes.
	 * @throws IOException Not expected.
	 */
	@Test
	public void inputs() throws IOException
	{
		byte[] data = "abc".getBytes(StandardCharsets.UTF_8);

		assertEquals(SHA256.getHash("abc"), SHA256.getHash(data));
		assertEquals(SHA256.getHash("abc"), SHA256.HEX.hashBytes(data));
		assertEquals(SHA256.getHash("abc"), SHA256.HEX.hashStream(new ByteArrayInputStream(data)));
		assertEquals(SHA256.getHash(_bytes(42L)), SHA256.HEX.hashLong(42L));
		assertEquals(SHA256.getHash(_bytes(Double.doubleToLongBits(1.5))), SHA256.HEX.hashDouble(1.5));
		assertNotEquals(SHA256.HEX.hashInt(42), SHA256.HEX.hashLong(42L));
	}


	/**
	 * Files are hashed, optionally with Unix line breaks.
	 * @throws IOException Not expected.
	 */
	@Test
	public void files() throws IOException
	{
		Path f = _dir.resolve("hash.txt");
		Files.write(f, new byte[] { (byte) 0xEF, (byte) 0xBB, (byte) 0xBF, 'l', 'i', 'n', 'e', '1', '\r', '\n', 'l', 'i', 'n', 'e', '2' });

		assertEquals(SHA256.getHash(Files.readAllBytes(f)), SHA256.getFileHash(f));
		assertEquals(SHA256.getHash("line1\nline2"), SHA256.getFileHash(f, true));
		assertEquals(MD5.getHash("line1\nline2", Base62.DEFAULT), MD5.getFileHash(f, true, Base62.DEFAULT));
		assertEquals(SHA512.getHash(Files.readAllBytes(f)), SHA512.HEX.hashFile(f));
	}


	/**
	 * Verification fails for other values; plain text is rejected.
	 */
	@Test
	public void verifyAndErrors()
	{
		assertFalse(SHA256.BASE62.verify("abd", "iDUK5mbjE0q8kxKur8d0acwb3mlMY7nzH5i6WpR5bav"));
		assertFalse(SHA256.BASE62.verify("abc", "short"));
		assertThrows(IllegalArgumentException.class, () -> new SHA256(PlainText.DEFAULT));
	}


	/**
	 * PBKDF2-HMAC-SHA256 test vectors are verified.
	 * @param iterations Number of iterations.
	 * @param hex Expected key.
	 */
	@ParameterizedTest
	@CsvSource({
		"1, 120fb6cffcf8b32c43e7225256c4f837a86548c92ccc35480805987cb70be17b",
		"2, ae4d0c95af6b46d32d0adff928f06dd02a303f8ef3c251dfd6e2d85a95474c43",
		"4096, c5e478d59288c841aa530db6845c4c8d962893a001ce4e11a4963873aa98134a"
	})
	public void pbkdf2TestVectors(int iterations, String hex)
	{
		String hash = "$pbkdf2-sha256$i=" + iterations + "$" + Base64.fromString("salt") + "$" + Base64.fromBytes(Hex.toBytes(hex));

		assertTrue(Pbkdf2.DEFAULT.verify("password", hash));
		assertFalse(Pbkdf2.DEFAULT.verify("Password", hash));
		assertEquals(hex, Hex.fromBytes(Pbkdf2.deriveKey(Pbkdf2.Algorithm.SHA256, "password".getBytes(StandardCharsets.UTF_8),
														 "salt".getBytes(StandardCharsets.UTF_8), iterations, 32)));
	}


	/**
	 * PBKDF2 hashes are salted and verified.
	 */
	@Test
	public void pbkdf2HashAndVerify()
	{
		Pbkdf2 p = new Pbkdf2(Pbkdf2.Algorithm.SHA512, 1000);
		String h1 = p.hash("geheim");
		String h2 = p.hash("geheim");

		assertTrue(h1.startsWith("$pbkdf2-sha512$i=1000$"));
		assertNotEquals(h1, h2);
		assertTrue(p.verify("geheim", h1));
		assertTrue(p.verify("geheim", h2));
		assertFalse(p.verify("Geheim", h1));
		assertTrue(Pbkdf2.DEFAULT.verify("geheim", h1));
		assertTrue(new Pbkdf2(Pbkdf2.Algorithm.SHA384, 10).verify("", new Pbkdf2(Pbkdf2.Algorithm.SHA384, 10).hash("")));
	}


	/**
	 * PBKDF2 detects hashes that need to be renewed; invalid hashes are not verified.
	 */
	@Test
	public void pbkdf2NeedsRehash()
	{
		Pbkdf2 weak = new Pbkdf2(null, 1000);
		Pbkdf2 strong = new Pbkdf2(null, 2000);
		String h = weak.hash("x");

		assertFalse(weak.needsRehash(h));
		assertTrue(strong.needsRehash(h));
		assertTrue(new Pbkdf2(Pbkdf2.Algorithm.SHA512, 1000).needsRehash(h));
		assertTrue(strong.needsRehash(SHA256.getHash("x")));
		assertFalse(strong.verify("x", SHA256.getHash("x")));
		assertFalse(strong.verify("x", "$pbkdf2-sha256$i=abc$AAAA$AAAA"));
		assertFalse(strong.verify("x", "$pbkdf2-md5$i=1$AAAA$AAAA"));
	}


	/**
	 * PBKDF2 parameters are validated.
	 */
	@Test
	public void pbkdf2Parameters()
	{
		assertEquals(600_000, Pbkdf2.DEFAULT.getIterations());
		assertEquals(Pbkdf2.Algorithm.SHA256, Pbkdf2.DEFAULT.getAlgorithm());
		assertEquals(210_000, new Pbkdf2(Pbkdf2.Algorithm.SHA512).getIterations());
		assertThrows(IllegalArgumentException.class, () -> new Pbkdf2(null, -1));
		assertThrows(IllegalArgumentException.class, () -> new Pbkdf2(null, 0, 4, 32));
		assertThrows(IllegalArgumentException.class, () -> new Pbkdf2(null, 0, 16, 8));
	}
}
