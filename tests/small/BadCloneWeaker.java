public class BadCloneWeaker implements Cloneable {
    Object clone() throws CloneNotSupportedException {
        return super.clone();
    }
}
