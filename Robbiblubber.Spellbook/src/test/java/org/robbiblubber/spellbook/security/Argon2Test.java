package org.robbiblubber.spellbook.security;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.robbiblubber.spellbook.encoding.Hex;



/**
 * Tests for BLAKE2b and Argon2; expected values are taken from RFC 7693, RFC 9106 and the reference implementation.
 */
public class Argon2Test
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a filled byte array.
	 * @param value Value.
	 * @param length Length.
	 * @return Returns the array.
	 */
	private static byte[] _fill(int value, int length)
	{
		byte[] rval = new byte[length];
		Arrays.fill(rval, (byte) value);
		return rval;
	}


	/**
	 * Gets UTF-8 bytes.
	 * @param s String.
	 * @return Returns the bytes.
	 */
	private static byte[] _utf8(String s)
	{
		return s.getBytes(StandardCharsets.UTF_8);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * BLAKE2b matches the reference implementation, also when data is added in parts.
	 * @param length Data length.
	 * @param hex64 Expected 64 byte hash.
	 * @param hex20 Expected 20 byte hash.
	 */
	@ParameterizedTest
	@CsvSource({
		"0, 786a02f742015903c6c6fd852552d272912f4740e15847618a86e217f71f5419d25e1031afee585313896444934eb04b903a685b1448b755d56f701afe9be2ce, 3345524abf6bbe1809449224b5972c41790b6cf2",
		"1, dc19b62fbd4e480a12134892649b0c86c21540830bf61aa81e7e13868e7d23ed78ed66b94f6ea8bb779261b98782745fc85ad1dfe9b07859ed77c28b94eaac85, 105ecc26ae21e421275312c6c5b50e8a006dbc3b",
		"127, 3dd556bc15bb8a1c16ce9bc28f245325f5bfc50e84f44c539b7172295d22d81b613a19324b278b3a06dca69a7c9f7d38b9862fa8f2230a9818fe126ef207aa17, e47f8d9e8bfce39cb6e5926c6d0ded3c18f71c38",
		"128, 88134c9c2bda5481ec42b0d53611231ab7c21ccbbbcf5bc813acffea3eef47c1bb198748d222a9a0d0899631eb39b8c63d61ab1bc8128196e615dc9032ebf5bf, e71d1237aec06bba9ffe14256ec0958a36204a72",
		"129, 458471021bb1880be73a9a9054316b4b5b83cd27e0ece6f76987d52eb53ccea9ea89e5f1d5a45343536d439e4a125e733c41f2aef79aa299d076a10fc3b283f2, 5843afe9a36ab8752f2c006d73fd482b1480cd13",
		"256, 8055742fadd993ad58a28ef85b80e63059a8944b9fc74e65ff7dbbc6a133ac5fa7ea85ff285e7e93d1cb52e1e6ec49cc6a2c56183a953b91982dfcb6aee9e0fd, bae91822e7c7d8d4134e642ea36a8054eada4973",
		"1000, 82dd7f967c8cf7d791ab973f395ce10666ac0616a47b0042abc07ab7f9057733d2ccd271b1679e3074256091e733eec08744c08d86a079c8e690e887dd4810f4, 4b1a4ba0315ebe9053809eadb76774adb770d783"
	})
	public void blake2bReference(int length, String hex64, String hex20)
	{
		byte[] data = new byte[length];
		for(int i = 0; i < length; i++) { data[i] = (byte) (((i * 31) + 7) % 256); }

		assertEquals(hex64, Hex.fromBytes(_Blake2b._hash(64, data)));
		assertEquals(hex20, Hex.fromBytes(_Blake2b._hash(20, data)));

		_Blake2b inc = new _Blake2b(64);
		for(int i = 0; i < length; i += 50) { inc._update(data, i, Math.min(50, length - i)); }
		assertEquals(hex64, Hex.fromBytes(inc._final()));
	}


	/**
	 * RFC 9106 test vectors.
	 * @param type Argon2 variant.
	 * @param hex Expected tag.
	 */
	@ParameterizedTest
	@CsvSource({
		"ARGON2D, 512b391b6f1162975371d30919734294f868e3be3984f3c1a13a4db9fabe4acb",
		"ARGON2I, c814d9d1dc7f37aa13f0d77f2494bda1c8de6b016dd388d29952a4c4672b6ce8",
		"ARGON2ID, 0d640df58d78766c08c037a34a8b53c9d01ef0452d75b65eb52520e96b01e659"
	})
	public void rfc9106TestVectors(Argon2Type type, String hex)
	{
		byte[] tag = Argon2.deriveKey(type, _fill(1, 32), _fill(2, 16), 32, 3, 4, 32, _fill(3, 8), _fill(4, 12));
		assertEquals(hex, Hex.fromBytes(tag));
	}


	/**
	 * Raw keys match the reference implementation.
	 */
	@Test
	public void referenceImplementationRawKeys()
	{
		assertEquals("452f4f83130e7bb2dbc1fe343f627784da5829b0f047537428666e2d1dccfe716c0546debc1890b7f504805e91ab9f3e3c2951d617cfb4162ccf"
					 + "62952356ad13a9b3aff9a2d6f2cffe577be4f8eadcea9ef618999956fdabf24cce8fe2c3e5ccc60f1f4c",
					 Hex.fromBytes(Argon2.deriveKey(Argon2Type.ARGON2ID, _utf8("password"), _utf8("somesalt"), 256, 2, 3, 100)));
		assertEquals("e81a955bf680a3ebb88879c8f8cfbd33",
					 Hex.fromBytes(Argon2.deriveKey(Argon2Type.ARGON2I, _utf8("pw"), _utf8("saltsalt"), 100, 1, 3, 16)));
	}


	/**
	 * PHC strings of the reference implementation are verified.
	 * @param password Password.
	 * @param hash Hash.
	 */
	@ParameterizedTest
	@CsvSource(delimiter = '|', value = {
		"Spellbook äöü|$argon2id$v=19$m=1024,t=3,p=2$MDEyMzQ1Njc4OWFiY2RlZg$IdDAQ6bTzw4c/9roK0I/cUC7gGffcbI+rvgnsdqlBMk",
		"Spellbook äöü|$argon2i$v=19$m=1024,t=3,p=2$MDEyMzQ1Njc4OWFiY2RlZg$mKDv86mPkVtELoKnXI197DJQzd2gSLQN2QeaJZsYPOY",
		"Spellbook äöü|$argon2d$v=19$m=1024,t=3,p=2$MDEyMzQ1Njc4OWFiY2RlZg$vvpUMZIpncfWnjsDh8j+IHzQkiqVTu+esdBAoQ4X1xM",
		"''|$argon2id$v=19$m=8,t=1,p=1$c2FsdHNhbHQ$R3u9vA"
	})
	public void referenceImplementationVerify(String password, String hash)
	{
		assertTrue(Argon2.DEFAULT.verify(password, hash));
		assertFalse(Argon2.DEFAULT.verify(password + "x", hash));
	}


	/**
	 * Hashes are salted and verified.
	 */
	@Test
	public void hashAndVerify()
	{
		Argon2 a = new Argon2(Argon2Type.ARGON2ID, 64, 1, 2);
		String h1 = a.hash("geheim");
		String h2 = a.hash("geheim");

		assertTrue(h1.matches("^\\$argon2id\\$v=19\\$m=64,t=1,p=2\\$[A-Za-z0-9+/]{22}\\$[A-Za-z0-9+/]{43}$"), h1);
		assertNotEquals(h1, h2);
		assertTrue(a.verify("geheim", h1));
		assertFalse(a.verify("Geheim", h1));
		assertTrue(Argon2.DEFAULT.verify("geheim", h1));
		assertTrue(new Argon2(Argon2Type.ARGON2I, 32, 1, 1).hash("x").startsWith("$argon2i$v=19$m=32,t=1,p=1$"));
	}


	/**
	 * The default parameters follow the OWASP recommendation.
	 */
	@Test
	public void defaults()
	{
		Argon2 a = Argon2.DEFAULT;

		assertEquals(Argon2Type.ARGON2ID, a.getType());
		assertEquals(19456, a.getMemory());
		assertEquals(2, a.getIterations());
		assertEquals(1, a.getParallelism());
		assertTrue(a.hash("geheim").startsWith("$argon2id$v=19$m=19456,t=2,p=1$"));
	}


	/**
	 * Hashes with a secret are only verified with the same secret.
	 */
	@Test
	public void secret()
	{
		Argon2 a = new Argon2(Argon2Type.ARGON2ID, 32, 1, 1, 16, 32, _utf8("pepper"));
		String h = a.hash("geheim");

		assertTrue(a.verify("geheim", h));
		assertFalse(new Argon2(Argon2Type.ARGON2ID, 32, 1, 1).verify("geheim", h));
		assertFalse(new Argon2(Argon2Type.ARGON2ID, 32, 1, 1, 16, 32, _utf8("salt")).verify("geheim", h));
	}


	/**
	 * Keys are derived deterministically.
	 */
	@Test
	public void deriveKey()
	{
		Argon2 a = new Argon2(Argon2Type.ARGON2ID, 32, 1, 1, 16, 64, null);
		byte[] pw = _utf8("geheim");
		byte[] salt = _fill(7, 16);
		byte[] k1 = a.deriveKey(pw, salt);

		assertEquals(64, k1.length);
		assertArrayEquals(k1, a.deriveKey(pw, salt));
		assertFalse(Arrays.equals(k1, a.deriveKey(pw, salt, new byte[] { 1 })));
		assertArrayEquals(k1, Argon2.deriveKey(Argon2Type.ARGON2ID, pw, salt, 32, 1, 1, 64));
		assertThrows(IllegalArgumentException.class, () -> a.deriveKey(pw, new byte[] { 1, 2, 3 }));
	}


	/**
	 * Hashes with other parameters need to be renewed.
	 */
	@Test
	public void needsRehash()
	{
		Argon2 weak = new Argon2(Argon2Type.ARGON2ID, 32, 1, 1);
		Argon2 strong = new Argon2(Argon2Type.ARGON2ID, 64, 2, 1);
		String h = weak.hash("geheim");

		assertFalse(weak.needsRehash(h));
		assertTrue(strong.needsRehash(h));
		assertFalse(strong.needsRehash(strong.hash("geheim")));
		assertTrue(new Argon2(Argon2Type.ARGON2I, 32, 1, 1).needsRehash(h));
		assertTrue(new Argon2(Argon2Type.ARGON2ID, 32, 1, 2).needsRehash(h));
		assertTrue(weak.needsRehash(new Pbkdf2(null, 10).hash("geheim")));
	}


	/**
	 * Invalid parameters throw.
	 */
	@Test
	public void invalidParametersThrow()
	{
		assertThrows(IllegalArgumentException.class, () -> new Argon2(Argon2Type.ARGON2ID, 7, 2, 1));
		assertThrows(IllegalArgumentException.class, () -> new Argon2(Argon2Type.ARGON2ID, 15, 2, 2));
		assertThrows(IllegalArgumentException.class, () -> new Argon2(Argon2Type.ARGON2ID, Argon2.MAX_MEMORY + 1, 2, 1));
		assertThrows(IllegalArgumentException.class, () -> new Argon2(Argon2Type.ARGON2ID, 19456, 0, 1));
		assertThrows(IllegalArgumentException.class, () -> new Argon2(Argon2Type.ARGON2ID, 19456, 2, 0));
		assertThrows(IllegalArgumentException.class, () -> new Argon2(Argon2Type.ARGON2ID, 19456, 2, 256));
		assertThrows(IllegalArgumentException.class, () -> new Argon2(Argon2Type.ARGON2ID, 19456, 2, 1, 7, 32, null));
		assertThrows(IllegalArgumentException.class, () -> new Argon2(Argon2Type.ARGON2ID, 19456, 2, 1, 16, 15, null));
		assertThrows(IllegalArgumentException.class, () -> new Argon2(null, 19456, 2, 1));
		assertThrows(IllegalArgumentException.class, () -> Argon2.deriveKey(Argon2Type.ARGON2ID, new byte[0], new byte[8], 8, 1, 1, 3));
	}


	/**
	 * Invalid hashes are not verified and need to be renewed.
	 * @param hash Hash.
	 */
	@ParameterizedTest
	@ValueSource(strings = {
		"",
		"geheim",
		"$argon2id$v=16$m=8,t=1,p=1$c2FsdHNhbHQ$R3u9vA",
		"$argon2x$v=19$m=8,t=1,p=1$c2FsdHNhbHQ$R3u9vA",
		"$argon2id$v=19$m=8,t=1$c2FsdHNhbHQ$R3u9vA",
		"$argon2id$v=19$m=7,t=1,p=1$c2FsdHNhbHQ$R3u9vA",
		"$argon2id$v=19$m=8,t=0,p=1$c2FsdHNhbHQ$R3u9vA",
		"$argon2id$v=19$m=8,t=1,p=1$c2FsdA$R3u9vA",
		"$argon2id$v=19$m=8,t=1,p=1$c2FsdHNhbHQ$R3u9v!",
		"$pbkdf2-sha256$i=1000$c2FsdHNhbHQ$R3u9vA"
	})
	public void invalidHashNotVerified(String hash)
	{
		assertFalse(Argon2.DEFAULT.verify("", hash));
		assertTrue(Argon2.DEFAULT.needsRehash(hash));
	}
}
