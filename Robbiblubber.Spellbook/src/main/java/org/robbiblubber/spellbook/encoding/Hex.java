package org.robbiblubber.spellbook.encoding;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.util.HexFormat;



/**
 * This class implements hexadecimal encoding.
 */
public final class Hex extends EncoderBase
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private fields                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Determines if upper case letters are written.
	 */
	private final boolean _upperCase;

	/**
	 * Formatter.
	 */
	private final HexFormat _format;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a new instance of this class that writes lower case letters.
	 */
	public Hex()
	{
		this(null, false);
	}


	/**
	 * Creates a new instance of this class.
	 * @param charset Character set that converts between strings and bytes; {@code null} for UTF-8.
	 * @param upperCase Determines if upper case letters are written.
	 */
	public Hex(Charset charset, boolean upperCase)
	{
		super(charset);

		_upperCase = upperCase;
		_format = (upperCase ? HexFormat.of().withUpperCase() : HexFormat.of());
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Parses a hexadecimal number.
	 * @param s String.
	 * @param digits Maximum number of digits.
	 * @param kind Kind of value for error messages.
	 * @return Returns the value.
	 * @throws IllegalArgumentException Thrown when the string is not a valid number.
	 */
	private static int _parse(String s, int digits, String kind)
	{
		if((s == null) || s.isEmpty() || (s.length() > digits)) { throw new IllegalArgumentException("Invalid hexadecimal " + kind + " '" + s + "'."); }

		try
		{
			return HexFormat.fromHexDigits(s);
		}
		catch(IllegalArgumentException ex) { throw new IllegalArgumentException("Invalid hexadecimal " + kind + " '" + s + "'.", ex); }
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public constants                                                                                                 //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Hexadecimal alphabet.
	 */
	public static final String ALPHABET = "0123456789abcdef";

	/**
	 * Default instance; writes lower case letters.
	 */
	public static final Hex DEFAULT = new Hex();

	/**
	 * Instance that writes upper case letters.
	 */
	public static final Hex UPPER = new Hex(null, true);



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public static methods                                                                                            //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Converts bytes to a hexadecimal string.
	 * @param value Bytes.
	 * @return Returns the encoded string.
	 */
	public static String fromBytes(byte[] value)
	{
		return DEFAULT.encodeBytes(value);
	}


	/**
	 * Converts a string to a hexadecimal string.
	 * @param value String.
	 * @return Returns the encoded string.
	 */
	public static String fromString(String value)
	{
		return DEFAULT.encodeString(value);
	}


	/**
	 * Converts an integer to a hexadecimal string.
	 * @param value Value.
	 * @return Returns the encoded string.
	 */
	public static String fromInt(int value)
	{
		return DEFAULT.encodeInt(value);
	}


	/**
	 * Converts a long integer to a hexadecimal string.
	 * @param value Value.
	 * @return Returns the encoded string.
	 */
	public static String fromLong(long value)
	{
		return DEFAULT.encodeLong(value);
	}


	/**
	 * Converts a double to a hexadecimal string.
	 * @param value Value.
	 * @return Returns the encoded string.
	 */
	public static String fromDouble(double value)
	{
		return DEFAULT.encodeDouble(value);
	}


	/**
	 * Reads a file into a hexadecimal string.
	 * @param file File.
	 * @return Returns the encoded string.
	 * @throws IOException Thrown when the file cannot be read.
	 */
	public static String fromFile(Path file) throws IOException
	{
		return DEFAULT.encodeFile(file);
	}


	/**
	 * Converts a hexadecimal string to bytes.
	 * @param s Encoded string.
	 * @return Returns the decoded bytes.
	 * @throws IllegalArgumentException Thrown when the string is invalid.
	 */
	public static byte[] toBytes(String s)
	{
		return DEFAULT.decodeToBytes(s);
	}


	/**
	 * Converts a hexadecimal string to a string.
	 * @param s Encoded string.
	 * @return Returns the decoded string.
	 * @throws IllegalArgumentException Thrown when the string is invalid.
	 */
	public static String decode(String s)
	{
		return DEFAULT.decodeToString(s);
	}


	/**
	 * Converts a hexadecimal string to an integer.
	 * @param s Encoded string.
	 * @return Returns the value.
	 * @throws IllegalArgumentException Thrown when the string is invalid.
	 */
	public static int toInt(String s)
	{
		return DEFAULT.decodeToInt(s);
	}


	/**
	 * Converts a hexadecimal string to a long integer.
	 * @param s Encoded string.
	 * @return Returns the value.
	 * @throws IllegalArgumentException Thrown when the string is invalid.
	 */
	public static long toLong(String s)
	{
		return DEFAULT.decodeToLong(s);
	}


	/**
	 * Converts a hexadecimal string to a double.
	 * @param s Encoded string.
	 * @return Returns the value.
	 * @throws IllegalArgumentException Thrown when the string is invalid.
	 */
	public static double toDouble(String s)
	{
		return DEFAULT.decodeToDouble(s);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets if upper case letters are written.
	 * @return Returns {@code true} for upper case letters, {@code false} for lower case letters.
	 */
	public boolean isUpperCase()
	{
		return _upperCase;
	}


	/**
	 * Encodes a byte.
	 * @param value Byte.
	 * @return Returns two hexadecimal digits.
	 */
	public String encodeByte(byte value)
	{
		return encodeByte(value, true);
	}


	/**
	 * Encodes a byte.
	 * @param value Byte.
	 * @param pad Determines if the result is padded to two digits.
	 * @return Returns the hexadecimal digits.
	 */
	public String encodeByte(byte value, boolean pad)
	{
		String rval = Integer.toHexString(value & 0xFF);
		if(pad && (rval.length() < 2)) { rval = ("0" + rval); }

		return (_upperCase ? rval.toUpperCase() : rval);
	}


	/**
	 * Encodes a character.
	 * @param value Character.
	 * @return Returns two hexadecimal digits for characters up to 0xFF, otherwise four.
	 */
	public String encodeChar(char value)
	{
		return encodeChar(value, true);
	}


	/**
	 * Encodes a character.
	 * @param value Character.
	 * @param pad Determines if the result is padded to two digits (characters up to 0xFF) or four digits.
	 * @return Returns the hexadecimal digits.
	 */
	public String encodeChar(char value, boolean pad)
	{
		String rval = Integer.toHexString(value);
		if(pad)
		{
			int len = ((value > 0xFF) ? 4 : 2);
			if(rval.length() < len) { rval = ("0".repeat(len - rval.length()) + rval); }
		}

		return (_upperCase ? rval.toUpperCase() : rval);
	}


	/**
	 * Decodes a byte.
	 * @param s One or two hexadecimal digits.
	 * @return Returns the byte.
	 * @throws IllegalArgumentException Thrown when the string is not a valid byte.
	 */
	public byte decodeToByte(String s)
	{
		return (byte) _parse(s, 2, "byte");
	}


	/**
	 * Decodes a character.
	 * @param s One to four hexadecimal digits.
	 * @return Returns the character.
	 * @throws IllegalArgumentException Thrown when the string is not a valid character.
	 */
	public char decodeToChar(String s)
	{
		return (char) _parse(s, 4, "character");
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
		return _format.formatHex(value);
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public byte[] decodeToBytes(String s)
	{
		if((s.length() % 2) != 0) { throw new IllegalArgumentException("A hexadecimal string must have an even number of digits."); }
		return HexFormat.of().parseHex(s);
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public byte[] encode(byte[] data)
	{
		return encodeBytes(data).getBytes(getCharset());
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
