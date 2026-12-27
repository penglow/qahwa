/** JLS 14.20: a try statement needs a catch, a finally or resources. */
class BadTryAlone {
    public static void main(String[] args) {
        try {
            System.out.println("alone");
        }
    }
}
