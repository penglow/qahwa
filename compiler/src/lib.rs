//! Qahwa: Java source to WebAssembly.
#![cfg_attr(target_arch = "wasm32", no_std)]
#![recursion_limit = "512"]
#![allow(non_upper_case_globals)]
extern crate alloc;
#[cfg(test)]
extern crate std;

mod check;
mod declare;
mod emit;
mod errors;
mod expr;
mod flow;
mod fold;
mod lex;
mod link;
mod literal;
mod names;
mod num;
mod objects;
mod parse;
mod resolve;
mod source;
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

/// The part of the library written in Java, which is compiled together with each program.
macro_rules! library {
    ($($name:literal)*) => { [$(File { name: $name, text: include_bytes!(concat!(env!("OUT_DIR"), "/", $name)) }),*] };
}
/// `Object` and `String` come first; the checker counts on that.
pub const LIBRARY: [File; 32] = library!(
    "java/lang/Object.java" "java/lang/String.java" "java/lang/CharSequence.java" "java/lang/StringBuilder.java"
    "java/lang/Class.java" "java/lang/System.java" "java/lang/IO.java" "java/lang/Math.java" "java/lang/Boolean.java"
    "java/lang/Character.java" "java/lang/Integer.java" "java/lang/Long.java" "java/lang/Double.java" "java/io/PrintStream.java"
    "qahwa/Mem.java" "qahwa/Numbers.java" "qahwa/Out.java" "qahwa/Uncaught.java" "qahwa/Chars.java" "qahwa/Fail.java"
    "qahwa/Start.java" "qahwa/Text.java" "qahwa/Pool.java" "qahwa/Parse.java" "qahwa/Pattern.java" "qahwa/Unicode.java" "qahwa/Tables.java"
    "qahwa/Utf8.java" "qahwa/Real.java" "qahwa/Sun.java" "qahwa/Angle.java" "qahwa/Copy.java"
);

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
