package org.robbiblubber.spellbook.ddn;



/**
 * This exception is thrown when an object cannot be serialized or deserialized.
 */
public class DdnSerializeException extends RuntimeException
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private constants                                                                                                //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Serialization version.
	 */
	private static final long serialVersionUID = 1L;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a new instance of this class.
	 * @param message Message.
	 */
	public DdnSerializeException(String message)
	{
		super(message);
	}


	/**
	 * Creates a new instance of this class.
	 * @param message Message.
	 * @param cause Cause.
	 */
	public DdnSerializeException(String message, Throwable cause)
	{
		super(message, cause);
	}
}
