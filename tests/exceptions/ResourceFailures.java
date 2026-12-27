/** JLS 14.20.3: failures in the body, in close and in opening of later resources. */
class ResourceFailures {
    static class Res implements AutoCloseable {
        final String name;
        final boolean failOpen;
        final boolean failClose;
        Res(String name, boolean failOpen, boolean failClose) {
            this.name = name;
            this.failOpen = failOpen;
            this.failClose = failClose;
            System.out.println("open-start " + name);
            if (failOpen) throw new IllegalStateException("open-" + name);
            System.out.println("open-done " + name);
        }
        public void close() {
            System.out.println("close " + name);
            if (failClose) throw new IllegalArgumentException("close-" + name);
        }
    }
    static void show(String tag, Throwable t) {
        System.out.println(tag + " caught=" + t.getClass().getSimpleName() + " msg=" + t.getMessage());
        Throwable[] sup = t.getSuppressed();
        System.out.println(tag + " suppressed=" + sup.length);
        for (Throwable s : sup) {
            System.out.println(tag + " sup=" + s.getClass().getSimpleName() + " " + s.getMessage());
        }
    }
    static void bodyOnly() {
        try (Res a = new Res("body", false, false)) {
            throw new IllegalStateException("body-fail");
        } catch (Throwable t) {
            show("bodyOnly", t);
        }
    }
    static void closeOnly() {
        try (Res a = new Res("close", false, true)) {
            System.out.println("closeOnly body");
        } catch (Throwable t) {
            show("closeOnly", t);
        }
    }
    static void both() {
        try (Res a = new Res("both", false, true)) {
            throw new IllegalStateException("body-both");
        } catch (Throwable t) {
            show("both", t);
        }
    }
    static void secondOpenFails() {
        try (Res a = new Res("first", false, false); Res b = new Res("second", true, false); Res c = new Res("third", false, false)) {
            System.out.println("never body");
        } catch (Throwable t) {
            show("secondOpen", t);
        }
        System.out.println("secondOpen end");
    }
    static void twoClosesFail(boolean bodyFails) {
        try (Res a = new Res("a", false, true); Res b = new Res("b", false, true)) {
            System.out.println("two body " + bodyFails);
            if (bodyFails) throw new IllegalStateException("two-body");
        } catch (Throwable t) {
            show("twoCloses" + bodyFails, t);
        }
    }
    static void openFailThenCatchFinally() {
        try (Res a = new Res("ok", false, false); Res b = new Res("bad", true, false)) {
            System.out.println("never");
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
        } finally {
            System.out.println("finally after open fail");
        }
    }
    public static void main(String[] args) {
        bodyOnly();
        closeOnly();
        both();
        secondOpenFails();
        twoClosesFail(false);
        twoClosesFail(true);
        openFailThenCatchFinally();
        System.out.println("end");
    }
}
