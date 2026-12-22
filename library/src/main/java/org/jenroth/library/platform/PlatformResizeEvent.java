package org.jenroth.library.platform;

import org.jenroth.library.geometry.Sizei;

public class PlatformResizeEvent extends PlatformWindowEvent {
    public Sizei size = new Sizei(); // New size of the window.
}
