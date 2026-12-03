package org.robbiblubber.spellbook.security;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.robbiblubber.spellbook.encoding.Base62;
import org.robbiblubber.spellbook.encoding.Base64;
import org.robbiblubber.spellbook.encoding.Encoder;
import org.robbiblubber.spellbook.encoding.Hex;
import org.robbiblubber.spellbook.encoding.InvertedBase62;



/**
 * This class implements the SHA-384 hash algorithm.
 * <p>Hashes are too fast for storing passwords; use {@link Pbkdf2} or {@link Argon2} for passwords.</p>
 */
public final class SHA384 extends HashBase
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a new instance of this class that writes hexadecimal hashes.
	 */
	public SHA384()
	{
		this(null);
	}


	/**
	 * Creates a new instance of this class.
	 * @param encoder Encoder that converts hashes to strings; {@code null} for hexadecimal.
	 * @throws IllegalArgumentException Thrown when the encoder is {@link org.robbiblubber.spellbook.encoding.PlainText}.
	 */
	public SHA384(Encoder encoder)
	{
		super("SHA-384", encoder);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public constants                                                                                                 //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Instance using Base64 encoding.
	 */
	public static final SHA384 BASE64 = new SHA384(Base64.DEFAULT);

	/**
	 * Instance using Base62 encoding.
	 */
	public static final SHA384 BASE62 = new SHA384(Base62.DEFAULT);

	/**
	 * Instance using inverted Base62 encoding.
	 */
	public static final SHA384 INVERTED_BASE62 = new SHA384(InvertedBase62.DEFAULT);

	/**
	 * Instance using hexadecimal encoding.
	 */
	public static final SHA384 HEX = new SHA384(Hex.DEFAULT);



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public static methods                                                                                            //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Hashes a string.
	 * @param value String.
	 * @return Returns the hexadecimal hash.
	 */
	public static String getHash(String value)
	{
		return HEX.hashString(value);
	}


	/**
	 * Hashes a string.
	 * @param value String.
	 * @param encoder Encoder; {@code null} for hexadecimal.
	 * @return Returns the hash.
	 */
	public static String getHash(String value, Encoder encoder)
	{
		return new SHA384(encoder).hashString(value);
	}


	/**
	 * Hashes bytes.
	 * @param value Bytes.
	 * @return Returns the hexadecimal hash.
	 */
	public static String getHash(byte[] value)
	{
		return HEX.hashBytes(value);
	}


	/**
	 * Hashes bytes.
	 * @param value Bytes.
	 * @param encoder Encoder; {@code null} for hexadecimal.
	 * @return Returns the hash.
	 */
	public static String getHash(byte[] value, Encoder encoder)
	{
		return new SHA384(encoder).hashBytes(value);
	}


	/**
	 * Hashes the contents of a file.
	 * @param file File.
	 * @return Returns the hexadecimal hash.
	 * @throws IOException Thrown when the file cannot be read.
	 */
	public static String getFileHash(Path file) throws IOException
	{
		return getFileHash(file, false, null);
	}


	/**
	 * Hashes a file.
	 * @param file File.
	 * @param withUnixBreaks Determines if the file is read as UTF-8 text with line breaks converted to LF before hashing, so
	 *                       that the hash does not depend on the platform. If {@code false}, the file contents are hashed as
	 *                       they are.
	 * @return Returns the hexadecimal hash.
	 * @throws IOException Thrown when the file cannot be read.
	 */
	public static String getFileHash(Path file, boolean withUnixBreaks) throws IOException
	{
		return getFileHash(file, withUnixBreaks, null);
	}


	/**
	 * Hashes a file.
	 * @param file File.
	 * @param withUnixBreaks Determines if the file is read as UTF-8 text with line breaks converted to LF before hashing.
	 * @param encoder Encoder; {@code null} for hexadecimal.
	 * @return Returns the hash.
	 * @throws IOException Thrown when the file cannot be read.
	 */
	public static String getFileHash(Path file, boolean withUnixBreaks, Encoder encoder) throws IOException
	{
		SHA384 h = new SHA384(encoder);
		if(!withUnixBreaks) { return h.hashFile(file); }

		return h.hashString(HashBase._readText(Files.readAllBytes(file)).replace("\r\n", "\n"));
	}
}
