import java.util.ArrayDeque;

/** A tiny text editor with undo and redo stacks made from `ArrayDeque`. */
class UndoRedo {
    ArrayDeque<String> undo = new ArrayDeque<>();
    ArrayDeque<String> redo = new ArrayDeque<>();
    String text = "";

    void type(String addition) {
        undo.push(text);
        redo.clear();
        text = text + addition;
        System.out.println("type " + addition + " -> " + text);
    }

    void undo() {
        if (undo.isEmpty()) {
            System.out.println("nothing to undo");
            return;
        }
        redo.push(text);
        text = undo.pop();
        System.out.println("undo -> " + text);
    }

    void redo() {
        if (redo.isEmpty()) {
            System.out.println("nothing to redo");
            return;
        }
        undo.push(text);
        text = redo.pop();
        System.out.println("redo -> " + text);
    }

    public static void main(String[] args) {
        UndoRedo editor = new UndoRedo();
        editor.undo();
        editor.redo();
        editor.type("hello");
        editor.type(" world");
        editor.type("!");
        System.out.println("undo stack " + editor.undo + " redo stack " + editor.redo);
        editor.undo();
        editor.undo();
        System.out.println("after two undos text=" + editor.text + " undo=" + editor.undo + " redo=" + editor.redo);
        editor.redo();
        editor.type(" there");
        System.out.println("after new typing text=" + editor.text + " undo=" + editor.undo + " redo=" + editor.redo);
        editor.undo();
        editor.undo();
        editor.undo();
        System.out.println("at start text=" + editor.text + " undo empty=" + editor.undo.isEmpty());
        while (!editor.redo.isEmpty()) editor.redo();
        System.out.println("final " + editor.text + " sizes " + editor.undo.size() + " " + editor.redo.size());
        editor.undo.clear();
        editor.redo.clear();
        System.out.println("cleared " + editor.undo + " " + editor.redo + " " + editor.text);
    }
}
