package org.jenroth.library.filesystem.dump;

import org.jenroth.utility.IntEnum;

public enum FileSystemDumpFlag implements IntEnum {
    FILE_SYSTEM_DUMP_WITH_CONTENTS(1);

    private final int _value;

    FileSystemDumpFlag(int value) {
        _value = value;
    }

    @Override
    public int value() {
        return _value;
    }

    public static FileSystemDumpFlag of(int value) {
        return IntEnum.of(FileSystemDumpFlag.class, value);
    }
}
