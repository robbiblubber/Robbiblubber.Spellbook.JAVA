package org.robbiblubber.spellbook.security;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;

import org.robbiblubber.spellbook.encoding.BaseN;
import org.robbiblubber.spellbook.encoding.Encoder;



/**
 * Classes that provide hash algorithms implement this interface.
 * <p>Implementations only need to provide {@link #getEncoder()} and {@link #hash(byte[])}; the other methods have default
 * implementations. Classes usually derive from {@link HashBase}. Numbers are hashed as little-endian bytes and BaseN encoders
 * write hashes as numbers without leading zero digits, as in the .NET Spellbook library.</p>
 */
public interface Hash
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a little-endian byte buffer.
	 * @param len Length.
	 * @return Returns the buffer.
	 */
	private static ByteBuffer _buffer(int len)
	{
		return ByteBuffer.allocate(len).order(ByteOrder.LITTLE_ENDIAN);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private methods                                                                                                  //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Encodes a hash.
	 * @param hash Hash.
	 * @return Returns the encoded hash.
	 */
	private String _encode(byte[] hash)
	{
		Encoder enc = getEncoder();
		return ((enc instanceof BaseN n) ? n.encodeNumber(hash) : enc.encodeBytes(hash));
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets the encoder that converts hashes to strings.
	 * @return Returns the encoder.
	 */
	Encoder getEncoder();


	/**
	 * Hashes bytes.
	 * @param data Data.
	 * @return Returns the hash.
	 */
	byte[] hash(byte[] data);


	/**
	 * Hashes the contents of a stream.
	 * @param stream Stream; read to the end and not closed.
	 * @return Returns the hash.
	 * @throws IOException Thrown when the stream cannot be read.
	 */
	default byte[] hash(InputStream stream) throws IOException
	{
		return hash(stream.readAllBytes());
	}


	/**
	 * Hashes bytes.
	 * @param value Bytes.
	 * @return Returns the encoded hash.
	 */
	default String hashBytes(byte[] value)
	{
		return _encode(hash(value));
	}


	/**
	 * Hashes a string.
	 * @param value String; converted with the character set of the encoder.
	 * @return Returns the encoded hash.
	 */
	default String hashString(String value)
	{
		return _encode(hash(value.getBytes(getEncoder().getCharset())));
	}


	/**
	 * Hashes an integer.
	 * @param value Value.
	 * @return Returns the encoded hash.
	 */
	default String hashInt(int value)
	{
		return _encode(hash(_buffer(4).putInt(value).array()));
	}


	/**
	 * Hashes a long integer.
	 * @param value Value.
	 * @return Returns the encoded hash.
	 */
	default String hashLong(long value)
	{
		return _encode(hash(_buffer(8).putLong(value).array()));
	}


	/**
	 * Hashes a double.
	 * @param value Value.
	 * @return Returns the encoded hash.
	 */
	default String hashDouble(double value)
	{
		return _encode(hash(_buffer(8).putDouble(value).array()));
	}


	/**
	 * Hashes the contents of a stream.
	 * @param stream Stream; read to the end and not closed.
	 * @return Returns the encoded hash.
	 * @throws IOException Thrown when the stream cannot be read.
	 */
	default String hashStream(InputStream stream) throws IOException
	{
		return _encode(hash(stream));
	}


	/**
	 * Hashes the contents of a file.
	 * @param file File.
	 * @return Returns the encoded hash.
	 * @throws IOException Thrown when the file cannot be read.
	 */
	default String hashFile(Path file) throws IOException
	{
		try(InputStream s = Files.newInputStream(file))
		{
			return hashStream(s);
		}
	}


	/**
	 * Returns if a string has a hash.
	 * <p>The comparison takes the same time for all strings of the same length, so it does not reveal how much of a hash
	 * matches.</p>
	 * @param value String.
	 * @param hash Encoded hash.
	 * @return Returns {@code true} if the hash of the string equals the hash, otherwise {@code false}.
	 */
	default boolean verify(String value, String hash)
	{
		return MessageDigest.isEqual(hashString(value).getBytes(StandardCharsets.UTF_8), hash.getBytes(StandardCharsets.UTF_8));
	}
}
