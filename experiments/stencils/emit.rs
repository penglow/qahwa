mod body;

use body::{i32_const, library_body};

const MAX_METHODS: u32 = 256;
const STENCIL: &[u8] = include_bytes!("target/stencil.bin");
// Locals and local.get, 17 seven-byte rounds, two call opcodes, and end.
const FIXED_BODY_LEN: u32 = 3 + 17 * 7 + 2 + 1;

fn uleb(out: &mut Vec<u8>, mut value: u32) {
    while value >= 0x80 {
        out.push(value as u8 | 0x80);
        value >>= 7;
    }
    out.push(value as u8);
}

fn uleb_width(value: u32) -> u32 {
    (u32::BITS - value.leading_zeros()).max(1).div_ceil(7)
}

fn patch_body(out: &mut Vec<u8>, helper_base: u32) {
    let (fixups, bytes) = STENCIL.split_at(4);
    let mut copied = 0;
    for fixup in fixups.chunks_exact(2) {
        let offset = usize::from(fixup[0]);
        out.extend_from_slice(&bytes[copied..offset]);
        uleb(out, helper_base + u32::from(fixup[1]));
        copied = offset;
    }
    out.extend_from_slice(&bytes[copied..]);
}

fn section(module: &mut Vec<u8>, id: u8, payload: &[u8]) {
    module.push(id);
    uleb(module, payload.len() as u32);
    module.extend_from_slice(payload);
}

fn sized_body(code: &mut Vec<u8>, body: &[u8]) {
    uleb(code, body.len() as u32);
    code.extend_from_slice(body);
}

fn emit_module(methods: u32, stencil: bool) -> Vec<u8> {
    // Index order: library copies, two helper functions, then the export.
    let mut module = b"\0asm\x01\0\0\0".to_vec();
    section(&mut module, 1, &[1, 0x60, 1, 0x7f, 1, 0x7f]); // (i32) -> i32

    let mut types = Vec::new();
    uleb(&mut types, methods + 3);
    types.resize(types.len() + methods as usize + 3, 0);
    section(&mut module, 3, &types);

    let mut export = vec![1, 3, b'r', b'u', b'n', 0];
    uleb(&mut export, methods + 2);
    section(&mut module, 7, &export);

    let body_len = FIXED_BODY_LEN + uleb_width(methods) + uleb_width(methods + 1);
    let mut code = Vec::with_capacity((methods * (body_len + 5) + 64) as usize);
    uleb(&mut code, methods + 3);
    for _ in 0..methods {
        uleb(&mut code, body_len);
        if stencil {
            patch_body(&mut code, methods);
        } else {
            library_body(&mut code, |out, symbol| {
                uleb(out, methods + u32::from(symbol));
            });
        }
    }

    for (value, opcode) in [(17, 0x6a), (0x13579bdf, 0x73)] {
        let mut helper = vec![0, 0x20, 0]; // no locals, local.get 0
        i32_const(&mut helper, value);
        helper.extend_from_slice(&[opcode, 0x0b]);
        sized_body(&mut code, &helper);
    }

    let mut entry = vec![0, 0x20, 0];
    for index in 0..methods {
        entry.push(0x10);
        uleb(&mut entry, index);
    }
    entry.push(0x0b);
    sized_body(&mut code, &entry);
    section(&mut module, 10, &code);
    module
}

fn emit_batch(methods: u32, stencil: bool, iterations: u32) -> Vec<u8> {
    let mut module = Vec::new();
    for _ in 0..iterations {
        module = std::hint::black_box(emit_module(std::hint::black_box(methods), stencil));
    }
    module
}

#[cfg(not(target_arch = "wasm32"))]
fn main() -> Result<(), Box<dyn std::error::Error>> {
    use std::io::{self, Write};
    use std::time::Instant;

    let args: Vec<_> = std::env::args().skip(1).collect();
    match args.as_slice() {
        [command, methods, mode] if command == "emit" => {
            let methods = methods.parse()?;
            if !(1..=MAX_METHODS).contains(&methods)
                || !matches!(mode.as_str(), "opcodes" | "stencil")
            {
                return Err("expected 1..=256 methods and mode opcodes or stencil".into());
            }
            io::stdout().write_all(&emit_module(methods, mode == "stencil"))?;
        }
        [command, methods, iterations, warmups, samples] if command == "bench" => {
            let methods = methods.parse()?;
            let iterations = iterations.parse()?;
            let warmups: u32 = warmups.parse()?;
            let samples: u32 = samples.parse()?;
            if !(1..=MAX_METHODS).contains(&methods) || iterations == 0 {
                return Err("expected 1..=256 methods and positive iterations".into());
            }
            for sample in 0..warmups.saturating_add(samples) {
                let mut times = [0; 2];
                let first = (sample % 2) as usize;
                for mode in [first, 1 - first] {
                    let start = Instant::now();
                    let module = emit_batch(methods, mode == 1, iterations);
                    times[mode] = start.elapsed().as_nanos();
                    drop(module);
                }
                if sample >= warmups {
                    println!("{} {}", times[0], times[1]);
                }
            }
        }
        _ => {
            return Err(
                "expected emit METHODS MODE or bench METHODS ITERATIONS WARMUPS SAMPLES".into(),
            );
        }
    }
    Ok(())
}

#[cfg(target_arch = "wasm32")]
mod wasm {
    use super::{MAX_METHODS, emit_batch};
    use std::cell::RefCell;

    thread_local! {
        static OUTPUT: RefCell<Vec<u8>> = const { RefCell::new(Vec::new()) };
    }

    #[unsafe(no_mangle)]
    pub extern "C" fn emit(methods: u32, mode: u32, iterations: u32) -> usize {
        if !(1..=MAX_METHODS).contains(&methods) || mode > 1 || iterations == 0 {
            return 0;
        }
        let module = emit_batch(methods, mode == 1, iterations);
        let len = module.len();
        OUTPUT.set(module);
        len
    }

    // The host reads this span before the next emit call.
    #[unsafe(no_mangle)]
    pub extern "C" fn output_ptr() -> *const u8 {
        OUTPUT.with_borrow(|module| module.as_ptr())
    }
}
