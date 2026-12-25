package ca.openosp.openo.test.security;

import ca.openosp.openo.utility.MiscUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.InvalidClassException;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Checks the allow-list filter used by {@link MiscUtils#deserialize(byte[])}, which reads lab
 * test values received from other clinics through the CAISI Integrator.
 *
 * @since 2026-12-25
 */
@DisplayName("MiscUtils safe deserialization")
@Tag("unit")
@Tag("fast")
@Tag("security")
class SafeDeserializationTest {

    @Test
    @DisplayName("should round-trip the lab test value map when it holds only JDK value types")
    void shouldRoundTripLabValues_whenOnlyJdkValueTypesUsed() throws Exception {
        Hashtable<String, Serializable> value = new Hashtable<>();
        value.put("testName", "HbA1c");
        value.put("result", "6.1");
        value.put("collDateDate", new Date(0L));
        ArrayList<Map<String, Serializable>> values = new ArrayList<>();
        values.add(value);
        HashMap<String, ArrayList<Map<String, Serializable>>> map = new HashMap<>();
        map.put("4548-4", values);

        Serializable result = MiscUtils.deserialize(MiscUtils.serialize(map));

        assertThat(result).isEqualTo(map);
    }

    @Test
    @DisplayName("should reject a class outside the allow-list")
    void shouldRejectClass_whenNotOnAllowList() throws Exception {
        HashMap<String, Serializable> map = new HashMap<>();
        map.put("file", new File("/etc/passwd"));
        byte[] bytes = MiscUtils.serialize(map);

        assertThatThrownBy(() -> MiscUtils.deserialize(bytes)).isInstanceOf(InvalidClassException.class);
    }
}
