package org.robbiblubber.spellbook.encoding;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.Charset;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;



/**
 * This class implements GZip compression combined with an encoder.
 * <p>Data is compressed and then encoded with the inner encoder. Strings are compressed and written with the inner encoder; with
 * {@link PlainText} as inner encoder, strings are written in Base64 because compressed data is not text. Data compressed by the
 * .NET Spellbook library can be decompressed and vice versa; the compressed bytes themselves may differ.</p>
 */
public final class GZip extends EncoderBase
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private fields                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Inner encoder.
	 */
	private final Encoder _encoder;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a new instance of this class that does not encode the compressed data.
	 */
	public GZip()
	{
		this(null);
	}


	/**
	 * Creates a new instance of this class.
	 * @param encoder Inner encoder; {@code null} for {@link PlainText}.
	 */
	public GZip(Encoder encoder)
	{
		_encoder = ((encoder == null) ? PlainText.DEFAULT : encoder);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private methods                                                                                                  //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets the encoder for strings.
	 * @return Returns the inner encoder, or Base64 if the inner encoder is plain text.
	 */
	private Encoder _getTextEncoder()
	{
		return ((_encoder instanceof PlainText) ? Base64.DEFAULT : _encoder);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public constants                                                                                                 //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Instance that encodes with Base64.
	 */
	public static final GZip BASE64 = new GZip(Base64.DEFAULT);

	/**
	 * Instance that encodes with Base62.
	 */
	public static final GZip BASE62 = new GZip(Base62.DEFAULT);

	/**
	 * Instance that encodes with inverted Base62.
	 */
	public static final GZip INVERTED_BASE62 = new GZip(InvertedBase62.DEFAULT);

	/**
	 * Instance that encodes with hexadecimal digits.
	 */
	public static final GZip HEX = new GZip(Hex.DEFAULT);

	/**
	 * Instance that does not encode the compressed data.
	 */
	public static final GZip PLAINTEXT = new GZip(PlainText.DEFAULT);



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public static methods                                                                                            //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Compresses data.
	 * @param data Data.
	 * @return Returns the compressed data.
	 */
	public static byte[] compress(byte[] data)
	{
		try
		{
			ByteArrayOutputStream rval = new ByteArrayOutputStream();
			try(GZIPOutputStream gz = new GZIPOutputStream(rval))
			{
				gz.write(data);
			}
			return rval.toByteArray();
		}
		catch(IOException ex) { throw new UncheckedIOException(ex); }
	}


	/**
	 * Decompresses data.
	 * @param data Compressed data.
	 * @return Returns the decompressed data.
	 * @throws IllegalArgumentException Thrown when the data is not valid GZip data.
	 */
	public static byte[] decompress(byte[] data)
	{
		try(GZIPInputStream gz = new GZIPInputStream(new ByteArrayInputStream(data)))
		{
			return gz.readAllBytes();
		}
		catch(IOException ex) { throw new IllegalArgumentException("Invalid GZip data.", ex); }
	}


	/**
	 * Compresses and encodes data.
	 * @param data Data.
	 * @param encoder Encoder; {@code null} for {@link PlainText}.
	 * @return Returns the encoded data.
	 */
	public static byte[] compress(byte[] data, Encoder encoder)
	{
		return new GZip(encoder).encode(data);
	}


	/**
	 * Decodes and decompresses data.
	 * @param data Encoded data.
	 * @param encoder Encoder; {@code null} for {@link PlainText}.
	 * @return Returns the decompressed data.
	 * @throws IllegalArgumentException Thrown when the data is invalid.
	 */
	public static byte[] decompress(byte[] data, Encoder encoder)
	{
		return new GZip(encoder).decode(data);
	}


	/**
	 * Compresses a string.
	 * @param s String.
	 * @return Returns the compressed string in Base64.
	 */
	public static String compress(String s)
	{
		return compress(s, null);
	}


	/**
	 * Compresses a string.
	 * @param s String.
	 * @param encoder Encoder; {@code null} for {@link PlainText}, which writes Base64.
	 * @return Returns the compressed string.
	 */
	public static String compress(String s, Encoder encoder)
	{
		return new GZip(encoder).encodeString(s);
	}


	/**
	 * Decompresses a string.
	 * @param s Compressed string in Base64.
	 * @return Returns the decompressed string.
	 * @throws IllegalArgumentException Thrown when the string is invalid.
	 */
	public static String decompress(String s)
	{
		return decompress(s, null);
	}


	/**
	 * Decompresses a string.
	 * @param s Compressed string.
	 * @param encoder Encoder; {@code null} for {@link PlainText}, which reads Base64.
	 * @return Returns the decompressed string.
	 * @throws IllegalArgumentException Thrown when the string is invalid.
	 */
	public static String decompress(String s, Encoder encoder)
	{
		return new GZip(encoder).decodeToString(s);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets the inner encoder.
	 * @return Returns the encoder.
	 */
	public Encoder getEncoder()
	{
		return _encoder;
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [interface] Encoder                                                                                              //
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
	public String encodeBytes(byte[] value)
	{
		return _getTextEncoder().encodeBytes(compress(value));
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public byte[] decodeToBytes(String s)
	{
		return decompress(_getTextEncoder().decodeToBytes(s));
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public byte[] encode(byte[] data)
	{
		return _encoder.encode(compress(data));
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public byte[] decode(byte[] data)
	{
		return decompress(_encoder.decode(data));
	}
}
