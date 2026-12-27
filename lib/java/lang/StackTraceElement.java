package java.lang;

public final class StackTraceElement implements java.io.Serializable {
    private String classLoaderName, moduleName, moduleVersion, declaringClass, methodName, fileName;
    private int lineNumber;
    // Was it made from the stack? Then its text leaves out what is the same for all of them.
    private boolean real;

    public StackTraceElement(String declaringClass, String methodName, String fileName, int lineNumber) {
        this(null, null, null, declaringClass, methodName, fileName, lineNumber); //@124
    }

    public StackTraceElement(String classLoaderName, String moduleName, String moduleVersion, String declaringClass, String methodName, String fileName, int lineNumber) {
        this.classLoaderName = classLoaderName;
        this.moduleName = moduleName;
        this.moduleVersion = moduleVersion;
        this.declaringClass = java.util.Objects.requireNonNull(declaringClass, "Declaring class is null"); //@166
        this.methodName = java.util.Objects.requireNonNull(methodName, "Method name is null"); //@167
        this.fileName = fileName;
        this.lineNumber = lineNumber;
    }

    // From the text that `toString` gives for it.
    StackTraceElement(String s) {
        real = true;
        int from = s.indexOf('/') + 1, open = s.indexOf('('), dot = s.lastIndexOf('.', open), colon = s.lastIndexOf(':');
        if (from > 0) {
            moduleName = "java.base";
            moduleVersion = "25.0.5.1";
        } else classLoaderName = "app";
        declaringClass = s.substring(from, dot);
        methodName = s.substring(dot + 1, open);
        fileName = s.substring(open + 1, colon);
        lineNumber = Integer.parseInt(s.substring(colon + 1, s.length() - 1));
    }

    public String getFileName() {
        return fileName;
    }

    public int getLineNumber() {
        return lineNumber;
    }

    public String getModuleName() {
        return moduleName;
    }

    public String getModuleVersion() {
        return moduleVersion;
    }

    public String getClassLoaderName() {
        return classLoaderName;
    }

    public String getClassName() {
        return declaringClass;
    }

    public String getMethodName() {
        return methodName;
    }

    public boolean isNativeMethod() {
        return lineNumber == -2;
    }

    public String toString() {
        String s = "";
        if (!real && classLoaderName != null && !classLoaderName.isEmpty()) s = classLoaderName + "/";
        if (moduleName != null && !moduleName.isEmpty()) {
            s += moduleName;
            if (!real && moduleVersion != null && !moduleVersion.isEmpty()) s += "@" + moduleVersion;
        }
        if (!s.isEmpty()) s += "/";
        s += declaringClass + "." + methodName + "(";
        if (lineNumber == -2) return s + "Native Method)";
        if (fileName == null) return s + "Unknown Source)";
        return s + fileName + (lineNumber < 0 ? ")" : ":" + lineNumber + ")");
    }

    public boolean equals(Object obj) {
        if (!(obj instanceof StackTraceElement)) return false;
        StackTraceElement e = (StackTraceElement) obj;
        return lineNumber == e.lineNumber && declaringClass.equals(e.declaringClass)
            && java.util.Objects.equals(classLoaderName, e.classLoaderName) && java.util.Objects.equals(moduleName, e.moduleName)
            && java.util.Objects.equals(moduleVersion, e.moduleVersion) && java.util.Objects.equals(methodName, e.methodName)
            && java.util.Objects.equals(fileName, e.fileName);
    }

    public int hashCode() {
        int h = 31 * declaringClass.hashCode() + methodName.hashCode();
        h = 31 * h + java.util.Objects.hashCode(classLoaderName);
        h = 31 * h + java.util.Objects.hashCode(moduleName);
        h = 31 * h + java.util.Objects.hashCode(moduleVersion);
        h = 31 * h + java.util.Objects.hashCode(fileName);
        return 31 * h + lineNumber;
    }
}
