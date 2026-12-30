class NullConditional {
    static void show(String what, String got) {
        System.out.println(what + " " + got);
    }
    public static void main(String[] args) {
        String a = null, b = null;
        try { System.out.println(("b" == null ? a : b).length()); } catch (NullPointerException e) { show("eq", e.getMessage()); }
        try { System.out.println(("b" != null ? a : b).length()); } catch (NullPointerException e) { show("ne", e.getMessage()); }
        try { System.out.println((null == null ? a : b).length()); } catch (NullPointerException e) { show("nn", e.getMessage()); }
        try { System.out.println((null != null ? a : b).length()); } catch (NullPointerException e) { show("nne", e.getMessage()); }
        try { System.out.println(("x" == "x" ? a : b).length()); } catch (NullPointerException e) { show("ss", e.getMessage()); }
        try { System.out.println(((String) null == null ? a : b).length()); } catch (NullPointerException e) { show("cast", e.getMessage()); }
        try { System.out.println((a == null ? a : b).length()); } catch (NullPointerException e) { show("var", e.getMessage()); }
    }
}
