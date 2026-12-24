// One lookup, four ways of getting at the same signature table. Pick one with --cfg mode="...".
#![no_std]

include!(concat!(env!("DATA"), "/consts.rs"));

#[panic_handler]
fn panic(_: &core::panic::PanicInfo) -> ! {
    core::arch::wasm32::unreachable()
}

macro_rules! data {
    ($name:literal) => {
        include_bytes!(concat!(env!("DATA"), "/", $name))
    };
}

fn u16_at(b: &[u8], i: usize) -> u32 {
    u16::from_le_bytes([b[2 * i], b[2 * i + 1]]) as u32
}

#[allow(dead_code)]
fn varint(b: &[u8], at: &mut usize) -> u32 {
    let (mut n, mut shift) = (0, 0);
    loop {
        let c = b[*at];
        *at += 1;
        n |= ((c & 127) as u32) << shift;
        shift += 7;
        if c < 128 {
            return n;
        }
    }
}

/// Fixed-width tables produced at build time, read where they lie.
#[cfg(mode = "fixed")]
fn member(i: usize) -> u32 {
    let records: &[u8] = data!("records");
    let r = &records[8 * i..8 * i + 8];
    let start = u32::from_le_bytes([r[0], r[1], r[2], r[3]]) as usize;
    let mut sum = u16::from_le_bytes([r[4], r[5]]) as u32 + r[6] as u32;
    for s in start..start + r[7] as usize {
        let t = u16_at(data!("sig"), s) as usize;
        let off = data!("type_off");
        for k in u16_at(off, t)..u16_at(off, t + 1) {
            sum = sum.wrapping_add(u16_at(data!("tokens"), k as usize));
        }
    }
    sum
}

#[allow(dead_code)]
fn decode_member(mut at: usize, type_at: impl Fn(usize) -> usize) -> u32 {
    let rows: &[u8] = data!("rows");
    let types: &[u8] = data!("types");
    let flags = varint(rows, &mut at);
    let mut sum = varint(rows, &mut at) + flags;
    let n = varint(rows, &mut at) + 1;
    for _ in 0..n {
        let mut t = type_at(varint(rows, &mut at) as usize);
        for _ in 0..varint(types, &mut t) {
            sum = sum.wrapping_add(varint(types, &mut t));
        }
    }
    sum
}

/// Dense varint tables plus a build-time offset index; one entry is decoded per lookup.
#[cfg(mode = "lazy")]
fn member(i: usize) -> u32 {
    decode_member(u16_at(data!("row_at"), i) as usize, |t| u16_at(data!("type_at"), t) as usize)
}

/// Dense varint tables; the offset index is found by one scan in each fresh instance.
#[cfg(mode = "scan")]
fn member(i: usize) -> u32 {
    static mut READY: bool = false;
    static mut ROW_AT: [u32; ROWS] = [0; ROWS];
    static mut TYPE_AT: [u32; TYPES] = [0; TYPES];
    unsafe {
        let row_at = &mut *&raw mut ROW_AT;
        let type_at = &mut *&raw mut TYPE_AT;
        if !READY {
            let types: &[u8] = data!("types");
            let mut at = 0;
            for slot in type_at.iter_mut() {
                *slot = at as u32;
                for _ in 0..varint(types, &mut at) {
                    varint(types, &mut at);
                }
            }
            let rows: &[u8] = data!("rows");
            let mut at = 0;
            let mut row = 0;
            while at < rows.len() {
                if rows[at] == 0xff {
                    at += 1;
                    varint(rows, &mut at);
                    continue;
                }
                row_at[row] = at as u32;
                row += 1;
                varint(rows, &mut at);
                varint(rows, &mut at);
                for _ in 0..varint(rows, &mut at) + 1 {
                    varint(rows, &mut at);
                }
            }
            READY = true;
        }
        decode_member(row_at[i] as usize, |t| type_at[t] as usize)
    }
}

/// Dense varint tables unpacked completely into arrays in each fresh instance.
#[cfg(mode = "eager")]
fn member(i: usize) -> u32 {
    #[derive(Clone, Copy)]
    struct Row {
        start: u32,
        name: u16,
        flags: u8,
        n: u8,
    }
    static mut READY: bool = false;
    static mut ROW: [Row; ROWS] = [Row { start: 0, name: 0, flags: 0, n: 0 }; ROWS];
    static mut SIG: [u16; SIGS] = [0; SIGS];
    static mut OFF: [u32; TYPES + 1] = [0; TYPES + 1];
    static mut TOK: [u16; TOKENS] = [0; TOKENS];
    unsafe {
        let row = &mut *&raw mut ROW;
        let sig = &mut *&raw mut SIG;
        let off = &mut *&raw mut OFF;
        let tok = &mut *&raw mut TOK;
        if !READY {
            let types: &[u8] = data!("types");
            let (mut at, mut k) = (0, 0);
            for t in 0..TYPES {
                for _ in 0..varint(types, &mut at) {
                    tok[k] = varint(types, &mut at) as u16;
                    k += 1;
                }
                off[t + 1] = k as u32;
            }
            let rows: &[u8] = data!("rows");
            let (mut at, mut r, mut s) = (0, 0, 0);
            while at < rows.len() {
                if rows[at] == 0xff {
                    at += 1;
                    varint(rows, &mut at);
                    continue;
                }
                let flags = varint(rows, &mut at) as u8;
                let name = varint(rows, &mut at) as u16;
                let n = varint(rows, &mut at) as u8 + 1;
                row[r] = Row { start: s as u32, name, flags, n };
                r += 1;
                for _ in 0..n {
                    sig[s] = varint(rows, &mut at) as u16;
                    s += 1;
                }
            }
            READY = true;
        }
        let r = row[i];
        let mut sum = r.name as u32 + r.flags as u32;
        for s in r.start..r.start + r.n as u32 {
            let t = sig[s as usize] as usize;
            for k in off[t]..off[t + 1] {
                sum = sum.wrapping_add(tok[k as usize] as u32);
            }
        }
        sum
    }
}

#[unsafe(no_mangle)]
pub extern "C" fn rows() -> u32 {
    ROWS as u32
}

/// Look up `count` members spread over the table.
#[unsafe(no_mangle)]
pub extern "C" fn lookup(count: u32) -> u32 {
    let mut sum = 0u32;
    for k in 0..count {
        sum = sum.wrapping_add(member((k as usize * 997) % ROWS));
    }
    sum
}
