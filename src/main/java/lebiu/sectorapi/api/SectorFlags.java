package lebiu.sectorapi.api;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class SectorFlags {
    public static final String ALLOW_BUILD = "allow_build";
    public static final String ALLOW_BREAK = "allow_break";
    public static final String ALLOW_INTERACT = "allow_interact";
    public static final String ALLOW_PVP = "allow_pvp";
    public static final String PRIORITY = "priority";

    public static final Map<String, Object> DEFAULT_VALUES = Map.of(
            ALLOW_BUILD, false,
            ALLOW_BREAK, false,
            ALLOW_INTERACT, true,
            ALLOW_PVP, true,
            PRIORITY, 0
    );

    private final Map<String, Object> flags = new ConcurrentHashMap<>();

    public SectorFlags() {
        initializeDefaults(DEFAULT_VALUES);
    }

    public void initializeDefaults(Map<String, Object> defaults) {
        flags.clear();
        flags.putAll(defaults);
    }

    public boolean isTypeCompatible(String flagName, Object value) {
        if (value == null) return false;
        Object defaultVal = DEFAULT_VALUES.get(flagName);
        if (defaultVal != null) {
            return defaultVal.getClass().isInstance(value);
        }
        return value instanceof Boolean || value instanceof Integer || value instanceof Double || value instanceof String;
    }

    public boolean setFlag(String flagName, Object value) {
        if (!isTypeCompatible(flagName, value)) {
            return false;
        }
        flags.put(flagName, value);
        return true;
    }

    public Object getFlag(String flagName) {
        return flags.getOrDefault(flagName, DEFAULT_VALUES.get(flagName));
    }

    public void setBooleanFlag(String flagName, boolean value) {
        flags.put(flagName, value);
    }

    public boolean getBooleanFlag(String flagName) {
        Object val = getFlag(flagName);
        return val instanceof Boolean b ? b : false;
    }

    public void setIntegerFlag(String flagName, int value) {
        flags.put(flagName, value);
    }

    public int getIntegerFlag(String flagName) {
        Object val = getFlag(flagName);
        return val instanceof Integer i ? i : 0;
    }

    public void removeFlag(String flagName) {
        flags.remove(flagName);
    }

    public boolean hasFlag(String flagName) {
        return flags.containsKey(flagName);
    }

    public Set<String> getFlagNames() {
        return Collections.unmodifiableSet(flags.keySet());
    }

    public Map<String, Object> getAllFlags() {
        return new HashMap<>(flags);
    }

    public void updateFrom(Map<String, Object> newFlags) {
        if (newFlags == null) return;
        for (Map.Entry<String, Object> entry : newFlags.entrySet()) {
            setFlag(entry.getKey(), entry.getValue());
        }
    }

    public boolean canBuild() {
        return getBooleanFlag(ALLOW_BUILD);
    }

    public void setCanBuild(boolean value) {
        setBooleanFlag(ALLOW_BUILD, value);
    }

    public boolean canBreak() {
        return getBooleanFlag(ALLOW_BREAK);
    }

    public void setCanBreak(boolean value) {
        setBooleanFlag(ALLOW_BREAK, value);
    }

    public boolean canInteract() {
        return getBooleanFlag(ALLOW_INTERACT);
    }

    public void setCanInteract(boolean value) {
        setBooleanFlag(ALLOW_INTERACT, value);
    }

    public boolean canPvP() {
        return getBooleanFlag(ALLOW_PVP);
    }

    public void setCanPvP(boolean value) {
        setBooleanFlag(ALLOW_PVP, value);
    }

    public int getPriority() {
        return getIntegerFlag(PRIORITY);
    }

    public void setPriority(int priority) {
        setIntegerFlag(PRIORITY, priority);
    }
}