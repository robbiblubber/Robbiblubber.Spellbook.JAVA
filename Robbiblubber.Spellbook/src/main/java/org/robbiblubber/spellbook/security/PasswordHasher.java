package org.robbiblubber.spellbook.security;



/**
 * Classes that hash passwords for storage implement this interface.
 * <p>Password hashes contain the algorithm, its parameters and a random salt, so they can be verified later even if the
 * default parameters change.</p>
 */
public interface PasswordHasher
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Hashes a password.
	 * @param password Password.
	 * @return Returns the password hash.
	 */
	String hash(String password);


	/**
	 * Returns if a password matches a password hash.
	 * @param password Password.
	 * @param hash Password hash.
	 * @return Returns {@code true} if the password matches, {@code false} if it does not or the hash has not been created by
	 *         this algorithm.
	 */
	boolean verify(String password, String hash);


	/**
	 * Returns if a password hash should be replaced by a new hash.
	 * <p>Check this after a successful {@link #verify(String, String)} and store a new hash of the password.</p>
	 * @param hash Password hash.
	 * @return Returns {@code true} if the hash is weaker than the current parameters or invalid, otherwise {@code false}.
	 */
	boolean needsRehash(String hash);
}
