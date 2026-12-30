// JLS 8.10.1: hashCode is not allowed as a record component name.
record BadComponentName(int hashCode) {
}
