package org.robbiblubber.spellbook.encoding;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.Charset;



/**
 * Classes that provide encoding and decoding implement this interface.
 * <p>Implementations only need to provide {@link #getCharset()}, {@link #encode(byte[])} and {@link #decode(byte[])}; the other
 * methods have default implementations. The character set converts strings to bytes before encoding and the encoded bytes to
 * the encoded string. Numbers are converted to bytes in little-endian order, as in the .NET Spellbook library, so encoded
 * values can be exchanged.</p>
 * <p>Invalid input throws an {@link IllegalArgumentException}.</p>
 */
public interface Encoder
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Fits decoded data into an array of a fixed length.
	 * @param data Data.
	 * @param len Length.
	 * @return Returns the data, cut at leading zero bytes or padded with leading zero bytes.
	 * @throws IllegalArgumentException Thrown when the data is longer than the array.
	 */
	private static byte[] _fit(byte[] data, int len)
	{
		int extra = (data.length - len);
		for(int i = 0; i < extra; i++)
		{
			if(data[i] != 0) { throw new IllegalArgumentException("The decoded value is longer than " + len + " bytes."); }
		}

		if(extra == 0) { return data; }

		byte[] rval = new byte[len];
		if(extra > 0)
		{
			System.arraycopy(data, extra, rval, 0, len);
		}
		else { System.arraycopy(data, 0, rval, -extra, data.length); }

		return rval;
	}


	/**
	 * Creates a little-endian byte buffer.
	 * @param len Length.
	 * @return Returns the buffer.
	 */
	private static ByteBuffer _buffer(int len)
	{
		return ByteBuffer.allocate(len).order(ByteOrder.LITTLE_ENDIAN);
	}


	/**
	 * Wraps bytes in a little-endian byte buffer.
	 * @param data Data.
	 * @return Returns the buffer.
	 */
	private static ByteBuffer _wrap(byte[] data)
	{
		return ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets the character set that converts between strings and bytes.
	 * @return Returns the character set.
	 */
	Charset getCharset();


	/**
	 * Encodes a byte array.
	 * @param data Data.
	 * @return Returns the encoded data.
	 */
	byte[] encode(byte[] data);


	/**
	 * Decodes a byte array.
	 * @param data Encoded data.
	 * @return Returns the decoded data.
	 * @throws IllegalArgumentException Thrown when the data is invalid.
	 */
	byte[] decode(byte[] data);


	/**
	 * Converts bytes to an encoded string.
	 * @param value Bytes.
	 * @return Returns the encoded string.
	 */
	default String encodeBytes(byte[] value)
	{
		return new String(encode(value), getCharset());
	}


	/**
	 * Converts a string to an encoded string.
	 * @param value String.
	 * @return Returns the encoded string.
	 */
	default String encodeString(String value)
	{
		return encodeBytes(value.getBytes(getCharset()));
	}


	/**
	 * Converts an integer to an encoded string.
	 * @param value Value.
	 * @return Returns the encoded string.
	 */
	default String encodeInt(int value)
	{
		return encodeBytes(_buffer(4).putInt(value).array());
	}


	/**
	 * Converts a long integer to an encoded string.
	 * @param value Value.
	 * @return Returns the encoded string.
	 */
	default String encodeLong(long value)
	{
		return encodeBytes(_buffer(8).putLong(value).array());
	}


	/**
	 * Converts a double to an encoded string.
	 * @param value Value.
	 * @return Returns the encoded string.
	 */
	default String encodeDouble(double value)
	{
		return encodeBytes(_buffer(8).putDouble(value).array());
	}


	/**
	 * Converts an encoded string to a byte array.
	 * @param s Encoded string.
	 * @return Returns the bytes.
	 * @throws IllegalArgumentException Thrown when the string is invalid.
	 */
	default byte[] decodeToBytes(String s)
	{
		return decode(s.getBytes(getCharset()));
	}


	/**
	 * Converts an encoded string to a byte array of a fixed length.
	 * @param s Encoded string.
	 * @param len Length.
	 * @return Returns the bytes; shorter data is padded with leading zero bytes.
	 * @throws IllegalArgumentException Thrown when the string is invalid or the decoded data is longer than the array.
	 */
	default byte[] decodeToBytes(String s, int len)
	{
		return _fit(decodeToBytes(s), len);
	}


	/**
	 * Converts an encoded string to a string.
	 * @param s Encoded string.
	 * @return Returns the decoded string.
	 * @throws IllegalArgumentException Thrown when the string is invalid.
	 */
	default String decodeToString(String s)
	{
		return new String(decodeToBytes(s), getCharset());
	}


	/**
	 * Converts an encoded string to an integer.
	 * @param s Encoded string.
	 * @return Returns the value.
	 * @throws IllegalArgumentException Thrown when the string is invalid.
	 */
	default int decodeToInt(String s)
	{
		return _wrap(decodeToBytes(s, 4)).getInt();
	}


	/**
	 * Converts an encoded string to a long integer.
	 * @param s Encoded string.
	 * @return Returns the value.
	 * @throws IllegalArgumentException Thrown when the string is invalid.
	 */
	default long decodeToLong(String s)
	{
		return _wrap(decodeToBytes(s, 8)).getLong();
	}


	/**
	 * Converts an encoded string to a double.
	 * @param s Encoded string.
	 * @return Returns the value.
	 * @throws IllegalArgumentException Thrown when the string is invalid.
	 */
	default double decodeToDouble(String s)
	{
		return _wrap(decodeToBytes(s, 8)).getDouble();
	}
}
