package org.jenroth.library.lod;

public final class LodInfo {
    public LodVersion version = LodVersion.LOD_VERSION_MM6;
    public String description = "";
    public String rootName = "";

    public LodInfo copy() {
        LodInfo result = new LodInfo();
        result.version = version;
        result.description = description;
        result.rootName = rootName;
        return result;
    }
}
