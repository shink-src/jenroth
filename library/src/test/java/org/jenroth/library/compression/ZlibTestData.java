package org.jenroth.library.compression;

import org.jenroth.library.random.Mt19937;

final class ZlibTestData {
    static byte[] zlibTestData() {
        Mt19937 rng = new Mt19937(0);
        byte[] result = new byte[100000];
        for (int i = 0; i < result.length; i++)
            result[i] = (byte) (i < 50000 ? (long) i * i % 251 : rng.next()); // Compressible, then random.
        return result;
    }

    private ZlibTestData() {}
}
