//! Qahwa: Java source to WebAssembly.
#![cfg_attr(target_arch = "wasm32", no_std)]
#![recursion_limit = "512"]
#![allow(non_upper_case_globals)]
extern crate alloc;
#[cfg(test)]
extern crate std;

mod check;
mod errors;
mod flow;
mod fold;
mod lex;
mod literal;
mod names;
mod num;
mod parse;
mod source;
mod tok;
mod tree;

pub use check::Checker;
pub use errors::Error;
pub use source::{Diagnostic, File, Program};
