package org.jenroth.library.serialization;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;

import org.jenroth.utility.string.Ascii;
import org.jenroth.utility.string.Transformations;

/**
 * Value to string table behind {@link EnumSerializer}. Values are C++ values widened to 64 bits.
 */
final class EnumSerializationTable {
    private record EnumString(long value, String string) {}

    private final CaseSensitivity caseSensitivity;
    private final Map<Long, String> stringByEnum = new HashMap<>();
    private final Map<String, Long> enumByString = new HashMap<>();
    private final List<EnumString> sortedEnumStrings = new ArrayList<>();

    EnumSerializationTable(CaseSensitivity caseSensitivity) {
        this.caseSensitivity = caseSensitivity;
    }

    void insert(long value, String name) {
        if (!stringByEnum.containsKey(value)) {
            sortedEnumStrings.add(new EnumString(value, name));
            stringByEnum.put(value, name);
        }

        String storedName = caseSensitivity == CaseSensitivity.CASE_INSENSITIVE ? Ascii.toLower(name) : name;

        assert !enumByString.containsKey(storedName) : "Duplicate enum string " + name;
        enumByString.put(storedName, value);
    }

    void polish() {
        sortedEnumStrings.sort(Comparator.comparing(EnumString::value, Long::compareUnsigned));
    }

    Optional<String> trySerialize(long value) {
        return Optional.ofNullable(stringByEnum.get(value));
    }

    OptionalLong tryDeserialize(String string) {
        Long result = enumByString.get(
                caseSensitivity == CaseSensitivity.CASE_INSENSITIVE ? Ascii.toLower(string) : string);
        return result == null ? OptionalLong.empty() : OptionalLong.of(result);
    }

    boolean isUsableWithFlags() {
        Long zero = enumByString.get("0");
        if (zero != null && zero != 0)
            return false;

        for (EnumString entry : sortedEnumStrings)
            if (entry.string.indexOf('|') >= 0 || entry.string.indexOf(' ') >= 0)
                return false;

        return true;
    }

    Optional<String> trySerializeFlags(long value) {
        // First check if it's a single value.
        String single = stringByEnum.get(value);
        if (single != null)
            return Optional.of(single);

        // Also check for zero. Note that if enum already has a named zero value, then it would've been handled by the
        // check above.
        if (value == 0)
            return Optional.of("0");

        // Then just go bit by bit.
        StringBuilder result = new StringBuilder();
        long accumulated = 0;
        for (EnumString entry : sortedEnumStrings) {
            long bit = entry.value;
            if ((value & bit) != bit || (accumulated & bit) == bit)
                continue; // Not in value, or already accumulated.

            accumulated |= bit;
            if (!result.isEmpty())
                result.append('|');
            result.append(entry.string);

            if (accumulated == value)
                break; // Exit early if we can.
        }

        return accumulated == value ? Optional.of(result.toString()) : Optional.empty();
    }

    OptionalLong tryDeserializeFlags(String string) {
        long result = 0;

        int pos = 0;
        do {
            int end = string.indexOf('|', pos);
            if (end < 0)
                end = string.length();

            String part = Transformations.trim(string.substring(pos, end));

            if (!part.equals("0")) {
                OptionalLong bit = tryDeserialize(part);
                if (bit.isEmpty())
                    return OptionalLong.empty();
                result |= bit.getAsLong();
            }

            pos = end + 1;
        } while (pos < string.length());

        return OptionalLong.of(result);
    }
}
