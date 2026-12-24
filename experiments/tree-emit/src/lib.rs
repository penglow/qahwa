#![allow(dead_code)] // each size build leaves one of the two forms out
mod emit;
use std::cell::RefCell;
struct State { e: emit::Emitter, dir: (Vec<u32>, Vec<u32>), out: Vec<u8> }
thread_local!(static S: RefCell<Option<State>> = const { RefCell::new(None) });
/// Allocates everything, so the timed calls measure emission only.
#[unsafe(no_mangle)] pub extern "C" fn setup() { S.with(|s| *s.borrow_mut() = Some(State { e: emit::Emitter::new(), dir: emit::directory(), out: Vec::with_capacity(1 << 17) })); }
fn run(n: u32, f: impl Fn(&mut State, usize)) -> u32 { S.with(|s| { let mut s = s.borrow_mut(); let s = s.as_mut().unwrap(); s.out.clear(); for i in 0..n as usize { f(s, i * 37 % 82); } s.out.len() as u32 }) }
#[cfg(feature = "tree")]
#[unsafe(no_mangle)] pub extern "C" fn trees(n: u32) -> u32 { run(n, |s, m| s.e.method(m, s.dir.0[m] as usize, &mut s.out)) }
#[cfg(feature = "copy")]
#[unsafe(no_mangle)] pub extern "C" fn copies(n: u32) -> u32 { run(n, |s, m| emit::copy(s.dir.1[m] as usize, &mut s.out)) }
#[unsafe(no_mangle)] pub extern "C" fn output() -> *const u8 { S.with(|s| s.borrow().as_ref().unwrap().out.as_ptr()) }
