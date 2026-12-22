package org.jenroth.library.preprocessor.tcpp;

import java.util.ArrayList;
import java.util.List;

/**
 * A single macro definition's description.
 */
public class TMacroDesc {
    public String mName = "";
    public final List<String> mArgsNames = new ArrayList<>();
    public final List<TToken> mValue = new ArrayList<>();
    public boolean mVariadic = false;

    public TMacroDesc() {}

    public TMacroDesc(String name) {
        mName = name;
    }

    public TMacroDesc(TMacroDesc other) {
        mName = other.mName;
        mArgsNames.addAll(other.mArgsNames);
        mValue.addAll(other.mValue);
        mVariadic = other.mVariadic;
    }
}
