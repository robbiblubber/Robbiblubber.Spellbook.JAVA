package org.robbiblubber.spellbook.security;

import java.util.Arrays;



/**
 * This class implements the BLAKE2b hash function (RFC 7693) without key, as required by Argon2.
 */
final class _Blake2b
{
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private constants                                                                                                //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Initialization vector.
	 */
	private static final long[] _IV =
	{
		0x6a09e667f3bcc908L, 0xbb67ae8584caa73bL, 0x3c6ef372fe94f82bL, 0xa54ff53a5f1d36f1L,
		0x510e527fade682d1L, 0x9b05688c2b3e6c1fL, 0x1f83d9abfb41bd6bL, 0x5be0cd19137e2179L
	};

	/**
	 * Message word permutations.
	 */
	private static final byte[][] _SIGMA =
	{
		{  0,  1,  2,  3,  4,  5,  6,  7,  8,  9, 10, 11, 12, 13, 14, 15 },
		{ 14, 10,  4,  8,  9, 15, 13,  6,  1, 12,  0,  2, 11,  7,  5,  3 },
		{ 11,  8, 12,  0,  5,  2, 15, 13, 10, 14,  3,  6,  7,  1,  9,  4 },
		{  7,  9,  3,  1, 13, 12, 11, 14,  2,  6,  5, 10,  4,  0, 15,  8 },
		{  9,  0,  5,  7,  2,  4, 10, 15, 14,  1, 11, 12,  6,  8,  3, 13 },
		{  2, 12,  6, 10,  0, 11,  8,  3,  4, 13,  7,  5, 15, 14,  1,  9 },
		{ 12,  5,  1, 15, 14, 13,  4, 10,  0,  7,  6,  3,  9,  2,  8, 11 },
		{ 13, 11,  7, 14, 12,  1,  3,  9,  5,  0, 15,  4,  8,  6,  2, 10 },
		{  6, 15, 14,  9, 11,  3,  0,  8, 12,  2, 13,  7,  1,  4, 10,  5 },
		{ 10,  2,  8,  4,  7,  6,  1,  5, 15, 11,  9, 14,  3, 12, 13,  0 }
	};



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private fields                                                                                                   //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * State.
	 */
	private final long[] _h = new long[8];

	/**
	 * Input buffer.
	 */
	private final byte[] _buffer = new byte[128];

	/**
	 * Message words.
	 */
	private final long[] _m = new long[16];

	/**
	 * Working vector.
	 */
	private final long[] _v = new long[16];

	/**
	 * Output length in bytes.
	 */
	private final int _outputLength;

	/**
	 * Number of bytes in the buffer.
	 */
	private int _count;

	/**
	 * Number of bytes processed.
	 */
	private long _total;



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// constructors                                                                                                     //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Creates a new instance of this class.
	 * @param outputLength Output length in bytes; from 1 to 64.
	 */
	_Blake2b(int outputLength)
	{
		_outputLength = outputLength;
		System.arraycopy(_IV, 0, _h, 0, 8);
		_h[0] ^= (0x01010000L ^ outputLength);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// package static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Hashes data.
	 * @param outputLength Output length in bytes.
	 * @param data Data.
	 * @return Returns the hash.
	 */
	static byte[] _hash(int outputLength, byte[] data)
	{
		_Blake2b rval = new _Blake2b(outputLength);
		rval._update(data, 0, data.length);

		return rval._final();
	}


	/**
	 * Reads a little-endian 64-bit value.
	 * @param b Bytes.
	 * @param off Offset.
	 * @return Returns the value.
	 */
	static long _readLong(byte[] b, int off)
	{
		long rval = 0;
		for(int i = 7; i >= 0; i--) { rval = ((rval << 8) | (b[off + i] & 0xFFL)); }

		return rval;
	}


	/**
	 * Writes a little-endian 64-bit value.
	 * @param b Bytes.
	 * @param off Offset.
	 * @param v Value.
	 */
	static void _writeLong(byte[] b, int off, long v)
	{
		for(int i = 0; i < 8; i++) { b[off + i] = (byte) (v >>> (8 * i)); }
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private static methods                                                                                           //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Mixing function.
	 * @param v Working vector.
	 * @param a Index a.
	 * @param b Index b.
	 * @param c Index c.
	 * @param d Index d.
	 * @param x Message word x.
	 * @param y Message word y.
	 */
	private static void _g(long[] v, int a, int b, int c, int d, long x, long y)
	{
		v[a] = v[a] + v[b] + x;
		v[d] = Long.rotateRight(v[d] ^ v[a], 32);
		v[c] = v[c] + v[d];
		v[b] = Long.rotateRight(v[b] ^ v[c], 24);
		v[a] = v[a] + v[b] + y;
		v[d] = Long.rotateRight(v[d] ^ v[a], 16);
		v[c] = v[c] + v[d];
		v[b] = Long.rotateRight(v[b] ^ v[c], 63);
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// private methods                                                                                                  //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Compresses the buffer.
	 * @param last Determines if this is the last block.
	 */
	private void _compress(boolean last)
	{
		long[] m = _m;
		long[] v = _v;

		for(int i = 0; i < 16; i++) { m[i] = _readLong(_buffer, i * 8); }

		System.arraycopy(_h, 0, v, 0, 8);
		System.arraycopy(_IV, 0, v, 8, 8);
		v[12] ^= _total;
		if(last) { v[14] = ~v[14]; }

		for(int r = 0; r < 12; r++)
		{
			byte[] s = _SIGMA[r % 10];
			_g(v, 0, 4,  8, 12, m[s[0]],  m[s[1]]);
			_g(v, 1, 5,  9, 13, m[s[2]],  m[s[3]]);
			_g(v, 2, 6, 10, 14, m[s[4]],  m[s[5]]);
			_g(v, 3, 7, 11, 15, m[s[6]],  m[s[7]]);
			_g(v, 0, 5, 10, 15, m[s[8]],  m[s[9]]);
			_g(v, 1, 6, 11, 12, m[s[10]], m[s[11]]);
			_g(v, 2, 7,  8, 13, m[s[12]], m[s[13]]);
			_g(v, 3, 4,  9, 14, m[s[14]], m[s[15]]);
		}

		for(int i = 0; i < 8; i++) { _h[i] ^= (v[i] ^ v[i + 8]); }
	}



	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
	// package methods                                                                                                  //
	//////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

	/**
	 * Adds data to the hash.
	 * @param data Data.
	 * @param off Offset.
	 * @param len Length.
	 */
	void _update(byte[] data, int off, int len)
	{
		while(len > 0)
		{
			if(_count == 128)
			{
				_total += 128;
				_compress(false);
				_count = 0;
			}

			int n = Math.min(128 - _count, len);
			System.arraycopy(data, off, _buffer, _count, n);
			_count += n;
			off += n;
			len -= n;
		}
	}


	/**
	 * Finishes the hash.
	 * @return Returns the hash.
	 */
	byte[] _final()
	{
		_total += _count;
		Arrays.fill(_buffer, _count, 128, (byte) 0);
		_compress(true);

		byte[] h = new byte[64];
		for(int i = 0; i < 8; i++) { _writeLong(h, i * 8, _h[i]); }

		return Arrays.copyOf(h, _outputLength);
	}
}
