package org.robbiblubber.spellbook.security;



/**
 * This enumeration defines the Argon2 variants.
 * <p>The ordinal is the type value used by the algorithm (RFC 9106), so the order must not change.</p>
 */
public enum Argon2Type
{
	/**
	 * Argon2d; uses data-dependent memory access. Resistant against GPU attacks, but vulnerable to side channels.
	 */
	ARGON2D,

	/**
	 * Argon2i; uses data-independent memory access. Resistant against side channels.
	 */
	ARGON2I,

	/**
	 * Argon2id; combines both. This is the recommended variant for password hashing.
	 */
	ARGON2ID
}
