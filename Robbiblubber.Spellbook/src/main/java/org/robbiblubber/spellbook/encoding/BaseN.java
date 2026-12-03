package org.robbiblubber.spellbook.encoding;

import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;



/**
 * This class implements an encoder for an arbitrary base.
 * <p>The data is interpreted as a big-endian number and written as digits of the base. Leading zero bytes are written as
 * leading zero digits (the first character of the alphabet), so that they survive a round trip. Numbers
 * ({@link #encodeInt(int)}, {@link #encodeLong(long)}, {@link #encodeDouble(double)}) are written without leading zero digits.
 * The output is identical to the .NET Spellbook library.</p>
 */
public class BaseN extends EncoderBase
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private fields                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Alphabet.
	 */
	private final String _alphabet;

	/**
	 * Base.
	 */
	private final int _base;

	/**
	 * Digit values by character; -1 for characters that are not digits.
	 */
	private final short[] _digits;

	/**
	 * Number of digits that are processed at once.
	 */
	private final int _chunkDigits;

	/**
	 * Base to the power of the number of chunk digits.
	 */
	private final long _chunkBase;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a new instance of this class with the default alphabet.
	 * @param base Base; from 2 to 92.
	 * @throws IllegalArgumentException Thrown when the base is out of range.
	 */
	public BaseN(int base)
	{
		this(base, null, null);
	}


	/**
	 * Creates a new instance of this class.
	 * @param base Base; from 2 to 256.
	 * @param alphabet Alphabet; the first characters are used as digits. {@code null} for the default alphabet.
	 * @throws IllegalArgumentException Thrown when the base is out of range or the alphabet is too short or contains duplicate
	 *                                  characters.
	 */
	public BaseN(int base, String alphabet)
	{
		this(base, alphabet, null);
	}


	/**
	 * Creates a new instance of this class.
	 * @param base Base; from 2 to 256.
	 * @param alphabet Alphabet; the first characters are used as digits. {@code null} for the default alphabet.
	 * @param charset Character set that converts between strings and bytes; {@code null} for UTF-8.
	 * @throws IllegalArgumentException Thrown when the base is out of range or the alphabet is too short or contains duplicate
	 *                                  characters.
	 */
	public BaseN(int base, String alphabet, Charset charset)
	{
		super(charset);

		if(alphabet == null) { alphabet = DEFAULT_ALPHABET; }
		if((base < 2) || (base > 256)) { throw new IllegalArgumentException("The base must be between 2 and 256."); }
		if(alphabet.length() < base) { throw new IllegalArgumentException("The alphabet must contain at least " + base + " characters."); }

		_base = base;
		_alphabet = alphabet.substring(0, base);

		int max = 0;
		for(int i = 0; i < _alphabet.length(); i++) { max = Math.max(max, _alphabet.charAt(i)); }

		_digits = new short[max + 1];
		Arrays.fill(_digits, (short) -1);
		for(int i = 0; i < _alphabet.length(); i++)
		{
			if(_digits[_alphabet.charAt(i)] >= 0) { throw new IllegalArgumentException("The alphabet contains duplicate characters."); }
			_digits[_alphabet.charAt(i)] = (short) i;
		}

		long chunk = 1;
		int n = 0;
		while((chunk * base) <= 0xFFFFFFFFL)
		{
			chunk *= base;
			n++;
		}
		_chunkBase = chunk;
		_chunkDigits = n;
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Converts a number to little-endian bytes.
	 * @param value Value.
	 * @param len Number of bytes.
	 * @return Returns the bytes.
	 */
	private static byte[] _bytes(long value, int len)
	{
		ByteBuffer rval = ByteBuffer.allocate(len).order(ByteOrder.LITTLE_ENDIAN);
		if(len == 4) { rval.putInt((int) value); } else { rval.putLong(value); }

		return rval.array();
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private methods                                                                                                  //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets the value of a digit character.
	 * @param c Character.
	 * @param pos Position in the string.
	 * @return Returns the digit value.
	 * @throws IllegalArgumentException Thrown when the character is not a digit.
	 */
	private int _getDigit(char c, int pos)
	{
		int rval = ((c < _digits.length) ? _digits[c] : -1);
		if(rval < 0) { throw new IllegalArgumentException("Invalid character '" + c + "' at position " + pos + "."); }

		return rval;
	}


	/**
	 * Gets the powers of the chunk base used for divide-and-conquer conversion.
	 * @param level Highest level required.
	 * @return Returns the powers; the power at index i is the chunk base to the power of 2^i.
	 */
	private List<BigInteger> _getPowers(int level)
	{
		List<BigInteger> rval = new ArrayList<>();
		rval.add(BigInteger.valueOf(_chunkBase));

		while(rval.size() <= level) { rval.add(rval.getLast().multiply(rval.getLast())); }
		return rval;
	}


	/**
	 * Writes the digits of a number.
	 * @param value Value; less than the power one level above.
	 * @param level Level; -1 for a value below the chunk base.
	 * @param pad Determines if the digits are padded to the full length of the level.
	 * @param powers Powers of the chunk base.
	 * @param rval String builder that receives the digits.
	 */
	private void _writeDigits(BigInteger value, int level, boolean pad, List<BigInteger> powers, StringBuilder rval)
	{
		if(level < 0)
		{
			long v = value.longValue();
			char[] digits = new char[_chunkDigits];
			int n = 0;

			while((n < _chunkDigits) && (pad || (v > 0)))
			{
				digits[_chunkDigits - 1 - n++] = _alphabet.charAt((int) (v % _base));
				v /= _base;
			}

			rval.append(digits, _chunkDigits - n, n);
			return;
		}

		BigInteger[] qr = value.divideAndRemainder(powers.get(level));
		if(pad || (qr[0].signum() != 0))
		{
			_writeDigits(qr[0], level - 1, pad, powers, rval);
			pad = true;
		}
		_writeDigits(qr[1], level - 1, pad, powers, rval);
	}


	/**
	 * Converts bytes to digits.
	 * @param data Data, interpreted as a big-endian number.
	 * @param zeros Determines if leading zero bytes are written as zero digits. If {@code false}, a value of zero is written as
	 *              a single zero digit.
	 * @return Returns the digit string.
	 */
	private String _toDigits(byte[] data, boolean zeros)
	{
		int lead = 0;
		while((lead < data.length) && (data[lead] == 0)) { lead++; }

		String zero = String.valueOf(_alphabet.charAt(0));
		if(lead == data.length)
		{
			if(zeros) { return zero.repeat(lead); }
			return ((lead == 0) ? "" : zero);
		}

		BigInteger value = new BigInteger(1, Arrays.copyOfRange(data, lead, data.length));
		StringBuilder rval = new StringBuilder(lead + (int) Math.ceil((data.length - lead) * 8 / (Math.log(_base) / Math.log(2))) + 1);
		if(zeros) { rval.append(zero.repeat(lead)); }

		int level = -1;
		long bits = value.bitLength();
		double chunkBits = (Math.log(_chunkBase) / Math.log(2));
		while((chunkBits * (1L << (level + 1))) < bits) { level++; }

		List<BigInteger> powers = _getPowers(Math.max(level, 0));
		while((level >= 0) && (value.compareTo(powers.get(level)) < 0)) { level--; }

		_writeDigits(value, level, false, powers, rval);
		return rval.toString();
	}


	/**
	 * Converts digits to bytes.
	 * @param s Digit string.
	 * @return Returns the big-endian bytes; each leading zero digit becomes a leading zero byte.
	 * @throws IllegalArgumentException Thrown when the string contains characters that are not digits.
	 */
	private byte[] _fromDigits(String s)
	{
		int lead = 0;
		while((lead < s.length()) && (_getDigit(s.charAt(lead), lead) == 0)) { lead++; }

		if(lead == s.length()) { return new byte[lead]; }

		List<BigInteger> parts = new ArrayList<>(((s.length() - lead) / _chunkDigits) + 1);
		for(int end = s.length(); end > lead; end -= _chunkDigits)
		{
			int start = Math.max(lead, end - _chunkDigits);
			long chunk = 0;
			for(int i = start; i < end; i++) { chunk = (chunk * _base) + _getDigit(s.charAt(i), i); }
			parts.add(BigInteger.valueOf(chunk));
		}

		BigInteger factor = BigInteger.valueOf(_chunkBase);
		while(parts.size() > 1)
		{
			List<BigInteger> next = new ArrayList<>((parts.size() + 1) / 2);
			for(int i = 0; i < parts.size(); i += 2)
			{
				next.add(((i + 1) < parts.size()) ? parts.get(i + 1).multiply(factor).add(parts.get(i)) : parts.get(i));
			}

			parts = next;
			if(parts.size() > 1) { factor = factor.multiply(factor); }
		}

		byte[] value = parts.getFirst().toByteArray();
		int skip = (((value.length > 1) && (value[0] == 0)) ? 1 : 0);

		byte[] rval = new byte[lead + value.length - skip];
		System.arraycopy(value, skip, rval, lead, value.length - skip);

		return rval;
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public constants                                                                                                 //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Default alphabet; it contains 92 characters.
	 */
	public static final String DEFAULT_ALPHABET = " !#$%&()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_abcdefghijklmnopqrstuvwxyz{|}~";



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets the base.
	 * @return Returns the base.
	 */
	public int getBase()
	{
		return _base;
	}


	/**
	 * Gets the alphabet.
	 * @return Returns the alphabet; the character at index i stands for the digit i.
	 */
	public String getAlphabet()
	{
		return _alphabet;
	}


	/**
	 * Converts bytes to an encoded string as a number.
	 * <p>Leading zero bytes are lost, so the bytes cannot be restored exactly. This is how earlier versions encoded all data;
	 * hashes use it to stay compatible.</p>
	 * @param value Bytes, interpreted as a big-endian number.
	 * @return Returns the encoded string without leading zero digits; a value of zero is written as a single zero digit.
	 */
	public String encodeNumber(byte[] value)
	{
		return _toDigits(value, false);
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
		return _toDigits(value, true);
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public String encodeInt(int value)
	{
		return _toDigits(_bytes(value, 4), false);
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public String encodeLong(long value)
	{
		return _toDigits(_bytes(value, 8), false);
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public String encodeDouble(double value)
	{
		return _toDigits(_bytes(Double.doubleToRawLongBits(value), 8), false);
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public byte[] decodeToBytes(String s)
	{
		return _fromDigits(s);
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
