extern crate alloc;
#[path = "../../../../compiler/src/packed.rs"]
mod packed;
#[path = "../../../../compiler/pack.rs"]
mod pack;
use std::io::{self, Read, Write};
fn main() {
    let mut input = Vec::new();
    io::stdin().read_to_end(&mut input).unwrap();
    let out = pack::pack(&input);
    eprintln!("in={} out={}", input.len(), out.len());
    io::stdout().write_all(&out).unwrap();
}
