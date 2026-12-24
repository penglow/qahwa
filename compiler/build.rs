use std::{env, fs, path::Path, path::PathBuf};

/// Copies the library without indentation and comments, which only cost space in the compiler.
fn copy(from: &Path, to: &Path) {
    println!("cargo:rerun-if-changed={}", from.display());
    for entry in fs::read_dir(from).unwrap() {
        let path = entry.unwrap().path();
        let target = to.join(path.file_name().unwrap());
        if path.is_dir() {
            fs::create_dir_all(&target).unwrap();
            copy(&path, &target);
        } else if path.extension().is_some_and(|e| e == "java") {
            println!("cargo:rerun-if-changed={}", path.display());
            let text = fs::read_to_string(&path).unwrap();
            let compact: String = text.lines().map(str::trim).filter(|l| !l.starts_with("//")).map(|l| format!("{l}\n")).collect();
            fs::write(target, compact).unwrap();
        }
    }
}
fn main() {
    copy(Path::new("../lib"), &PathBuf::from(env::var("OUT_DIR").unwrap()));
}
