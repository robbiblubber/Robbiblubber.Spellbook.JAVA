package org.robbiblubber.spellbook.security;

import java.nio.charset.Charset;
import java.util.Arrays;

import org.robbiblubber.spellbook.encoding.Base62;
import org.robbiblubber.spellbook.encoding.Base64;
import org.robbiblubber.spellbook.encoding.BaseN;
import org.robbiblubber.spellbook.encoding.Encoder;
import org.robbiblubber.spellbook.encoding.EncoderBase;
import org.robbiblubber.spellbook.encoding.Hex;
import org.robbiblubber.spellbook.encoding.InvertedBase62;
import org.robbiblubber.spellbook.encoding.PlainText;



/**
 * This class implements the FunnelCake obfuscation algorithm.
 * <p>FunnelCake combines the data with a key stream derived from a secret by XOR. It is simple, fast and easy to port to other
 * platforms, but it is not an encryption that withstands a determined attacker: the key stream is the same for every message
 * with the same secret, the data is not protected against modification, and the secret is not strengthened against guessing.
 * Use it to keep casual readers out of configuration files and similar data. For data that has to be protected, use
 * {@link AESGCM}.</p>
 * <p>The output is identical to Spellbook.NET and all earlier versions.</p>
 */
public final class FunnelCake extends EncoderBase implements Encrypter
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private constants                                                                                                //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Seed string.
	 */
	private static final String _SEED = "ZDQwZGI1YmFhNDVlNTM5ZTRmM2JiYjU4ZGQ1OGNjZDJkZDNiMjJiNThlYTBmYjE4MjdlOWNkNGFhM2U3Zjk5NQ";

	/**
	 * Default secret.
	 */
	private static final String _DEFAULT_SECRET = "hUZ6wwgC20Qy";



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static fields                                                                                            //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Hash that generates the key stream.
	 */
	private static final SHA256 _hash = new SHA256(new BaseN(92));



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private fields                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Encoder that converts the obfuscated data to text.
	 */
	private final Encoder _encoder;

	/**
	 * Secret.
	 */
	private final String _secret;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a new instance of this class that writes plain text and uses the default secret.
	 */
	public FunnelCake()
	{
		this(null, null);
	}


	/**
	 * Creates a new instance of this class that uses the default secret.
	 * @param encoder Encoder that converts the obfuscated data to text; {@code null} for plain text.
	 */
	public FunnelCake(Encoder encoder)
	{
		this(encoder, null);
	}


	/**
	 * Creates a new instance of this class that writes plain text.
	 * @param secret Secret; {@code null} for the default secret.
	 */
	public FunnelCake(String secret)
	{
		this(null, secret);
	}


	/**
	 * Creates a new instance of this class.
	 * @param encoder Encoder that converts the obfuscated data to text; {@code null} for plain text.
	 * @param secret Secret; {@code null} for the default secret.
	 */
	public FunnelCake(Encoder encoder, String secret)
	{
		_encoder = ((encoder == null) ? PlainText.DEFAULT : encoder);
		_secret = ((secret == null) ? _DEFAULT_SECRET : secret);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Checks that plain text output can be restored.
	 * @param encoder Encoder.
	 * @param text Text.
	 * @param data Obfuscated data.
	 * @return Returns the text.
	 * @throws IllegalArgumentException Thrown when the text cannot be restored.
	 */
	private static String _check(Encoder encoder, String text, byte[] data)
	{
		if((encoder instanceof PlainText) && (!Arrays.equals(text.getBytes(encoder.getCharset()), data)))
		{
			throw new IllegalArgumentException("The obfuscated data cannot be written as plain text. Use another encoder, such as Base64.");
		}

		return text;
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public constants                                                                                                 //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Instance using Base64 encoding and the default secret.
	 */
	public static final FunnelCake BASE64 = new FunnelCake(Base64.DEFAULT);

	/**
	 * Instance using Base62 encoding and the default secret.
	 */
	public static final FunnelCake BASE62 = new FunnelCake(Base62.DEFAULT);

	/**
	 * Instance using inverted Base62 encoding and the default secret.
	 */
	public static final FunnelCake INVERTED_BASE62 = new FunnelCake(InvertedBase62.DEFAULT);

	/**
	 * Instance using hexadecimal encoding and the default secret.
	 */
	public static final FunnelCake HEX = new FunnelCake(Hex.DEFAULT);

	/**
	 * Instance using plain text and the default secret.
	 * <p>Only text that results in valid characters can be written; see {@link #encrypt(String, String, Encoder)}.</p>
	 */
	public static final FunnelCake PLAINTEXT = new FunnelCake(PlainText.DEFAULT);



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public static methods                                                                                            //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Obfuscates data.
	 * @param data Data.
	 * @param secret Secret.
	 * @return Returns the obfuscated data.
	 */
	public static byte[] encrypt(byte[] data, String secret)
	{
		byte[] rval = new byte[data.length];
		String seed = _SEED;
		int pos = 0;

		while(pos < data.length)
		{
			seed = _hash.hashString(secret + seed);
			for(int i = 0; (i < seed.length()) && (pos < data.length); i++, pos++) { rval[pos] = (byte) (data[pos] ^ seed.charAt(i)); }
		}

		return rval;
	}


	/**
	 * Obfuscates a string and writes it as plain text.
	 * @param s String.
	 * @param secret Secret.
	 * @return Returns the obfuscated string.
	 * @throws IllegalArgumentException Thrown when the result contains bytes that are not valid characters.
	 */
	public static String encrypt(String s, String secret)
	{
		return encrypt(s, secret, PlainText.DEFAULT);
	}


	/**
	 * Obfuscates a string.
	 * @param s String.
	 * @param secret Secret.
	 * @param encoder Encoder that converts the obfuscated data to text.
	 * @return Returns the obfuscated string.
	 * @throws IllegalArgumentException Thrown when the encoder is {@link PlainText} and the result contains bytes that are not
	 *                                  valid characters. This happens for most text with non-ASCII characters; use another
	 *                                  encoder for such text.
	 */
	public static String encrypt(String s, String secret, Encoder encoder)
	{
		byte[] data = encrypt(s.getBytes(encoder.getCharset()), secret);
		return _check(encoder, encoder.encodeBytes(data), data);
	}


	/**
	 * Restores obfuscated data.
	 * @param data Obfuscated data.
	 * @param secret Secret.
	 * @return Returns the data.
	 */
	public static byte[] decrypt(byte[] data, String secret)
	{
		return encrypt(data, secret);
	}


	/**
	 * Restores an obfuscated string that has been written as plain text.
	 * @param s Obfuscated string.
	 * @param secret Secret.
	 * @return Returns the string.
	 */
	public static String decrypt(String s, String secret)
	{
		return decrypt(s, secret, PlainText.DEFAULT);
	}


	/**
	 * Restores an obfuscated string.
	 * @param s Obfuscated string.
	 * @param secret Secret.
	 * @param encoder Encoder that has been used to convert the obfuscated data to text.
	 * @return Returns the string.
	 */
	public static String decrypt(String s, String secret, Encoder encoder)
	{
		return new String(decrypt(encoder.decodeToBytes(s), secret), encoder.getCharset());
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
	 */
	@Override
	public byte[] encrypt(byte[] data)
	{
		return encrypt(data, _secret);
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public byte[] decrypt(byte[] data)
	{
		return encrypt(data, _secret);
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
	 * @throws IllegalArgumentException Thrown when the encoder is {@link PlainText} and the result contains bytes that are not
	 *                                  valid characters.
	 */
	@Override
	public String encodeBytes(byte[] value)
	{
		byte[] data = encode(value);
		return _check(_encoder, new String(data, getCharset()), data);
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public byte[] encode(byte[] data)
	{
		return _encoder.encode(encrypt(data, _secret));
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public byte[] decode(byte[] data)
	{
		return decrypt(_encoder.decode(data), _secret);
	}
}
