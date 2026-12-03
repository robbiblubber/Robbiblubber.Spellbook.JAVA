package org.robbiblubber.spellbook.encoding;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Path;



/**
 * This class implements Base62 encoding with lower case letters before upper case letters.
 */
public final class InvertedBase62 extends BaseN
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a new instance of this class.
	 */
	public InvertedBase62()
	{
		super(62, ALPHABET);
	}


	/**
	 * Creates a new instance of this class.
	 * @param charset Character set that converts between strings and bytes.
	 */
	public InvertedBase62(Charset charset)
	{
		super(62, ALPHABET, charset);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public constants                                                                                                 //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Inverted Base62 alphabet.
	 */
	public static final String ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";

	/**
	 * Default instance.
	 */
	public static final InvertedBase62 DEFAULT = new InvertedBase62();



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public static methods                                                                                            //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Converts bytes to an inverted Base62 string.
	 * @param value Bytes.
	 * @return Returns the encoded string.
	 */
	public static String fromBytes(byte[] value)
	{
		return DEFAULT.encodeBytes(value);
	}


	/**
	 * Converts a string to an inverted Base62 string.
	 * @param value String.
	 * @return Returns the encoded string.
	 */
	public static String fromString(String value)
	{
		return DEFAULT.encodeString(value);
	}


	/**
	 * Converts an integer to an inverted Base62 string.
	 * @param value Value.
	 * @return Returns the encoded string.
	 */
	public static String fromInt(int value)
	{
		return DEFAULT.encodeInt(value);
	}


	/**
	 * Converts a long integer to an inverted Base62 string.
	 * @param value Value.
	 * @return Returns the encoded string.
	 */
	public static String fromLong(long value)
	{
		return DEFAULT.encodeLong(value);
	}


	/**
	 * Converts a double to an inverted Base62 string.
	 * @param value Value.
	 * @return Returns the encoded string.
	 */
	public static String fromDouble(double value)
	{
		return DEFAULT.encodeDouble(value);
	}


	/**
	 * Reads a file into an inverted Base62 string.
	 * @param file File.
	 * @return Returns the encoded string.
	 * @throws IOException Thrown when the file cannot be read.
	 */
	public static String fromFile(Path file) throws IOException
	{
		return DEFAULT.encodeFile(file);
	}


	/**
	 * Converts an inverted Base62 string to bytes.
	 * @param s Encoded string.
	 * @return Returns the decoded bytes.
	 * @throws IllegalArgumentException Thrown when the string is invalid.
	 */
	public static byte[] toBytes(String s)
	{
		return DEFAULT.decodeToBytes(s);
	}


	/**
	 * Converts an inverted Base62 string to a string.
	 * @param s Encoded string.
	 * @return Returns the decoded string.
	 * @throws IllegalArgumentException Thrown when the string is invalid.
	 */
	public static String decode(String s)
	{
		return DEFAULT.decodeToString(s);
	}


	/**
	 * Converts an inverted Base62 string to an integer.
	 * @param s Encoded string.
	 * @return Returns the value.
	 * @throws IllegalArgumentException Thrown when the string is invalid.
	 */
	public static int toInt(String s)
	{
		return DEFAULT.decodeToInt(s);
	}


	/**
	 * Converts an inverted Base62 string to a long integer.
	 * @param s Encoded string.
	 * @return Returns the value.
	 * @throws IllegalArgumentException Thrown when the string is invalid.
	 */
	public static long toLong(String s)
	{
		return DEFAULT.decodeToLong(s);
	}


	/**
	 * Converts an inverted Base62 string to a double.
	 * @param s Encoded string.
	 * @return Returns the value.
	 * @throws IllegalArgumentException Thrown when the string is invalid.
	 */
	public static double toDouble(String s)
	{
		return DEFAULT.decodeToDouble(s);
	}
}
