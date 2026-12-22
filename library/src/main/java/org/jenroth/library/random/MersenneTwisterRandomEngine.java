package org.jenroth.library.random;

public class MersenneTwisterRandomEngine extends RandomEngine {
    private Mt19937 _base = new Mt19937();

    /**
     * The top 24 bits of one engine output scaled by {@code 2^-24}, which is what
     * {@code std::uniform_real_distribution<float>(0, 1)} computes in the MSVC standard library.
     */
    @Override
    public float randomFloat() {
        return (_base.next() >>> 8) * 0x1p-24f;
    }

    @Override
    public int random(int hi) {
        assert hi > 0;

        return (int) ((_base.next() * hi) >>> 32);
    }

    @Override
    public int peek(int hi) {
        assert hi > 0;

        return (int) ((_base.copy().next() * hi) >>> 32);
    }

    @Override
    public void seed(int seed) {
        if (seed == 0) {
            _base = new Mt19937();
        } else {
            _base.seed(seed);
        }
    }
}
