package org.robbiblubber.spellbook.security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Objects;

import javax.crypto.Mac;
import javax.crypto.SecretKey;

import org.robbiblubber.spellbook.encoding.Base64;



/**
 * This class hashes passwords with PBKDF2.
 * <p>Hashes are written in the PHC string format {@code $pbkdf2-sha256$i=600000$salt$hash} with Base64 salt and hash. The
 * default parameters follow the OWASP recommendations: SHA-256 with 600,000 iterations, a 16 byte salt and a 32 byte hash.
 * Passwords are converted to bytes with UTF-8.</p>
 */
public final class Pbkdf2 implements PasswordHasher
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static fields                                                                                            //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Random number generator.
	 */
	private static final SecureRandom _random = new SecureRandom();



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private fields                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Hash algorithm.
	 */
	private final Algorithm _algorithm;

	/**
	 * Number of iterations.
	 */
	private final int _iterations;

	/**
	 * Salt size in bytes.
	 */
	private final int _saltSize;

	/**
	 * Hash size in bytes.
	 */
	private final int _hashSize;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a new instance of this class with default parameters.
	 */
	public Pbkdf2()
	{
		this(Algorithm.SHA256, 0, 16, 32);
	}


	/**
	 * Creates a new instance of this class.
	 * @param algorithm Hash algorithm.
	 */
	public Pbkdf2(Algorithm algorithm)
	{
		this(algorithm, 0, 16, 32);
	}


	/**
	 * Creates a new instance of this class.
	 * @param algorithm Hash algorithm.
	 * @param iterations Number of iterations; 0 for the OWASP recommendation (600,000 for SHA-256, 210,000 for SHA-384 and
	 *                   SHA-512).
	 * @throws IllegalArgumentException Thrown when a parameter is invalid.
	 */
	public Pbkdf2(Algorithm algorithm, int iterations)
	{
		this(algorithm, iterations, 16, 32);
	}


	/**
	 * Creates a new instance of this class.
	 * @param algorithm Hash algorithm; {@code null} for SHA-256.
	 * @param iterations Number of iterations; 0 for the OWASP recommendation (600,000 for SHA-256, 210,000 for SHA-384 and
	 *                   SHA-512).
	 * @param saltSize Salt size in bytes; at least 8.
	 * @param hashSize Hash size in bytes; at least 16.
	 * @throws IllegalArgumentException Thrown when a parameter is invalid.
	 */
	public Pbkdf2(Algorithm algorithm, int iterations, int saltSize, int hashSize)
	{
		if(algorithm == null) { algorithm = Algorithm.SHA256; }
		if(iterations < 0) { throw new IllegalArgumentException("The number of iterations must not be negative."); }
		if(saltSize < 8) { throw new IllegalArgumentException("The salt must have at least 8 bytes."); }
		if(hashSize < 16) { throw new IllegalArgumentException("The hash must have at least 16 bytes."); }

		_algorithm = algorithm;
		_iterations = ((iterations > 0) ? iterations : ((algorithm == Algorithm.SHA256) ? 600_000 : 210_000));
		_saltSize = saltSize;
		_hashSize = hashSize;
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// package static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Derives a key with PBKDF2 (RFC 8018).
	 * @param algorithm Hash algorithm.
	 * @param password Password bytes; may be empty.
	 * @param salt Salt.
	 * @param iterations Number of iterations.
	 * @param length Key length in bytes.
	 * @return Returns the key.
	 */
	static byte[] _derive(Algorithm algorithm, byte[] password, byte[] salt, int iterations, int length)
	{
		try
		{
			Mac mac = Mac.getInstance(algorithm._mac);
			mac.init(new _Key(algorithm._mac, password));

			int hlen = mac.getMacLength();
			byte[] rval = new byte[length];
			byte[] block = new byte[4];

			for(int b = 1, pos = 0; pos < length; b++, pos += hlen)
			{
				block[0] = (byte) (b >>> 24);
				block[1] = (byte) (b >>> 16);
				block[2] = (byte) (b >>> 8);
				block[3] = (byte) b;

				mac.update(salt);
				byte[] u = mac.doFinal(block);
				byte[] t = u.clone();

				for(int i = 1; i < iterations; i++)
				{
					u = mac.doFinal(u);
					for(int k = 0; k < t.length; k++) { t[k] ^= u[k]; }
				}

				System.arraycopy(t, 0, rval, pos, Math.min(hlen, length - pos));
			}

			return rval;
		}
		catch(GeneralSecurityException ex) { throw new IllegalStateException("PBKDF2 is not available.", ex); }
	}


	/**
	 * Derives a key with PBKDF2.
	 * @param algorithm Hash algorithm.
	 * @param password Password; converted with UTF-8.
	 * @param salt Salt.
	 * @param iterations Number of iterations.
	 * @param length Key length in bytes.
	 * @return Returns the key.
	 */
	static byte[] _derive(Algorithm algorithm, String password, byte[] salt, int iterations, int length)
	{
		return _derive(algorithm, password.getBytes(StandardCharsets.UTF_8), salt, iterations, length);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Parses a password hash.
	 * @param hash Password hash.
	 * @return Returns the parsed hash, or {@code null} if the hash is invalid.
	 */
	private static _Parsed _parse(String hash)
	{
		String[] parts = hash.split("\\$", -1);
		if((parts.length != 5) || (!parts[0].isEmpty())) { return null; }

		Algorithm algorithm = null;
		for(Algorithm i: Algorithm.values())
		{
			if(i._name.equals(parts[1])) { algorithm = i; }
		}
		if(algorithm == null) { return null; }

		if((!parts[2].startsWith("i=")) || (!parts[2].substring(2).matches("[0-9]{1,9}"))) { return null; }
		int iterations = Integer.parseInt(parts[2].substring(2));
		if(iterations < 1) { return null; }

		try
		{
			byte[] salt = Base64.toBytes(parts[3]);
			byte[] key = Base64.toBytes(parts[4]);

			return (((salt.length > 0) && (key.length > 0)) ? new _Parsed(algorithm, iterations, salt, key) : null);
		}
		catch(IllegalArgumentException ex) { return null; }
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public constants                                                                                                 //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Instance with default parameters.
	 */
	public static final Pbkdf2 DEFAULT = new Pbkdf2();



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public static methods                                                                                            //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Derives a key from a password.
	 * @param algorithm Hash algorithm.
	 * @param password Password.
	 * @param salt Salt.
	 * @param iterations Number of iterations.
	 * @param length Key length in bytes.
	 * @return Returns the key.
	 * @throws IllegalArgumentException Thrown when the number of iterations or the length is less than 1.
	 */
	public static byte[] deriveKey(Algorithm algorithm, byte[] password, byte[] salt, int iterations, int length)
	{
		Objects.requireNonNull(algorithm, "algorithm");
		if(iterations < 1) { throw new IllegalArgumentException("The number of iterations must be at least 1."); }
		if(length < 1) { throw new IllegalArgumentException("The length must be at least 1."); }

		return _derive(algorithm, password, salt, iterations, length);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets the hash algorithm.
	 * @return Returns the algorithm.
	 */
	public Algorithm getAlgorithm()
	{
		return _algorithm;
	}


	/**
	 * Gets the number of iterations.
	 * @return Returns the number of iterations.
	 */
	public int getIterations()
	{
		return _iterations;
	}


	/**
	 * Gets the salt size.
	 * @return Returns the salt size in bytes.
	 */
	public int getSaltSize()
	{
		return _saltSize;
	}


	/**
	 * Gets the hash size.
	 * @return Returns the hash size in bytes.
	 */
	public int getHashSize()
	{
		return _hashSize;
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [interface] PasswordHasher                                                                                       //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * {@inheritDoc}
	 */
	@Override
	public String hash(String password)
	{
		byte[] salt = new byte[_saltSize];
		_random.nextBytes(salt);

		byte[] key = _derive(_algorithm, password, salt, _iterations, _hashSize);
		return ("$" + _algorithm._name + "$i=" + _iterations + "$" + Base64.fromBytes(salt) + "$" + Base64.fromBytes(key));
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public boolean verify(String password, String hash)
	{
		_Parsed p = _parse(hash);
		if(p == null) { return false; }

		return MessageDigest.isEqual(_derive(p.algorithm(), password, p.salt(), p.iterations(), p.key().length), p.key());
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public boolean needsRehash(String hash)
	{
		_Parsed p = _parse(hash);
		if(p == null) { return true; }

		return ((p.algorithm() != _algorithm) || (p.iterations() < _iterations) || (p.salt().length < _saltSize) || (p.key().length < _hashSize));
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [enum] Algorithm                                                                                                 //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * This enumeration defines the hash algorithms for PBKDF2.
	 */
	public enum Algorithm
	{
		/**
		 * SHA-256.
		 */
		SHA256("pbkdf2-sha256", "HmacSHA256"),

		/**
		 * SHA-384.
		 */
		SHA384("pbkdf2-sha384", "HmacSHA384"),

		/**
		 * SHA-512.
		 */
		SHA512("pbkdf2-sha512", "HmacSHA512");



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// constructors                                                                                                 //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Creates a new instance of this enumeration.
		 * @param name PHC name.
		 * @param mac MAC algorithm.
		 */
		Algorithm(String name, String mac)
		{
			_name = name;
			_mac = mac;
		}



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// package fields                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * PHC name.
		 */
		final String _name;

		/**
		 * MAC algorithm.
		 */
		final String _mac;
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] _Parsed                                                                                                  //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * This record holds a parsed password hash.
	 * @param algorithm Algorithm.
	 * @param iterations Number of iterations.
	 * @param salt Salt.
	 * @param key Key.
	 */
	private record _Parsed(Algorithm algorithm, int iterations, byte[] salt, byte[] key)
	{}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] _Key                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * This class wraps raw key bytes; unlike {@code SecretKeySpec} it accepts empty keys (empty passwords).
	 */
	private static final class _Key implements SecretKey
	{
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// private constants                                                                                            //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Serial version.
		 */
		private static final long serialVersionUID = 1L;



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// private fields                                                                                               //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Algorithm.
		 */
		private final String _algorithm;

		/**
		 * Key bytes.
		 */
		private final byte[] _key;



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// constructors                                                                                                 //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * Creates a new instance of this class.
		 * @param algorithm Algorithm.
		 * @param key Key bytes.
		 */
		_Key(String algorithm, byte[] key)
		{
			_algorithm = algorithm;
			_key = key.clone();
		}



		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////
		// [interface] SecretKey                                                                                        //
		//////////////////////////////////////////////////////////////////////////////////////////////////////////////////

		/**
		 * {@inheritDoc}
		 */
		@Override
		public String getAlgorithm()
		{
			return _algorithm;
		}


		/**
		 * {@inheritDoc}
		 */
		@Override
		public String getFormat()
		{
			return "RAW";
		}


		/**
		 * {@inheritDoc}
		 */
		@Override
		public byte[] getEncoded()
		{
			return _key.clone();
		}
	}
}
