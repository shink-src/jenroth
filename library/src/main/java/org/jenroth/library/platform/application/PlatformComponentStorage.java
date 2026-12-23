package org.jenroth.library.platform.application;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jenroth.utility.OeException;

/**
 * Type-erased storage for components.
 *
 * <p>Note that the storage takes ownership of the inserted components, and they are removed & destroyed only when the
 * storage itself is destroyed. Destroying a component closes it if it is {@link AutoCloseable}.
 *
 * <p>While this class offers {@link #remove}, its usage is discouraged. The reason is that even though the storage
 * itself doesn't care about insertion order, the enclosing {@link PlatformApplication} maintains proxy and event filter
 * chains, for which insertion order matters. So inserting & removing components on the fly will likely result in hard to
 * debug problems with components ending up in the wrong place.
 */
public final class PlatformComponentStorage implements AutoCloseable {
    private record Data(Object component, Runnable cleanupRoutine, int index) {}

    private final Map<Class<?>, Data> dataByType = new HashMap<>();
    private int nextIndex = 0;

    public <T> T insert(Class<T> type, T component, Runnable cleanupRoutine) {
        assert component != null;
        assert !dataByType.containsKey(type);

        dataByType.put(type, new Data(component, cleanupRoutine, nextIndex++));
        return component;
    }

    /**
     * @param type                          Type the component was inserted as.
     * @return                              The removed component, which the caller now owns.
     */
    public <T> T remove(Class<T> type) {
        Data data = dataByType.get(type);
        assert data != null;

        data.cleanupRoutine.run();
        dataByType.remove(type);
        return type.cast(data.component);
    }

    public boolean contains(Class<?> type) {
        return dataByType.containsKey(type);
    }

    public <T> T require(Class<T> type) {
        Data data = dataByType.get(type);
        assert data != null;
        return type.cast(data.component);
    }

    public void clear() {
        // We need to clean up everything in reverse order to how it was added.
        List<Data> order = new ArrayList<>(dataByType.values());
        order.sort(Comparator.comparingInt(Data::index).reversed());

        // First call the cleanup routines in reverse order. These will call into PlatformApplicationAware.removeNotify.
        for (Data data : order)
            data.cleanupRoutine.run();

        // At this point components shouldn't be able to call into storage, so clear the externally observable state.
        dataByType.clear();

        // Then destroy every component that we own, also in reverse order.
        for (Data data : order)
            destroy(data.component);
    }

    @Override
    public void close() {
        clear();
    }

    private static void destroy(Object component) {
        if (component instanceof AutoCloseable closeable) {
            try {
                closeable.close();
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new OeException("Failed to destroy component {}: {}", component.getClass().getName(),
                        e.getMessage());
            }
        }
    }
}
