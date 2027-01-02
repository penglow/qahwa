//! Qahwa: Java source to WebAssembly.
#![cfg_attr(target_arch = "wasm32", no_std)]
#![recursion_limit = "512"]
#![allow(non_upper_case_globals)]
extern crate alloc;
#[cfg(not(target_arch = "wasm32"))]
extern crate std;

mod check;
mod closures;
mod declare;
mod emit;
mod errors;
mod exceptions;
mod expr;
mod flow;
mod fold;
mod functions;
mod generic;
mod infer;
#[cfg(test)]
#[path = "../initializers.rs"]
mod initializers;
mod lambda;
mod lex;
mod link;
mod literal;
mod lower;
mod made;
mod matching;
mod names;
mod notes;
mod num;
mod objects;
mod packed;
mod parse;
mod patterns;
mod refs;
mod resolve;
#[cfg(not(target_arch = "wasm32"))]
mod show;
mod source;
mod start;
mod stored;
mod thrown;
mod tok;
mod tree;
mod types;
mod unboxed;
mod wasm;
#[cfg(target_arch = "wasm32")]
mod web;

use alloc::vec::Vec;
pub use check::Checker;
pub use errors::Error;
pub use source::{Diagnostic, File, Program};
pub use stored::Data;

/// The packed library, as `compiler/pack.rs` writes it.
pub fn packed_library() -> &'static [u8] {
    include_bytes!(concat!(env!("OUT_DIR"), "/library.bin"))
}
/// The library, as `stored.rs` describes it. The build script makes it from the sources in `lib`.
pub fn library() -> Vec<u8> {
    packed::unpack_all(packed_library())
}
#[cfg(not(target_arch = "wasm32"))]
static LIBRARY: std::sync::LazyLock<Vec<u8>> = std::sync::LazyLock::new(library);

/// The parts from their own files, without a packed library: for the library's own sources and for parsing.
#[cfg(not(target_arch = "wasm32"))]
pub fn direct() -> Data {
    Data {
        all: &[],
        jdk: include_bytes!("jdk.bin"),
        identifiers: include_bytes!("identifiers.bin"),
        keys: errors::Error::KEYS.as_bytes(),
    }
}

/// The keys of errors, for code that has no program left.
#[cfg(not(target_arch = "wasm32"))]
pub fn keys() -> &'static [u8] {
    stored::open(&LIBRARY).keys
}

/// What the checker says about types, for tests.
#[cfg(not(target_arch = "wasm32"))]
pub fn types(files: &[File]) -> std::string::String {
    show::types(files, stored::open(&LIBRARY))
}

/// What users can use of the library, for `tools/api`.
#[cfg(not(target_arch = "wasm32"))]
pub fn api() -> std::string::String {
    show::api(stored::open(&LIBRARY))
}

pub enum Outcome {
    Module(Vec<u8>),
    Wrong(Vec<Diagnostic>),
    /// What is not supported yet, and where: file, line, column.
    Unsupported(&'static str, usize, u32, u32),
    /// The program is right, but `java` could not start it and would print this.
    CannotStart(Vec<u8>),
}
/// Compiles a program of one or more files. It starts in the class `main`, named as for `java`, or if that is empty
/// in the first class with a `main` method. `done` is called with the name of each pass at its end.
#[cfg(not(target_arch = "wasm32"))]
pub fn compile(files: &[File], main: &[u8], check_only: bool, done: impl FnMut(&'static str)) -> Outcome {
    compile_with(files, main, files.len(), stored::open(&LIBRARY), check_only, done)
}
#[cold]
#[inline(never)]
fn unsupported(p: &Program, what: &'static str, at: u32) -> Outcome {
    let (file, line, column) = p.locate(at);
    Outcome::Unsupported(what, file, line, column)
}
/// The same with the library in `data`, or in Java: then it is all files from the number `library` on.
pub fn compile_with(files: &[File], main: &[u8], library: usize, data: Data, check_only: bool, mut done: impl FnMut(&'static str)) -> Outcome {
    let mut p = Program::read(files, data);
    done("lex and parse");
    if let Some((crate::errors::Error::ModuleDecl, at)) = p.errors.first().copied() {
        return unsupported(&p, "a module declaration", at);
    }
    if !p.errors.is_empty() {
        return Outcome::Wrong(p.diagnostics());
    }
    let mut c = Checker::new(&mut p, library);
    done("check");
    let mut todo = c.unsupported;
    if c.p.errors.is_empty() && todo.is_none() && !check_only {
        if library < files.len() {
            c.all_code()
        }
        c.erase();
        let entry = match c.start(main) {
            Ok(entry) => entry,
            Err(text) => return Outcome::CannotStart(text),
        };
        let mut links = link::link(&mut c, entry);
        done("link");
        // Only a mistake in our own library can add an error here.
        if c.p.errors.is_empty() && c.unsupported.is_none() {
            let module = emit::emit(&mut c, &mut links);
            done("emit");
            if c.unsupported.is_none() {
                return Outcome::Module(module);
            }
        }
        todo = c.unsupported;
    }
    if let Some((what, at)) = todo {
        return unsupported(&p, what, at);
    }
    if p.errors.is_empty() {
        Outcome::Module(Vec::new())
    } else {
        Outcome::Wrong(p.diagnostics())
    }
}
