use std::{env, fs, path::PathBuf};

fn main() {
    let out = PathBuf::from(env::var("OUT_DIR").unwrap());
    for name in ["Mem.java", "Numbers.java", "PrintStream.java", "Uncaught.java"] {
        let source = format!("../lib/{name}");
        let text = fs::read_to_string(&source).unwrap();
        let compact: String = text.lines().map(|line| format!("{}\n", line.trim())).collect();
        fs::write(out.join(name), compact).unwrap();
        println!("cargo:rerun-if-changed={source}");
    }
}
