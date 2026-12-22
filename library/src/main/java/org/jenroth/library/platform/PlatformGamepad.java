package org.jenroth.library.platform;

public interface PlatformGamepad {
    // TODO(captainurist): add rumble methods here!

    /**
     * @return                              Model of this gamepad.
     */
    String model();

    /**
     * @return                              Serial number of this gamepad.
     */
    String serial();
}
