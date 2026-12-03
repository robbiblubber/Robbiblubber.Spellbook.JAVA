package org.robbiblubber.spellbook.security;

import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.robbiblubber.spellbook.encoding.Encoder;
import org.robbiblubber.spellbook.encoding.EncoderBase;
import org.robbiblubber.spellbook.encoding.PlainText;



/**
 * This class encrypts data with AES-GCM.
 * <p>Every message gets a random nonce, so the same data never results in the same output, and an authentication tag, so
 * modified data or a wrong key is detected on decryption. The key is either given directly (16, 24 or 32 bytes) or derived from
 * a password with PBKDF2-SHA256 and a random salt.</p>
 * <p>Binary format, all integers big-endian:</p>
 * <ul>
 *   <li>Key: {@code 0x01 | nonce (12) | ciphertext | tag (16)}.</li>
 *   <li>Password: {@code 0x02 | iterations (4) | salt (16) | nonce (12) | ciphertext | tag (16)}; the key is
 *       PBKDF2-SHA256(UTF-8 password, salt, iterations, 32 bytes).</li>
 * </ul>
 * <p>The bytes before the nonce are passed to AES-GCM as associated data. The format is the same as in Spellbook.NET and can be
 * read with any AES-GCM implementation, for example WebCrypto or OpenSSL.</p>
 */
public final class AESGCM extends EncoderBase implements Encrypter
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private constants                                                                                                //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Format identifier for data encrypted with a key.
	 */
	private static final byte _FORMAT_KEY = 1;

	/**
	 * Format identifier for data encrypted with a password.
	 */
	private static final byte _FORMAT_PASSWORD = 2;

	/**
	 * Nonce size in bytes.
	 */
	private static final int _NONCE_SIZE = 12;

	/**
	 * Tag size in bytes.
	 */
	private static final int _TAG_SIZE = 16;

	/**
	 * Salt size in bytes.
	 */
	private static final int _SALT_SIZE = 16;

	/**
	 * Maximum number of derived keys kept for decryption.
	 */
	private static final int _MAX_CACHED_KEYS = 32;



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
	 * Encoder that converts encrypted data to text.
	 */
	private final Encoder _encoder;

	/**
	 * Number of PBKDF2 iterations; 0 if the instance uses a key.
	 */
	private final int _iterations;

	/**
	 * Key used for encryption; empty for a decrypt-only instance.
	 */
	private final byte[] _key;

	/**
	 * Header written before the nonce.
	 */
	private final byte[] _header;

	/**
	 * Password; {@code null} if the instance uses a key.
	 */
	private final String _password;

	/**
	 * Keys derived from the password, by header.
	 */
	private final ConcurrentHashMap<String, byte[]> _keys = new ConcurrentHashMap<>();



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a new instance of this class that uses a key and writes Base64.
	 * @param key Key; 16, 24 or 32 bytes. Use {@link #generateKey()} to create one.
	 * @throws IllegalArgumentException Thrown when the key size is invalid.
	 */
	public AESGCM(byte[] key)
	{
		this(key, null);
	}


	/**
	 * Creates a new instance of this class that uses a key.
	 * @param key Key; 16, 24 or 32 bytes. Use {@link #generateKey()} to create one.
	 * @param encoder Encoder that converts encrypted data to text; {@code null} for Base64.
	 * @throws IllegalArgumentException Thrown when the key size is invalid or the encoder is {@link PlainText}.
	 */
	public AESGCM(byte[] key, Encoder encoder)
	{
		_checkKeySize(key.length);

		_encoder = _getEncoder(encoder);
		_iterations = 0;
		_key = key.clone();
		_header = new byte[] { _FORMAT_KEY };
		_password = null;
	}


	/**
	 * Creates a new instance of this class that uses a password and writes Base64.
	 * @param password Password.
	 */
	public AESGCM(String password)
	{
		this(password, null, DEFAULT_ITERATIONS);
	}


	/**
	 * Creates a new instance of this class that uses a password.
	 * @param password Password.
	 * @param encoder Encoder that converts encrypted data to text; {@code null} for Base64.
	 * @throws IllegalArgumentException Thrown when the encoder is {@link PlainText}.
	 */
	public AESGCM(String password, Encoder encoder)
	{
		this(password, encoder, DEFAULT_ITERATIONS);
	}


	/**
	 * Creates a new instance of this class that uses a password.
	 * <p>The key is derived once with a random salt; all data encrypted by this instance uses that salt. Data with other salts
	 * is decrypted as well, the keys are derived as needed and cached.</p>
	 * @param password Password.
	 * @param encoder Encoder that converts encrypted data to text; {@code null} for Base64.
	 * @param iterations Number of PBKDF2 iterations; from 1 to {@link #MAX_ITERATIONS}.
	 * @throws IllegalArgumentException Thrown when the number of iterations is invalid or the encoder is {@link PlainText}.
	 */
	public AESGCM(String password, Encoder encoder, int iterations)
	{
		if((iterations < 1) || (iterations > MAX_ITERATIONS))
		{
			throw new IllegalArgumentException("The number of iterations must be between 1 and " + MAX_ITERATIONS + ".");
		}

		_encoder = _getEncoder(encoder);
		_iterations = iterations;
		_password = password;

		_header = new byte[5 + _SALT_SIZE];
		_header[0] = _FORMAT_PASSWORD;
		ByteBuffer.wrap(_header, 1, 4).putInt(iterations);
		byte[] salt = new byte[_SALT_SIZE];
		_random.nextBytes(salt);
		System.arraycopy(salt, 0, _header, 5, _SALT_SIZE);

		_key = Pbkdf2._derive(Pbkdf2.Algorithm.SHA256, password, salt, iterations, 32);
		_keys.put(Base64.getEncoder().encodeToString(_header), _key);
	}


	/**
	 * Creates a new instance of this class for decryption only, without deriving a key.
	 * @param encoder Encoder.
	 * @param password Password.
	 */
	private AESGCM(Encoder encoder, String password)
	{
		_encoder = encoder;
		_iterations = DEFAULT_ITERATIONS;
		_password = password;
		_key = new byte[0];
		_header = new byte[0];
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Validates the encoder.
	 * @param encoder Encoder; {@code null} for Base64.
	 * @return Returns the encoder.
	 * @throws IllegalArgumentException Thrown when the encoder is {@link PlainText}.
	 */
	private static Encoder _getEncoder(Encoder encoder)
	{
		if(encoder instanceof PlainText) { throw new IllegalArgumentException("Encrypted data cannot be written as plain text."); }

		return ((encoder == null) ? org.robbiblubber.spellbook.encoding.Base64.DEFAULT : encoder);
	}


	/**
	 * Checks a key size.
	 * @param size Key size in bytes.
	 * @throws IllegalArgumentException Thrown when the key size is invalid.
	 */
	private static void _checkKeySize(int size)
	{
		if((size != 16) && (size != 24) && (size != 32)) { throw new IllegalArgumentException("The key must have 16, 24 or 32 bytes."); }
	}


	/**
	 * Runs AES-GCM.
	 * @param mode Cipher mode.
	 * @param key Key.
	 * @param data Data.
	 * @param h Header length.
	 * @param input Input offset in the data.
	 * @param len Input length.
	 * @return Returns the result.
	 * @throws CryptographicException Thrown when the data has been modified or the key is wrong.
	 */
	private static byte[] _run(int mode, byte[] key, byte[] data, int h, int input, int len)
	{
		try
		{
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(mode, new SecretKeySpec(key, "AES"), new GCMParameterSpec(_TAG_SIZE * 8, data, h, _NONCE_SIZE));
			cipher.updateAAD(data, 0, h);

			return cipher.doFinal(data, input, len);
		}
		catch(AEADBadTagException ex)
		{
			throw new CryptographicException("The data has been modified or the key is wrong.", ex);
		}
		catch(GeneralSecurityException ex)
		{
			throw new CryptographicException("AES-GCM failed: " + ex.getMessage(), ex);
		}
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private methods                                                                                                  //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets the key for a password header.
	 * @param data Data starting with the header.
	 * @param h Header length.
	 * @return Returns the key.
	 * @throws CryptographicException Thrown when the header is invalid.
	 */
	private byte[] _getPasswordKey(byte[] data, int h)
	{
		byte[] header = Arrays.copyOf(data, h);
		String id = Base64.getEncoder().encodeToString(header);

		byte[] rval = _keys.get(id);
		if(rval != null) { return rval; }

		int iterations = ByteBuffer.wrap(header, 1, 4).getInt();
		if((iterations < 1) || (iterations > MAX_ITERATIONS)) { throw new CryptographicException("The data is invalid."); }

		rval = Pbkdf2._derive(Pbkdf2.Algorithm.SHA256, _password, Arrays.copyOfRange(header, 5, h), iterations, 32);

		if(_keys.size() >= _MAX_CACHED_KEYS) { _keys.clear(); }
		_keys.put(id, rval);

		return rval;
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public constants                                                                                                 //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Default number of PBKDF2 iterations for passwords (OWASP recommendation).
	 */
	public static final int DEFAULT_ITERATIONS = 600_000;

	/**
	 * Maximum number of PBKDF2 iterations accepted when decrypting.
	 */
	public static final int MAX_ITERATIONS = 10_000_000;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public static methods                                                                                            //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Generates a random 32 byte key.
	 * @return Returns the key.
	 */
	public static byte[] generateKey()
	{
		return generateKey(32);
	}


	/**
	 * Generates a random key.
	 * @param size Key size in bytes; 16, 24 or 32.
	 * @return Returns the key.
	 * @throws IllegalArgumentException Thrown when the key size is invalid.
	 */
	public static byte[] generateKey(int size)
	{
		_checkKeySize(size);

		byte[] rval = new byte[size];
		_random.nextBytes(rval);
		return rval;
	}


	/**
	 * Encrypts data with a key.
	 * @param data Data.
	 * @param key Key; 16, 24 or 32 bytes.
	 * @return Returns the encrypted data.
	 * @throws IllegalArgumentException Thrown when the key size is invalid.
	 */
	public static byte[] encrypt(byte[] data, byte[] key)
	{
		return new AESGCM(key).encrypt(data);
	}


	/**
	 * Decrypts data with a key.
	 * @param data Encrypted data.
	 * @param key Key; 16, 24 or 32 bytes.
	 * @return Returns the data.
	 * @throws IllegalArgumentException Thrown when the key size is invalid.
	 * @throws CryptographicException Thrown when the data is invalid, has been modified or the key is wrong.
	 */
	public static byte[] decrypt(byte[] data, byte[] key)
	{
		return new AESGCM(key).decrypt(data);
	}


	/**
	 * Encrypts a string with a password and writes Base64.
	 * <p>The key is derived for every call, which takes some time. Use an instance to encrypt several strings.</p>
	 * @param s String.
	 * @param password Password.
	 * @return Returns the encrypted string.
	 */
	public static String encrypt(String s, String password)
	{
		return encrypt(s, password, null);
	}


	/**
	 * Encrypts a string with a password.
	 * <p>The key is derived for every call, which takes some time. Use an instance to encrypt several strings.</p>
	 * @param s String.
	 * @param password Password.
	 * @param encoder Encoder that converts encrypted data to text; {@code null} for Base64.
	 * @return Returns the encrypted string.
	 * @throws IllegalArgumentException Thrown when the encoder is {@link PlainText}.
	 */
	public static String encrypt(String s, String password, Encoder encoder)
	{
		return new AESGCM(password, encoder).encodeString(s);
	}


	/**
	 * Decrypts a Base64 string with a password.
	 * @param s Encrypted string.
	 * @param password Password.
	 * @return Returns the string.
	 * @throws CryptographicException Thrown when the data is invalid, has been modified or the password is wrong.
	 */
	public static String decrypt(String s, String password)
	{
		return decrypt(s, password, null);
	}


	/**
	 * Decrypts a string with a password.
	 * @param s Encrypted string.
	 * @param password Password.
	 * @param encoder Encoder that has been used to convert encrypted data to text; {@code null} for Base64.
	 * @return Returns the string.
	 * @throws IllegalArgumentException Thrown when the encoder is {@link PlainText}.
	 * @throws CryptographicException Thrown when the data is invalid, has been modified or the password is wrong.
	 */
	public static String decrypt(String s, String password, Encoder encoder)
	{
		return new AESGCM(_getEncoder(encoder), password).decodeToString(s);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets the number of PBKDF2 iterations.
	 * @return Returns the number of iterations; 0 if the instance uses a key.
	 */
	public int getIterations()
	{
		return _iterations;
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [interface] Encrypter                                                                                            //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * {@inheritDoc}
	 */
	@Override
	public Encoder getEncoder()
	{
		return _encoder;
	}


	/**
	 * {@inheritDoc}
	 * @throws IllegalStateException Thrown when the instance has been created for decryption only.
	 */
	@Override
	public byte[] encrypt(byte[] data)
	{
		if(_key.length == 0) { throw new IllegalStateException("This instance cannot encrypt."); }

		int h = _header.length;
		byte[] nonce = new byte[_NONCE_SIZE];
		_random.nextBytes(nonce);

		byte[] input = new byte[h + _NONCE_SIZE + data.length];
		System.arraycopy(_header, 0, input, 0, h);
		System.arraycopy(nonce, 0, input, h, _NONCE_SIZE);
		System.arraycopy(data, 0, input, h + _NONCE_SIZE, data.length);

		byte[] ct = _run(Cipher.ENCRYPT_MODE, _key, input, h, h + _NONCE_SIZE, data.length);

		byte[] rval = Arrays.copyOf(input, h + _NONCE_SIZE + ct.length);
		System.arraycopy(ct, 0, rval, h + _NONCE_SIZE, ct.length);

		return rval;
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public byte[] decrypt(byte[] data)
	{
		int h;
		byte[] key;

		if((data.length > 0) && (data[0] == _FORMAT_KEY) && (_password == null))
		{
			h = 1;
			key = _key;
		}
		else if((data.length >= (5 + _SALT_SIZE)) && (data[0] == _FORMAT_PASSWORD) && (_password != null))
		{
			h = (5 + _SALT_SIZE);
			key = _getPasswordKey(data, h);
		}
		else { throw new CryptographicException("The data is invalid or has not been encrypted with " + ((_password == null) ? "a key." : "a password.")); }

		if(data.length < (h + _NONCE_SIZE + _TAG_SIZE)) { throw new CryptographicException("The data is invalid."); }

		return _run(Cipher.DECRYPT_MODE, key, data, h, h + _NONCE_SIZE, data.length - h - _NONCE_SIZE);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [override] EncoderBase                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * {@inheritDoc}
	 */
	@Override
	public Charset getCharset()
	{
		return _encoder.getCharset();
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public byte[] encode(byte[] data)
	{
		return _encoder.encode(encrypt(data));
	}


	/**
	 * {@inheritDoc}
	 * @throws CryptographicException Thrown when the data is invalid, has been modified or the key is wrong.
	 */
	@Override
	public byte[] decode(byte[] data)
	{
		return decrypt(_encoder.decode(data));
	}
}
