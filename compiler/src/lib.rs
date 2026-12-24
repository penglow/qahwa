//! Qahwa: Java source to WebAssembly.
#![cfg_attr(target_arch = "wasm32", no_std)]
#![recursion_limit = "512"]
extern crate alloc;
#[cfg(test)]
extern crate std;

mod errors;
mod lex;
mod literal;
mod names;
mod num;
mod parse;
mod source;
mod tok;
mod tree;

pub use errors::Error;
pub use source::{Diagnostic, File, Program};
