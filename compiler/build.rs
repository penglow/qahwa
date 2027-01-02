//! Checks the library with the compiler's own checker and stores the result for the compiler.
#![allow(dead_code, non_upper_case_globals)]
#![recursion_limit = "512"]
extern crate alloc;
macro_rules! modules {
    ($($name:ident $path:literal)*) => { $(#[path = $path] mod $name;)* };
}
modules! {
    check "src/check.rs" closures "src/closures.rs" declare "src/declare.rs" errors "src/errors.rs" expr "src/expr.rs" flow "src/flow.rs"
    fold "src/fold.rs" generic "src/generic.rs" infer "src/infer.rs" initializers "initializers.rs" lambda "src/lambda.rs" lex "src/lex.rs" link "src/link.rs" literal "src/literal.rs" lower "src/lower.rs" made "src/made.rs" names "src/names.rs" notes "src/notes.rs" num "src/num.rs"
    pack "pack.rs" packed "src/packed.rs" parse "src/parse.rs" patterns "src/patterns.rs" refs "src/refs.rs" resolve "src/resolve.rs" source "src/source.rs" start "src/start.rs" store "store.rs" stored "src/stored.rs" thrown "src/thrown.rs"
    tok "src/tok.rs" tree "src/tree.rs" unboxed "src/unboxed.rs"
}
use source::{File, Program};

const KEYS: &[u8] = errors::Error::KEYS.as_bytes();
const JDK: &[u8] = include_bytes!("src/jdk.bin");
const IDENTIFIERS: &[u8] = include_bytes!("src/identifiers.bin");

fn main() {
    println!("cargo:rerun-if-changed=../lib");
    println!("cargo:rerun-if-changed=src");
    println!("cargo:rerun-if-changed=store.rs");
    println!("cargo:rerun-if-changed=pack.rs");
    println!("cargo:rerun-if-changed=initializers.rs");
    let list = std::fs::read_to_string("../lib/files").unwrap();
    let texts: Vec<Vec<u8>> = list.lines().map(|f| std::fs::read(format!("../lib/{f}")).unwrap()).collect();
    let files: Vec<File> = list.lines().zip(&texts).map(|(name, text)| File { name: name.as_bytes(), text }).collect();
    let data = stored::Data {
        all: &[],
        jdk: JDK,
        identifiers: IDENTIFIERS,
        keys: KEYS,
    };
    let mut p = Program::read(&files, data);
    let library = store::store(&mut check::Checker::new(&mut p, 0));
    let block = stored::join(&library.bytes, JDK, IDENTIFIERS, KEYS);
    let prefix_end = stored::HEAD + library.members_at;
    std::fs::write(
        format!("{}/library.bin", std::env::var("OUT_DIR").unwrap()),
        pack::pack_library(&block, prefix_end, library.hot_len),
    )
    .unwrap();
}
