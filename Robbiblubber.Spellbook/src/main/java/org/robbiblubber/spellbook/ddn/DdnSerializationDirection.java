package org.robbiblubber.spellbook.ddn;



/**
 * This enumeration defines serialization directions.
 */
public enum DdnSerializationDirection
{
	/**
	 * The member is deserialized only.
	 */
	INBOUND,

	/**
	 * The member is serialized only.
	 */
	OUTBOUND,

	/**
	 * The member is serialized and deserialized.
	 */
	BIDIRECTIONAL;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// package methods                                                                                                  //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets if the direction includes deserialization.
	 * @return Returns {@code true} if members are deserialized, otherwise {@code false}.
	 */
	boolean _isInbound()
	{
		return (this != OUTBOUND);
	}


	/**
	 * Gets if the direction includes serialization.
	 * @return Returns {@code true} if members are serialized, otherwise {@code false}.
	 */
	boolean _isOutbound()
	{
		return (this != INBOUND);
	}
}
