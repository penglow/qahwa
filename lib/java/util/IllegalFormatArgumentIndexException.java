package java.util;

final class IllegalFormatArgumentIndexException extends IllegalFormatException {
    private int index;

    IllegalFormatArgumentIndexException(int index) {
        this.index = index;
    }

    public String getMessage() {
        return index < 0 ? "Format argument index: (not representable as int)" : "Illegal format argument index = " + Text.of(index);
    }
}
