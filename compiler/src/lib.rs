//! Qahwa: Java source to WebAssembly.
#![cfg_attr(target_arch = "wasm32", no_std)]
#![recursion_limit = "512"]
extern crate alloc;

mod errors;
mod lex;
mod names;
mod parse;
mod source;
mod tok;
mod tree;

pub use errors::Error;
pub use source::{Diagnostic, File, Program};
