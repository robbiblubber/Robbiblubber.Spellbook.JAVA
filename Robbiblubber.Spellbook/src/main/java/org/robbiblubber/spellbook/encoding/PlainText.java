package org.robbiblubber.spellbook.encoding;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Objects;



/**
 * This class implements an encoder that does not change text.
 * <p>Strings are returned as they are, numbers are written as decimal text. Bytes are converted with the character set, so
 * binary data that is not valid text does not survive a round trip.</p>
 */
public final class PlainText implements Encoder
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private fields                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Character set.
	 */
	private final Charset _charset;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a new instance of this class with UTF-8 as character set.
	 */
	public PlainText()
	{
		this(StandardCharsets.UTF_8);
	}


	/**
	 * Creates a new instance of this class.
	 * @param charset Character set.
	 */
	public PlainText(Charset charset)
	{
		_charset = Objects.requireNonNull(charset, "charset");
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public constants                                                                                                 //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Default instance.
	 */
	public static final PlainText DEFAULT = new PlainText();



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [interface] Encoder                                                                                              //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * {@inheritDoc}
	 */
	@Override
	public Charset getCharset()
	{
		return _charset;
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public byte[] encode(byte[] data)
	{
		return data;
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public byte[] decode(byte[] data)
	{
		return data;
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public String encodeString(String value)
	{
		return value;
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public String encodeInt(int value)
	{
		return Integer.toString(value);
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public String encodeLong(long value)
	{
		return Long.toString(value);
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public String encodeDouble(double value)
	{
		return Double.toString(value);
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public String decodeToString(String s)
	{
		return s;
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public int decodeToInt(String s)
	{
		try
		{
			return Integer.parseInt(s.strip());
		}
		catch(NumberFormatException ex) { throw new IllegalArgumentException("Invalid integer \"" + s + "\".", ex); }
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public long decodeToLong(String s)
	{
		try
		{
			return Long.parseLong(s.strip());
		}
		catch(NumberFormatException ex) { throw new IllegalArgumentException("Invalid integer \"" + s + "\".", ex); }
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public double decodeToDouble(String s)
	{
		try
		{
			return Double.parseDouble(s.strip());
		}
		catch(NumberFormatException ex) { throw new IllegalArgumentException("Invalid number \"" + s + "\".", ex); }
	}
}
