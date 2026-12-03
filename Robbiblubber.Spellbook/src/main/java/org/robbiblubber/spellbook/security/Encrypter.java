package org.robbiblubber.spellbook.security;

import org.robbiblubber.spellbook.encoding.Encoder;



/**
 * Classes that encrypt data implement this interface.
 * <p>As an {@link Encoder}, an encrypter encrypts data and writes it as text with its inner encoder, so it can be used wherever
 * an encoder is accepted, for example to store ddn files.</p>
 */
public interface Encrypter extends Encoder
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets the encoder that converts encrypted data to text.
	 * @return Returns the encoder.
	 */
	Encoder getEncoder();


	/**
	 * Encrypts data.
	 * @param data Data.
	 * @return Returns the encrypted data.
	 */
	byte[] encrypt(byte[] data);


	/**
	 * Decrypts data.
	 * @param data Encrypted data.
	 * @return Returns the decrypted data.
	 * @throws CryptographicException Thrown when the data is invalid or cannot be decrypted with this instance.
	 */
	byte[] decrypt(byte[] data);
}
