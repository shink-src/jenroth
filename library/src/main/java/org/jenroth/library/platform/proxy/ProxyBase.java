package org.jenroth.library.platform.proxy;

/**
 * The link from a platform proxy to the object it proxies. The {@code Proxy*} interfaces hand out one of these, and
 * implement the platform methods on top of it.
 *
 * <p>Note that it's perfectly OK for a proxy to point to a null base, and in this case {@link #base} will return
 * {@code null}, but {@link #nonNullBase} will assert, and thus you cannot really call any methods on such a proxy.
 *
 * @param <T>                               Platform interface to proxy, e.g. a {@code PlatformWindow}.
 */
public final class ProxyBase<T> {
    private T base;

    public ProxyBase() {
        this(null);
    }

    public ProxyBase(T base) {
        this.base = base;
    }

    public T base() {
        return base;
    }

    public void setBase(T base) {
        this.base = base;
    }

    public T nonNullBase() {
        assert base != null;
        return base;
    }
}
