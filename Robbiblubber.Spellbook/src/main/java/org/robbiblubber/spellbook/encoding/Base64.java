package org.robbiblubber.spellbook.encoding;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;



/**
 * This class implements Base64 encoding.
 * <p>Padding characters are omitted by default and optional when decoding. Decoding accepts the standard and the URL-safe
 * alphabet and ignores white space.</p>
 */
public final class Base64 extends EncoderBase
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private fields                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Determines if the URL-safe alphabet is written.
	 */
	private final boolean _urlSafe;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a new instance of this class with the standard alphabet.
	 */
	public Base64()
	{
		this(null, false);
	}


	/**
	 * Creates a new instance of this class.
	 * @param charset Character set that converts between strings and bytes; {@code null} for UTF-8.
	 * @param urlSafe Determines if the URL-safe alphabet ({@code -} and {@code _} instead of {@code +} and {@code /}) is written.
	 */
	public Base64(Charset charset, boolean urlSafe)
	{
		super(charset);
		_urlSafe = urlSafe;
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public constants                                                                                                 //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Base64 alphabet, including the padding character.
	 */
	public static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/=";

	/**
	 * URL-safe Base64 alphabet.
	 */
	public static final String URL_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_";

	/**
	 * Default instance.
	 */
	public static final Base64 DEFAULT = new Base64();

	/**
	 * Instance that writes the URL-safe alphabet.
	 */
	public static final Base64 URL = new Base64(null, true);



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public static methods                                                                                            //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Converts bytes to a Base64 string.
	 * @param value Bytes.
	 * @return Returns the encoded string.
	 */
	public static String fromBytes(byte[] value)
	{
		return DEFAULT.encodeBytes(value);
	}


	/**
	 * Converts a string to a Base64 string.
	 * @param value String.
	 * @return Returns the encoded string.
	 */
	public static String fromString(String value)
	{
		return DEFAULT.encodeString(value);
	}


	/**
	 * Converts an integer to a Base64 string.
	 * @param value Value.
	 * @return Returns the encoded string.
	 */
	public static String fromInt(int value)
	{
		return DEFAULT.encodeInt(value);
	}


	/**
	 * Converts a long integer to a Base64 string.
	 * @param value Value.
	 * @return Returns the encoded string.
	 */
	public static String fromLong(long value)
	{
		return DEFAULT.encodeLong(value);
	}


	/**
	 * Converts a double to a Base64 string.
	 * @param value Value.
	 * @return Returns the encoded string.
	 */
	public static String fromDouble(double value)
	{
		return DEFAULT.encodeDouble(value);
	}


	/**
	 * Reads a file into a Base64 string.
	 * @param file File.
	 * @return Returns the encoded string.
	 * @throws IOException Thrown when the file cannot be read.
	 */
	public static String fromFile(Path file) throws IOException
	{
		return DEFAULT.encodeFile(file);
	}


	/**
	 * Converts a Base64 string to bytes.
	 * @param s Encoded string.
	 * @return Returns the decoded bytes.
	 * @throws IllegalArgumentException Thrown when the string is invalid.
	 */
	public static byte[] toBytes(String s)
	{
		return DEFAULT.decodeToBytes(s);
	}


	/**
	 * Converts a Base64 string to a string.
	 * @param s Encoded string.
	 * @return Returns the decoded string.
	 * @throws IllegalArgumentException Thrown when the string is invalid.
	 */
	public static String decode(String s)
	{
		return DEFAULT.decodeToString(s);
	}


	/**
	 * Converts a Base64 string to an integer.
	 * @param s Encoded string.
	 * @return Returns the value.
	 * @throws IllegalArgumentException Thrown when the string is invalid.
	 */
	public static int toInt(String s)
	{
		return DEFAULT.decodeToInt(s);
	}


	/**
	 * Converts a Base64 string to a long integer.
	 * @param s Encoded string.
	 * @return Returns the value.
	 * @throws IllegalArgumentException Thrown when the string is invalid.
	 */
	public static long toLong(String s)
	{
		return DEFAULT.decodeToLong(s);
	}


	/**
	 * Converts a Base64 string to a double.
	 * @param s Encoded string.
	 * @return Returns the value.
	 * @throws IllegalArgumentException Thrown when the string is invalid.
	 */
	public static double toDouble(String s)
	{
		return DEFAULT.decodeToDouble(s);
	}


	/**
	 * Converts bytes to a Base64 string.
	 * @param value Bytes.
	 * @param pad Determines if padding characters are written.
	 * @return Returns the encoded string.
	 */
	public static String fromBytes(byte[] value, boolean pad)
	{
		return DEFAULT.encodeBytes(value, pad);
	}


	/**
	 * Converts a string to a Base64 string.
	 * @param value String.
	 * @param pad Determines if padding characters are written.
	 * @return Returns the encoded string.
	 */
	public static String fromString(String value, boolean pad)
	{
		return DEFAULT.encodeString(value, pad);
	}


	/**
	 * Reads a file into a Base64 string.
	 * @param file File.
	 * @param pad Determines if padding characters are written.
	 * @return Returns the encoded string.
	 * @throws IOException Thrown when the file cannot be read.
	 */
	public static String fromFile(Path file, boolean pad) throws IOException
	{
		return DEFAULT.encodeFile(file, pad);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets if the URL-safe alphabet is written.
	 * @return Returns {@code true} for the URL-safe alphabet, otherwise {@code false}.
	 */
	public boolean isUrlSafe()
	{
		return _urlSafe;
	}


	/**
	 * Converts bytes to an encoded string.
	 * @param value Bytes.
	 * @param pad Determines if padding characters are written.
	 * @return Returns the encoded string.
	 */
	public String encodeBytes(byte[] value, boolean pad)
	{
		java.util.Base64.Encoder enc = (_urlSafe ? java.util.Base64.getUrlEncoder() : java.util.Base64.getEncoder());
		if(!pad) { enc = enc.withoutPadding(); }

		return enc.encodeToString(value);
	}


	/**
	 * Converts a string to an encoded string.
	 * @param value String.
	 * @param pad Determines if padding characters are written.
	 * @return Returns the encoded string.
	 */
	public String encodeString(String value, boolean pad)
	{
		return encodeBytes(value.getBytes(getCharset()), pad);
	}


	/**
	 * Reads a file into an encoded string.
	 * @param file File.
	 * @param pad Determines if padding characters are written.
	 * @return Returns the encoded string.
	 * @throws IOException Thrown when the file cannot be read.
	 */
	public String encodeFile(Path file, boolean pad) throws IOException
	{
		return encodeBytes(Files.readAllBytes(file), pad);
	}


	/**
	 * Encodes a byte array.
	 * @param data Data.
	 * @param pad Determines if padding characters are written.
	 * @return Returns the encoded data.
	 */
	public byte[] encode(byte[] data, boolean pad)
	{
		return encodeBytes(data, pad).getBytes(getCharset());
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [interface] Encoder                                                                                              //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * {@inheritDoc}
	 */
	@Override
	public String encodeBytes(byte[] value)
	{
		return encodeBytes(value, false);
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public byte[] decodeToBytes(String s)
	{
		StringBuilder b = new StringBuilder(s.length() + 3);
		for(int i = 0; i < s.length(); i++)
		{
			char c = s.charAt(i);
			if(Character.isWhitespace(c) || (c == '=')) { continue; }

			b.append((c == '-') ? '+' : ((c == '_') ? '/' : c));
		}

		if((b.length() % 4) == 1) { throw new IllegalArgumentException("Invalid Base64 string length."); }
		while((b.length() % 4) != 0) { b.append('='); }

		return java.util.Base64.getDecoder().decode(b.toString());
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public byte[] encode(byte[] data)
	{
		return encode(data, false);
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public byte[] decode(byte[] data)
	{
		return decodeToBytes(new String(data, getCharset()));
	}
}
