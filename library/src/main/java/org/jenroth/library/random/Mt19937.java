package org.jenroth.library.random;

/** The 32-bit Mersenne Twister, produces the same sequence as C++ {@code std::mt19937}. */
public final class Mt19937 {
    public static final int DEFAULT_SEED = 5489;

    private static final int N = 624;
    private static final int M = 397;
    private static final int MATRIX_A = 0x9908b0df;
    private static final int UPPER_MASK = 0x80000000;
    private static final int LOWER_MASK = 0x7fffffff;

    private final int[] _state = new int[N];
    private int _index;

    public Mt19937() {
        this(DEFAULT_SEED);
    }

    /** @param seed                         Seed, taken as an unsigned 32-bit value. */
    public Mt19937(int seed) {
        seed(seed);
    }

    private Mt19937(Mt19937 other) {
        System.arraycopy(other._state, 0, _state, 0, N);
        _index = other._index;
    }

    public void seed(int seed) {
        _state[0] = seed;
        for (int i = 1; i < N; i++)
            _state[i] = 1812433253 * (_state[i - 1] ^ (_state[i - 1] >>> 30)) + i;
        _index = N;
    }

    /** @return                             Next number in range {@code [0, 2^32)}. */
    public long next() {
        if (_index == N)
            twist();

        int y = _state[_index++];
        y ^= y >>> 11;
        y ^= (y << 7) & 0x9d2c5680;
        y ^= (y << 15) & 0xefc60000;
        y ^= y >>> 18;
        return Integer.toUnsignedLong(y);
    }

    public Mt19937 copy() {
        return new Mt19937(this);
    }

    private void twist() {
        for (int i = 0; i < N; i++) {
            int y = (_state[i] & UPPER_MASK) | (_state[(i + 1) % N] & LOWER_MASK);
            _state[i] = _state[(i + M) % N] ^ (y >>> 1) ^ ((y & 1) != 0 ? MATRIX_A : 0);
        }
        _index = 0;
    }
}
