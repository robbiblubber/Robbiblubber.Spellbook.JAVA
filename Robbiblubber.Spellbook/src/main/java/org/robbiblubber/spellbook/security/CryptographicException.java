package org.robbiblubber.spellbook.security;



/**
 * This exception is thrown when data cannot be decrypted: the data is invalid, has been modified, or the key or password is
 * wrong.
 * <p>It is an {@link IllegalArgumentException}, like all errors for invalid input of encoders.</p>
 */
public class CryptographicException extends IllegalArgumentException
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private constants                                                                                                //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Serial version.
	 */
	private static final long serialVersionUID = 1L;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a new instance of this class.
	 * @param message Message.
	 */
	public CryptographicException(String message)
	{
		super(message);
	}


	/**
	 * Creates a new instance of this class.
	 * @param message Message.
	 * @param cause Cause.
	 */
	public CryptographicException(String message, Throwable cause)
	{
		super(message, cause);
	}
}
