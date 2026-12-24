//! Qahwa: Java source to WebAssembly.
#![cfg_attr(target_arch = "wasm32", no_std)]
#![recursion_limit = "512"]
#![allow(non_upper_case_globals)]
extern crate alloc;
#[cfg(test)]
extern crate std;

mod check;
mod emit;
mod errors;
mod flow;
mod fold;
mod lex;
mod link;
mod literal;
mod names;
mod num;
mod parse;
mod source;
mod tok;
mod tree;
mod wasm;
#[cfg(target_arch = "wasm32")]
mod web;

use alloc::vec::Vec;
pub use check::Checker;
pub use errors::Error;
pub use source::{Diagnostic, File, Program};

/// The part of the library written in Java, which is compiled together with each program.
macro_rules! library {
    ($($name:literal)*) => { [$(File { name: $name, text: include_bytes!(concat!(env!("OUT_DIR"), "/", $name)) }),*] };
}
const LIBRARY: [File; 4] = library!("Mem.java" "Numbers.java" "PrintStream.java" "Uncaught.java");

pub enum Outcome {
    Module(Vec<u8>),
    Wrong(Vec<Diagnostic>),
    /// What is not supported yet, and where: file, line, column.
    Unsupported(&'static str, usize, u32, u32),
}
/// Compiles a program of one or more files. `done` is called with the name of each pass at its end.
pub fn compile(files: &[File], check_only: bool, mut done: impl FnMut(&'static str)) -> Outcome {
    let mut all: Vec<File> = files.to_vec();
    all.extend(LIBRARY);
    let mut p = Program::read(&all);
    done("lex and parse");
    if !p.errors.is_empty() {
        return Outcome::Wrong(p.diagnostics());
    }
    let mut c = Checker::new(&mut p, files.len());
    done("check");
    let mut todo = c.unsupported;
    if c.p.errors.is_empty() && todo.is_none() && !check_only {
        if let Some(entry) = c.entry() {
            let links = link::link(&mut c, entry);
            done("link");
            // Only a mistake in our own library can add an error here.
            if c.p.errors.is_empty() && c.unsupported.is_none() {
                let module = emit::emit(&mut c, &links);
                done("emit");
                return Outcome::Module(module);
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
