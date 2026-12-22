package org.jenroth.library.buildinfo;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import org.jenroth.utility.OeException;

public final class BuildInfo {
    private static final Properties PROPERTIES = load(); // Filled in by the Maven build.

    private BuildInfo() {}

    /**
     * @return                              Abbreviated hash of the commit that was built, empty if unknown.
     */
    public static String gitRevision() {
        return PROPERTIES.getProperty("revision", "");
    }

    /**
     * @return                              Build time as an ISO 8601 UTC timestamp, empty if unknown.
     */
    public static String buildTime() {
        return PROPERTIES.getProperty("time", "");
    }

    private static Properties load() {
        Properties result = new Properties();
        try (InputStream stream = BuildInfo.class.getResourceAsStream("buildinfo.properties")) {
            if (stream != null)
                result.load(stream);
        } catch (IOException e) {
            throw new OeException(e, "Could not read build info");
        }
        return result;
    }
}
