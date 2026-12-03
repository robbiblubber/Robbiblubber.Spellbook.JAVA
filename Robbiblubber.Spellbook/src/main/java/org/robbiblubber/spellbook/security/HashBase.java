package org.robbiblubber.spellbook.security;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

import org.robbiblubber.spellbook.encoding.Encoder;
import org.robbiblubber.spellbook.encoding.Hex;
import org.robbiblubber.spellbook.encoding.PlainText;



/**
 * This class provides a base implementation for hash algorithms of the Java platform.
 */
public abstract class HashBase implements Hash
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private fields                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Algorithm name.
	 */
	private final String _algorithm;

	/**
	 * Encoder.
	 */
	private final Encoder _encoder;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a new instance of this class.
	 * @param algorithm Algorithm name for {@link MessageDigest}.
	 * @param encoder Encoder that converts hashes to strings; {@code null} for hexadecimal.
	 * @throws IllegalArgumentException Thrown when the encoder is {@link PlainText}, which cannot represent hashes, or the
	 *                                  algorithm is not available.
	 */
	protected HashBase(String algorithm, Encoder encoder)
	{
		if(encoder instanceof PlainText) { throw new IllegalArgumentException("Plain text cannot represent hashes."); }

		_algorithm = algorithm;
		_encoder = ((encoder == null) ? Hex.DEFAULT : encoder);
		_digest();
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// package static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Reads UTF-8 text without byte order mark.
	 * @param data Data.
	 * @return Returns the text.
	 */
	static String _readText(byte[] data)
	{
		String rval = new String(data, StandardCharsets.UTF_8);
		return (rval.startsWith("﻿") ? rval.substring(1) : rval);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private methods                                                                                                  //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a message digest.
	 * @return Returns the digest.
	 * @throws IllegalArgumentException Thrown when the algorithm is not available.
	 */
	private MessageDigest _digest()
	{
		try
		{
			return MessageDigest.getInstance(_algorithm);
		}
		catch(NoSuchAlgorithmException ex) { throw new IllegalArgumentException("Hash algorithm " + _algorithm + " is not available.", ex); }
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets the algorithm name.
	 * @return Returns the name, for example {@code SHA-256}.
	 */
	public String getAlgorithm()
	{
		return _algorithm;
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [interface] Hash                                                                                                 //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * {@inheritDoc}
	 */
	@Override
	public Encoder getEncoder()
	{
		return _encoder;
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public byte[] hash(byte[] data)
	{
		return _digest().digest(data);
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public byte[] hash(InputStream stream) throws IOException
	{
		MessageDigest md = _digest();
		DigestInputStream s = new DigestInputStream(stream, md);

		byte[] buf = new byte[65536];
		while(s.read(buf) >= 0) {}

		return md.digest();
	}
}
