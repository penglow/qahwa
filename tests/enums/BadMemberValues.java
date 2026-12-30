// JLS 8.9.3: values() is implicitly declared and has the same signature.
enum BadMemberValues {
    X, Y;
    static BadMemberValues[] values() {
        return new BadMemberValues[] { X };
    }
    public static void main(String[] args) {
        System.out.println(values().length);
    }
}
