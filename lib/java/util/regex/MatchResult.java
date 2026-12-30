package java.util.regex;

public interface MatchResult {
    int start();
    int start(int group);
    default int start(String name) {
        Integer idx = namedGroups().get(name);
        if (idx == null) Fail.argument("No group with name <" + name + ">");
        return start(idx.intValue());
    }
    int end();
    int end(int group);
    default int end(String name) {
        Integer idx = namedGroups().get(name);
        if (idx == null) Fail.argument("No group with name <" + name + ">");
        return end(idx.intValue());
    }
    String group();
    String group(int group);
    default String group(String name) {
        Integer idx = namedGroups().get(name);
        if (idx == null) Fail.argument("No group with name <" + name + ">");
        return group(idx.intValue());
    }
    int groupCount();
    default Map<String, Integer> namedGroups() {
        Fail.unsupported("namedGroups");
        return null;
    }
    default boolean hasMatch() {
        try {
            start();
            return true;
        } catch (IllegalStateException e) {
            return false;
        }
    }
}
