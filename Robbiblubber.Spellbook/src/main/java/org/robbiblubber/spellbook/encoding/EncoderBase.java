package org.robbiblubber.spellbook.encoding;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;



/**
 * This class provides a base implementation for encoders.
 */
public abstract class EncoderBase implements Encoder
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
	protected EncoderBase()
	{
		this(null);
	}


	/**
	 * Creates a new instance of this class.
	 * @param charset Character set; {@code null} for UTF-8.
	 */
	protected EncoderBase(Charset charset)
	{
		_charset = ((charset == null) ? StandardCharsets.UTF_8 : charset);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Reads a file into an encoded string.
	 * @param file File.
	 * @return Returns the encoded file contents.
	 * @throws IOException Thrown when the file cannot be read.
	 */
	public String encodeFile(Path file) throws IOException
	{
		return encodeBytes(Files.readAllBytes(file));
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
		return _charset;
	}
}
