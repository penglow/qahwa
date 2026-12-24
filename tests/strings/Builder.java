class Builder {
    public static void main(String[] args) {
        for (int size : new int[] {3, 9, 200}) {
            StringBuilder b = new StringBuilder("qahwa");
            b.setLength(2);
            b.setLength(size);
            int sum = 0;
            for (int k = 2; k < size; k++) sum += b.charAt(k);
            System.out.println(b.length() + " " + sum + " " + b.append('x').indexOf("x"));
        }
        StringBuilder b = new StringBuilder();
        b.append(1).append('c').append("s").append(2.5).append(true).append(7L).append(1.5f).append((Object) null).append((String) null).append(new char[] { 'x', 'y' });
        System.out.println(b);
        System.out.println(b.length() + " " + b.charAt(1) + " " + b.indexOf("true"));
        b.setLength(4);
        b.insert(0, "<<").insert(b.length(), ">>").insert(2, 42);
        System.out.println(b.toString());
        b.reverse();
        System.out.println(b);
        b.setCharAt(0, '!');
        b.deleteCharAt(1).delete(0, 2).replace(0, 1, "ab");
        System.out.println(b + " " + b.isEmpty());
        StringBuilder start = new StringBuilder("abc");
        for (int i = 0; i < 1000; i++) start.append(i % 10);
        System.out.println(start.length() + start.substring(1000));
        System.out.println(new StringBuilder("a\ud83d\ude00b").reverse());
    }
}
