package org.robbiblubber.spellbook.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Objects;
import java.util.stream.IntStream;

import org.robbiblubber.spellbook.encoding.Base64;



/**
 * This class hashes passwords with Argon2 (RFC 9106, version 1.3).
 * <p>Hashes are written in the PHC string format {@code $argon2id$v=19$m=19456,t=2,p=1$salt$hash} with Base64 salt and hash, as
 * used by the reference implementation and most other libraries. The default parameters follow the OWASP recommendations:
 * Argon2id with 19 MiB memory, 2 iterations, 1 lane, a 16 byte salt and a 32 byte hash. Passwords are converted to bytes
 * with UTF-8.</p>
 */
public final class Argon2 implements PasswordHasher
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private constants                                                                                                //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Argon2 version.
	 */
	private static final int _VERSION = 0x13;

	/**
	 * Number of 64-bit words in a block.
	 */
	private static final int _BLOCK_WORDS = 128;

	/**
	 * Number of slices in a lane.
	 */
	private static final int _SYNC_POINTS = 4;

	/**
	 * Word indexes of the rows and columns the permutation is applied to.
	 */
	private static final int[][] _ROUNDS = _getRounds();



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static fields                                                                                            //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Random number generator.
	 */
	private static final SecureRandom _random = new SecureRandom();



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private fields                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Argon2 variant.
	 */
	private final Argon2Type _type;

	/**
	 * Memory size in KiB.
	 */
	private final int _memory;

	/**
	 * Number of iterations.
	 */
	private final int _iterations;

	/**
	 * Degree of parallelism.
	 */
	private final int _parallelism;

	/**
	 * Salt size in bytes.
	 */
	private final int _saltSize;

	/**
	 * Hash size in bytes.
	 */
	private final int _hashSize;

	/**
	 * Secret key.
	 */
	private final byte[] _secret;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a new instance of this class with default parameters.
	 */
	public Argon2()
	{
		this(Argon2Type.ARGON2ID, 19456, 2, 1, 16, 32, null);
	}


	/**
	 * Creates a new instance of this class.
	 * @param type Argon2 variant.
	 * @param memory Memory size in KiB; at least 8 times the parallelism, at most {@link #MAX_MEMORY}.
	 * @param iterations Number of iterations; at least 1.
	 * @param parallelism Degree of parallelism (lanes); from 1 to 255.
	 * @throws IllegalArgumentException Thrown when a parameter is invalid.
	 */
	public Argon2(Argon2Type type, int memory, int iterations, int parallelism)
	{
		this(type, memory, iterations, parallelism, 16, 32, null);
	}


	/**
	 * Creates a new instance of this class.
	 * @param type Argon2 variant.
	 * @param memory Memory size in KiB; at least 8 times the parallelism, at most {@link #MAX_MEMORY}.
	 * @param iterations Number of iterations; at least 1.
	 * @param parallelism Degree of parallelism (lanes); from 1 to 255.
	 * @param saltSize Salt size in bytes; at least 8.
	 * @param hashSize Hash size in bytes; at least 16.
	 * @param secret Secret key (pepper) or {@code null}; it is not stored in the hash, so hashes with a secret can only be
	 *               verified with the same secret.
	 * @throws IllegalArgumentException Thrown when a parameter is invalid.
	 */
	public Argon2(Argon2Type type, int memory, int iterations, int parallelism, int saltSize, int hashSize, byte[] secret)
	{
		_validate(type, memory, iterations, parallelism, hashSize);
		if(saltSize < 8) { throw new IllegalArgumentException("The salt must have at least 8 bytes."); }
		if(hashSize < 16) { throw new IllegalArgumentException("The hash must have at least 16 bytes."); }

		_type = type;
		_memory = memory;
		_iterations = iterations;
		_parallelism = parallelism;
		_saltSize = saltSize;
		_hashSize = hashSize;
		_secret = ((secret == null) ? new byte[0] : secret.clone());
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Validates parameters.
	 * @param type Argon2 variant.
	 * @param memory Memory size in KiB.
	 * @param iterations Number of iterations.
	 * @param parallelism Degree of parallelism.
	 * @param hashSize Hash size in bytes.
	 * @throws IllegalArgumentException Thrown when a parameter is invalid.
	 */
	private static void _validate(Argon2Type type, int memory, int iterations, int parallelism, int hashSize)
	{
		if(type == null) { throw new IllegalArgumentException("Unknown Argon2 variant."); }
		if((parallelism < 1) || (parallelism > 255)) { throw new IllegalArgumentException("The parallelism must be between 1 and 255."); }
		if((memory < (8 * parallelism)) || (memory > MAX_MEMORY))
		{
			throw new IllegalArgumentException("The memory must be between " + (8 * parallelism) + " and " + MAX_MEMORY + " KiB.");
		}
		if(iterations < 1) { throw new IllegalArgumentException("The number of iterations must be at least 1."); }
		if(hashSize < 4) { throw new IllegalArgumentException("The hash must have at least 4 bytes."); }
	}


	/**
	 * Gets the word indexes of the rows and columns.
	 * @return Returns the indexes.
	 */
	private static int[][] _getRounds()
	{
		int[][] rval = new int[16][16];
		for(int i = 0; i < 8; i++)
		{
			for(int k = 0; k < 16; k++) { rval[i][k] = ((16 * i) + k); }
			for(int k = 0; k < 8; k++)
			{
				rval[i + 8][2 * k] = ((2 * i) + (16 * k));
				rval[i + 8][(2 * k) + 1] = ((2 * i) + (16 * k) + 1);
			}
		}

		return rval;
	}


	/**
	 * Adds a 32-bit little-endian value to a hash.
	 * @param hash Hash.
	 * @param value Value.
	 */
	private static void _addInt(_Blake2b hash, int value)
	{
		hash._update(_intBytes(value), 0, 4);
	}


	/**
	 * Converts a 32-bit value to little-endian bytes.
	 * @param value Value.
	 * @return Returns the bytes.
	 */
	private static byte[] _intBytes(int value)
	{
		return new byte[] { (byte) value, (byte) (value >>> 8), (byte) (value >>> 16), (byte) (value >>> 24) };
	}


	/**
	 * Adds length-prefixed data to a hash.
	 * @param hash Hash.
	 * @param data Data.
	 */
	private static void _addData(_Blake2b hash, byte[] data)
	{
		_addInt(hash, data.length);
		hash._update(data, 0, data.length);
	}


	/**
	 * Variable-length hash function H'.
	 * @param length Output length in bytes.
	 * @param data Data.
	 * @return Returns the hash.
	 */
	private static byte[] _hashLong(int length, byte[] data)
	{
		_Blake2b hash = new _Blake2b(Math.min(length, 64));
		_addInt(hash, length);
		hash._update(data, 0, data.length);
		byte[] v = hash._final();

		if(length <= 64) { return v; }

		byte[] rval = new byte[length];
		System.arraycopy(v, 0, rval, 0, 32);
		int pos = 32;

		while((length - pos) > 64)
		{
			v = _Blake2b._hash(64, v);
			System.arraycopy(v, 0, rval, pos, 32);
			pos += 32;
		}

		byte[] last = _Blake2b._hash(length - pos, v);
		System.arraycopy(last, 0, rval, pos, last.length);

		return rval;
	}


	/**
	 * Mixing function with multiplication.
	 * @param r Words.
	 * @param a Index a.
	 * @param b Index b.
	 * @param c Index c.
	 * @param d Index d.
	 */
	private static void _gb(long[] r, int a, int b, int c, int d)
	{
		r[a] = r[a] + r[b] + (2 * (r[a] & 0xFFFFFFFFL) * (r[b] & 0xFFFFFFFFL));
		r[d] = Long.rotateRight(r[d] ^ r[a], 32);
		r[c] = r[c] + r[d] + (2 * (r[c] & 0xFFFFFFFFL) * (r[d] & 0xFFFFFFFFL));
		r[b] = Long.rotateRight(r[b] ^ r[c], 24);
		r[a] = r[a] + r[b] + (2 * (r[a] & 0xFFFFFFFFL) * (r[b] & 0xFFFFFFFFL));
		r[d] = Long.rotateRight(r[d] ^ r[a], 16);
		r[c] = r[c] + r[d] + (2 * (r[c] & 0xFFFFFFFFL) * (r[d] & 0xFFFFFFFFL));
		r[b] = Long.rotateRight(r[b] ^ r[c], 63);
	}


	/**
	 * Applies the permutation to 16 words of a block.
	 * @param r Words.
	 * @param x Word indexes.
	 */
	private static void _p(long[] r, int[] x)
	{
		_gb(r, x[0], x[4], x[8],  x[12]);
		_gb(r, x[1], x[5], x[9],  x[13]);
		_gb(r, x[2], x[6], x[10], x[14]);
		_gb(r, x[3], x[7], x[11], x[15]);
		_gb(r, x[0], x[5], x[10], x[15]);
		_gb(r, x[1], x[6], x[11], x[12]);
		_gb(r, x[2], x[7], x[8],  x[13]);
		_gb(r, x[3], x[4], x[9],  x[14]);
	}


	/**
	 * Compression function G; computes a new block from the previous block and a reference block.
	 * @param mem Memory with the previous block.
	 * @param prev Offset of the previous block.
	 * @param refMem Memory with the reference block.
	 * @param ref Offset of the reference block.
	 * @param nextMem Memory with the new block.
	 * @param next Offset of the new block.
	 * @param xor Determines if the result is combined with the existing block.
	 * @param r Work buffer.
	 * @param tmp Work buffer.
	 */
	private static void _fillBlock(long[] mem, int prev, long[] refMem, int ref, long[] nextMem, int next, boolean xor, long[] r, long[] tmp)
	{
		for(int i = 0; i < _BLOCK_WORDS; i++) { r[i] = (mem[prev + i] ^ refMem[ref + i]); }

		if(xor)
		{
			for(int i = 0; i < _BLOCK_WORDS; i++) { tmp[i] = (r[i] ^ nextMem[next + i]); }
		}
		else { System.arraycopy(r, 0, tmp, 0, _BLOCK_WORDS); }

		for(int[] i: _ROUNDS) { _p(r, i); }
		for(int i = 0; i < _BLOCK_WORDS; i++) { nextMem[next + i] = (tmp[i] ^ r[i]); }
	}


	/**
	 * Computes the reference block index within a lane.
	 * @param pass Pass.
	 * @param slice Slice.
	 * @param index Block index within the segment.
	 * @param rand Pseudo-random value (lower 32 bits).
	 * @param sameLane Determines if the reference lane is the current lane.
	 * @param segmentLength Segment length.
	 * @param laneLength Lane length.
	 * @return Returns the block index.
	 */
	private static int _indexAlpha(int pass, int slice, int index, long rand, boolean sameLane, int segmentLength, int laneLength)
	{
		long area;
		if(pass == 0)
		{
			if(slice == 0)
			{
				area = (index - 1);
			}
			else if(sameLane)
			{
				area = ((slice * segmentLength) + index - 1);
			}
			else { area = ((slice * segmentLength) + ((index == 0) ? -1 : 0)); }
		}
		else if(sameLane)
		{
			area = (laneLength - segmentLength + index - 1);
		}
		else { area = (laneLength - segmentLength + ((index == 0) ? -1 : 0)); }

		long rel = ((rand * rand) >>> 32);
		rel = (area - 1 - ((area * rel) >>> 32));

		long start = (((pass == 0) || (slice == (_SYNC_POINTS - 1))) ? 0 : ((slice + 1) * (long) segmentLength));
		return (int) Long.remainderUnsigned(start + rel, laneLength);
	}


	/**
	 * Fills a segment.
	 * @param memory Memory.
	 * @param type Argon2 variant.
	 * @param iterations Number of iterations.
	 * @param lanes Number of lanes.
	 * @param segmentLength Segment length.
	 * @param pass Pass.
	 * @param lane Lane.
	 * @param slice Slice.
	 */
	private static void _fillSegment(long[] memory, Argon2Type type, int iterations, int lanes, int segmentLength, int pass, int lane, int slice)
	{
		int laneLength = (segmentLength * _SYNC_POINTS);
		long[] r = new long[_BLOCK_WORDS];
		long[] tmp = new long[_BLOCK_WORDS];
		boolean independent = ((type == Argon2Type.ARGON2I) || ((type == Argon2Type.ARGON2ID) && (pass == 0) && (slice < (_SYNC_POINTS / 2))));

		long[] zero = null, input = null, address = null;
		if(independent)
		{
			zero = new long[_BLOCK_WORDS];
			input = new long[_BLOCK_WORDS];
			address = new long[_BLOCK_WORDS];
			input[0] = pass;
			input[1] = lane;
			input[2] = slice;
			input[3] = ((long) laneLength * lanes);
			input[4] = iterations;
			input[5] = type.ordinal();
		}

		int start = 0;
		if((pass == 0) && (slice == 0))
		{
			start = 2;
			if(independent) { _nextAddresses(zero, input, address, r, tmp); }
		}

		int curr = ((lane * laneLength) + (slice * segmentLength) + start);
		int prev = (((curr % laneLength) == 0) ? (curr + laneLength - 1) : (curr - 1));

		for(int i = start; i < segmentLength; i++, curr++, prev++)
		{
			if((curr % laneLength) == 1) { prev = (curr - 1); }

			long rand;
			if(independent)
			{
				if((i % _BLOCK_WORDS) == 0) { _nextAddresses(zero, input, address, r, tmp); }
				rand = address[i % _BLOCK_WORDS];
			}
			else { rand = memory[prev * _BLOCK_WORDS]; }

			int refLane = (((pass == 0) && (slice == 0)) ? lane : (int) Long.remainderUnsigned(rand >>> 32, lanes));
			int refIndex = _indexAlpha(pass, slice, i, (rand & 0xFFFFFFFFL), (refLane == lane), segmentLength, laneLength);

			_fillBlock(memory, prev * _BLOCK_WORDS, memory, ((refLane * laneLength) + refIndex) * _BLOCK_WORDS, memory, curr * _BLOCK_WORDS,
					   (pass > 0), r, tmp);
		}
	}


	/**
	 * Computes the next block of addresses for data-independent addressing.
	 * @param zero Zero block.
	 * @param input Input block; the counter is incremented.
	 * @param address Address block.
	 * @param r Work buffer.
	 * @param tmp Work buffer.
	 */
	private static void _nextAddresses(long[] zero, long[] input, long[] address, long[] r, long[] tmp)
	{
		input[6]++;
		_fillBlock(zero, 0, input, 0, address, 0, false, r, tmp);
		_fillBlock(zero, 0, address, 0, address, 0, false, r, tmp);
	}


	/**
	 * Computes an Argon2 hash.
	 * @param type Argon2 variant.
	 * @param password Password.
	 * @param salt Salt.
	 * @param secret Secret.
	 * @param associatedData Associated data.
	 * @param memory Memory size in KiB.
	 * @param iterations Number of iterations.
	 * @param parallelism Degree of parallelism.
	 * @param hashSize Hash size in bytes.
	 * @return Returns the hash.
	 */
	private static byte[] _compute(Argon2Type type, byte[] password, byte[] salt, byte[] secret, byte[] associatedData, int memory, int iterations,
								   int parallelism, int hashSize)
	{
		_Blake2b h = new _Blake2b(64);
		_addInt(h, parallelism);
		_addInt(h, hashSize);
		_addInt(h, memory);
		_addInt(h, iterations);
		_addInt(h, _VERSION);
		_addInt(h, type.ordinal());
		_addData(h, password);
		_addData(h, salt);
		_addData(h, secret);
		_addData(h, associatedData);

		byte[] seed = Arrays.copyOf(h._final(), 72);

		int lanes = parallelism;
		int segmentLength = (memory / (lanes * _SYNC_POINTS));
		int laneLength = (segmentLength * _SYNC_POINTS);
		long[] mem = new long[lanes * laneLength * _BLOCK_WORDS];

		try
		{
			for(int l = 0; l < lanes; l++)
			{
				System.arraycopy(_intBytes(l), 0, seed, 68, 4);
				for(int k = 0; k < 2; k++)
				{
					System.arraycopy(_intBytes(k), 0, seed, 64, 4);
					byte[] block = _hashLong(1024, seed);

					int offset = (((l * laneLength) + k) * _BLOCK_WORDS);
					for(int i = 0; i < _BLOCK_WORDS; i++) { mem[offset + i] = _Blake2b._readLong(block, i * 8); }
					Arrays.fill(block, (byte) 0);
				}
			}

			for(int pass = 0; pass < iterations; pass++)
			{
				for(int slice = 0; slice < _SYNC_POINTS; slice++)
				{
					int p = pass, s = slice;
					if(lanes == 1)
					{
						_fillSegment(mem, type, iterations, lanes, segmentLength, p, 0, s);
					}
					else { IntStream.range(0, lanes).parallel().forEach(m -> _fillSegment(mem, type, iterations, lanes, segmentLength, p, m, s)); }
				}
			}

			byte[] fin = new byte[1024];
			for(int i = 0; i < _BLOCK_WORDS; i++)
			{
				long v = 0;
				for(int l = 0; l < lanes; l++) { v ^= mem[(((l * laneLength) + laneLength - 1) * _BLOCK_WORDS) + i]; }
				_Blake2b._writeLong(fin, i * 8, v);
			}

			byte[] rval = _hashLong(hashSize, fin);
			Arrays.fill(fin, (byte) 0);

			return rval;
		}
		finally
		{
			Arrays.fill(mem, 0L);
			Arrays.fill(seed, (byte) 0);
		}
	}


	/**
	 * Parses a password hash.
	 * @param hash Password hash.
	 * @return Returns the parsed hash, or {@code null} if the hash is invalid.
	 */
	private static _Parsed _parse(String hash)
	{
		String[] parts = hash.split("\\$", -1);
		if((parts.length != 6) || (!parts[0].isEmpty()) || (!parts[2].equals("v=19"))) { return null; }

		Argon2Type type = switch(parts[1])
		{
			case "argon2d" -> Argon2Type.ARGON2D;
			case "argon2i" -> Argon2Type.ARGON2I;
			case "argon2id" -> Argon2Type.ARGON2ID;
			default -> null;
		};
		if(type == null) { return null; }

		String[] p = parts[3].split(",", -1);
		if(p.length != 3) { return null; }

		int memory = _parseInt(p[0], "m="), iterations = _parseInt(p[1], "t="), parallelism = _parseInt(p[2], "p=");

		byte[] salt, key;
		try
		{
			salt = Base64.toBytes(parts[4]);
			key = Base64.toBytes(parts[5]);
		}
		catch(IllegalArgumentException ex) { return null; }

		if((parallelism < 1) || (parallelism > 255) || (memory < (8 * parallelism)) || (memory > MAX_MEMORY) || (iterations < 1) ||
		   (salt.length < 8) || (key.length < 4)) { return null; }

		return new _Parsed(type, memory, iterations, parallelism, salt, key);
	}


	/**
	 * Parses a parameter.
	 * @param s Parameter text.
	 * @param prefix Prefix.
	 * @return Returns the value, or -1 if the parameter is invalid.
	 */
	private static int _parseInt(String s, String prefix)
	{
		if((!s.startsWith(prefix)) || (!s.substring(prefix.length()).matches("[0-9]{1,9}"))) { return -1; }
		return Integer.parseInt(s.substring(prefix.length()));
	}


	/**
	 * Gets the PHC name of a variant.
	 * @param type Variant.
	 * @return Returns the name.
	 */
	private static String _getName(Argon2Type type)
	{
		return switch(type)
		{
			case ARGON2D -> "argon2d";
			case ARGON2I -> "argon2i";
			case ARGON2ID -> "argon2id";
		};
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public constants                                                                                                 //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Maximum memory size in KiB (4 GiB).
	 */
	public static final int MAX_MEMORY = 4 * 1024 * 1024;

	/**
	 * Instance with default parameters.
	 */
	public static final Argon2 DEFAULT = new Argon2();



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public static methods                                                                                            //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Derives a key from a password.
	 * @param type Argon2 variant.
	 * @param password Password.
	 * @param salt Salt; at least 8 bytes.
	 * @param memory Memory size in KiB.
	 * @param iterations Number of iterations.
	 * @param parallelism Degree of parallelism.
	 * @param hashSize Key size in bytes; at least 4.
	 * @return Returns the key.
	 * @throws IllegalArgumentException Thrown when a parameter is invalid.
	 */
	public static byte[] deriveKey(Argon2Type type, byte[] password, byte[] salt, int memory, int iterations, int parallelism, int hashSize)
	{
		return deriveKey(type, password, salt, memory, iterations, parallelism, hashSize, null, null);
	}


	/**
	 * Derives a key from a password.
	 * @param type Argon2 variant.
	 * @param password Password.
	 * @param salt Salt; at least 8 bytes.
	 * @param memory Memory size in KiB.
	 * @param iterations Number of iterations.
	 * @param parallelism Degree of parallelism.
	 * @param hashSize Key size in bytes; at least 4.
	 * @param secret Secret key, or {@code null}.
	 * @param associatedData Associated data, or {@code null}.
	 * @return Returns the key.
	 * @throws IllegalArgumentException Thrown when a parameter is invalid.
	 */
	public static byte[] deriveKey(Argon2Type type, byte[] password, byte[] salt, int memory, int iterations, int parallelism, int hashSize,
								   byte[] secret, byte[] associatedData)
	{
		_validate(type, memory, iterations, parallelism, hashSize);
		Objects.requireNonNull(password, "password");
		if(salt.length < 8) { throw new IllegalArgumentException("The salt must have at least 8 bytes."); }

		return _compute(type, password, salt, ((secret == null) ? new byte[0] : secret), ((associatedData == null) ? new byte[0] : associatedData),
						memory, iterations, parallelism, hashSize);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// public methods                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Gets the Argon2 variant.
	 * @return Returns the variant.
	 */
	public Argon2Type getType()
	{
		return _type;
	}


	/**
	 * Gets the memory size.
	 * @return Returns the memory size in KiB.
	 */
	public int getMemory()
	{
		return _memory;
	}


	/**
	 * Gets the number of iterations.
	 * @return Returns the number of iterations.
	 */
	public int getIterations()
	{
		return _iterations;
	}


	/**
	 * Gets the degree of parallelism.
	 * @return Returns the number of lanes.
	 */
	public int getParallelism()
	{
		return _parallelism;
	}


	/**
	 * Gets the salt size.
	 * @return Returns the salt size in bytes.
	 */
	public int getSaltSize()
	{
		return _saltSize;
	}


	/**
	 * Gets the hash size.
	 * @return Returns the hash size in bytes.
	 */
	public int getHashSize()
	{
		return _hashSize;
	}


	/**
	 * Derives a key from a password with the parameters and secret of this instance.
	 * @param password Password.
	 * @param salt Salt; at least 8 bytes.
	 * @return Returns the key with the hash size of this instance.
	 * @throws IllegalArgumentException Thrown when the salt is too short.
	 */
	public byte[] deriveKey(byte[] password, byte[] salt)
	{
		return deriveKey(password, salt, null);
	}


	/**
	 * Derives a key from a password with the parameters and secret of this instance.
	 * @param password Password.
	 * @param salt Salt; at least 8 bytes.
	 * @param associatedData Associated data, or {@code null}.
	 * @return Returns the key with the hash size of this instance.
	 * @throws IllegalArgumentException Thrown when the salt is too short.
	 */
	public byte[] deriveKey(byte[] password, byte[] salt, byte[] associatedData)
	{
		if(salt.length < 8) { throw new IllegalArgumentException("The salt must have at least 8 bytes."); }
		return _compute(_type, password, salt, _secret, ((associatedData == null) ? new byte[0] : associatedData), _memory, _iterations, _parallelism, _hashSize);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [interface] PasswordHasher                                                                                       //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * {@inheritDoc}
	 */
	@Override
	public String hash(String password)
	{
		byte[] pw = password.getBytes(StandardCharsets.UTF_8);
		byte[] salt = new byte[_saltSize];
		_random.nextBytes(salt);

		try
		{
			byte[] key = _compute(_type, pw, salt, _secret, new byte[0], _memory, _iterations, _parallelism, _hashSize);
			return ("$" + _getName(_type) + "$v=19$m=" + _memory + ",t=" + _iterations + ",p=" + _parallelism + "$" + Base64.fromBytes(salt) + "$" +
					Base64.fromBytes(key));
		}
		finally { Arrays.fill(pw, (byte) 0); }
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public boolean verify(String password, String hash)
	{
		_Parsed p = _parse(hash);
		if(p == null) { return false; }

		byte[] pw = password.getBytes(StandardCharsets.UTF_8);
		try
		{
			return MessageDigest.isEqual(_compute(p.type(), pw, p.salt(), _secret, new byte[0], p.memory(), p.iterations(), p.parallelism(), p.key().length), p.key());
		}
		finally { Arrays.fill(pw, (byte) 0); }
	}


	/**
	 * {@inheritDoc}
	 */
	@Override
	public boolean needsRehash(String hash)
	{
		_Parsed p = _parse(hash);
		if(p == null) { return true; }

		return ((p.type() != _type) || (p.memory() < _memory) || (p.iterations() < _iterations) || (p.parallelism() != _parallelism) ||
				(p.salt().length < _saltSize) || (p.key().length < _hashSize));
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// [class] _Parsed                                                                                                  //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * This record holds a parsed password hash.
	 * @param type Variant.
	 * @param memory Memory size in KiB.
	 * @param iterations Number of iterations.
	 * @param parallelism Degree of parallelism.
	 * @param salt Salt.
	 * @param key Key.
	 */
	private record _Parsed(Argon2Type type, int memory, int iterations, int parallelism, byte[] salt, byte[] key)
	{}
}
