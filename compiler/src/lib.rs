//! Qahwa: Java source to WebAssembly.
#![cfg_attr(target_arch = "wasm32", no_std)]
#![recursion_limit = "512"]
#![allow(non_upper_case_globals)]
extern crate alloc;
#[cfg(not(target_arch = "wasm32"))]
extern crate std;

mod check;
mod declare;
mod emit;
mod errors;
mod exceptions;
mod expr;
mod flow;
mod fold;
mod generic;
mod infer;
mod lambda;
mod lex;
mod link;
mod literal;
mod lower;
mod names;
mod num;
mod objects;
mod parse;
mod refs;
mod resolve;
#[cfg(not(target_arch = "wasm32"))]
mod show;
mod source;
mod stored;
mod thrown;
mod tok;
mod tree;
mod types;
mod wasm;
#[cfg(target_arch = "wasm32")]
mod web;

use alloc::vec::Vec;
pub use check::Checker;
pub use errors::Error;
pub use source::{Diagnostic, File, Program};

/// The library, as `stored.rs` describes it. The build script makes it from the sources in `lib`.
static LIBRARY: &[u8] = include_bytes!(concat!(env!("OUT_DIR"), "/library.bin"));

/// What the checker says about types, for tests.
#[cfg(not(target_arch = "wasm32"))]
pub fn types(files: &[File]) -> std::string::String {
    show::types(files, LIBRARY)
}

/// What users can use of the library, for `tools/api`.
#[cfg(not(target_arch = "wasm32"))]
pub fn api() -> std::string::String {
    show::api(LIBRARY)
}

pub enum Outcome {
    Module(Vec<u8>),
    Wrong(Vec<Diagnostic>),
    /// What is not supported yet, and where: file, line, column.
    Unsupported(&'static str, usize, u32, u32),
}
/// Compiles a program of one or more files. `done` is called with the name of each pass at its end.
pub fn compile(files: &[File], check_only: bool, done: impl FnMut(&'static str)) -> Outcome {
    compile_with(files, files.len(), LIBRARY, check_only, done)
}
/// The same for a library in Java, which is all files from the number `library` on, if there are any.
pub fn compile_with(files: &[File], library: usize, stored: &'static [u8], check_only: bool, mut done: impl FnMut(&'static str)) -> Outcome {
    let mut p = Program::read(files, stored);
    done("lex and parse");
    if !p.errors.is_empty() {
        return Outcome::Wrong(p.diagnostics());
    }
    let mut c = Checker::new(&mut p, library, stored);
    done("check");
    if !check_only && let Some(n) = c.lambdas.first().map(|l| l.node).or(c.refs.first().map(|r| r.node)) {
        c.todo("lambdas", n);
    }
    let mut todo = c.unsupported;
    if c.p.errors.is_empty() && todo.is_none() && !check_only {
        if library < files.len() {
            c.all_code()
        }
        c.erase();
        if let Some(entry) = c.entry() {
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
        } else {
            todo = Some(("a program without a main method", 0));
        }
    }
    if let Some((what, at)) = todo {
        let (file, line, column) = p.locate(at);
        return Outcome::Unsupported(what, file, line, column);
    }
    if p.errors.is_empty() {
        Outcome::Module(Vec::new())
    } else {
        Outcome::Wrong(p.diagnostics())
    }
}
