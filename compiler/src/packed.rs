//! Unpacks the library, once for each instance of the compiler. The form is that of gzip in short: a byte, or a
//! copy of what came before, each with a code whose length depends on how frequent it is. `compiler/pack.rs`
//! writes it.
use alloc::vec::Vec;

/// The longest code.
pub const LONGEST: usize = 11;
/// The codes that stand for bytes and for the lengths of copies, and those for how far back a copy starts.
pub const CODES: usize = 256 + 18;
pub const PLACES: usize = 1 + 40;
/// The shortest copy.
pub const LEAST: usize = 2;

/// Reads bits, the highest of each byte first.
struct Bits<'a> {
    all: &'a [u8],
    bits: u64,
    count: usize,
}
impl Bits<'_> {
    /// Puts at least 32 bits into `bits`. The packed form ends with enough zeros.
    #[inline(always)]
    fn fill(&mut self) {
        if self.count < 32 {
            self.refill();
        }
    }
    #[cfg_attr(target_arch = "wasm32", inline(never))]
    #[cfg_attr(not(target_arch = "wasm32"), inline(always))]
    fn refill(&mut self) {
        if let Some((four, rest)) = self.all.split_first_chunk() {
            self.all = rest;
            self.bits = self.bits << 32 | u32::from_be_bytes(*four) as u64;
            self.count += 32
        }
    }
    #[inline(always)]
    fn take(&mut self, n: usize) -> usize {
        self.fill();
        self.count -= n;
        (self.bits >> self.count) as usize & ((1 << n) - 1)
    }
    #[inline(always)]
    fn code(&mut self, table: &[u16; 1 << LONGEST]) -> usize {
        self.fill();
        let e = table[(self.bits >> (self.count - LONGEST)) as usize & ((1 << LONGEST) - 1)] as usize;
        self.count -= e & 15;
        e >> 4
    }
    /// A number whose highest two bits are in its code.
    #[inline(always)]
    fn number(&mut self, code: usize) -> usize {
        if code < 4 {
            return code;
        }
        let more = code / 2 - 1;
        (2 | code & 1) << more | self.take(more)
    }
}
/// What each `LONGEST` bits start with: a code and its length. Shorter codes have the smaller numbers.
fn table(lengths: &[usize]) -> [u16; 1 << LONGEST] {
    let (mut table, mut next) = ([1; 1 << LONGEST], 0);
    for length in 1..=LONGEST {
        for code in 0..lengths.len() {
            if lengths[code] != length {
                continue;
            }
            let end = next + (1 << (LONGEST - length));
            if let Some(places) = table.get_mut(next..end) {
                places.fill((code << 4 | length) as u16)
            }
            next = end
        }
    }
    table
}
pub fn unpack(packed: &[u8]) -> Vec<u8> {
    let mut b = Bits { all: packed, bits: 0, count: 0 };
    let size = b.take(24);
    let mut lengths = [0; CODES + PLACES];
    for n in &mut lengths {
        *n = b.take(4);
    }
    let (codes, places) = (table(&lengths[..CODES]), table(&lengths[CODES..]));
    let mut unpacked = alloc::vec![0; size];
    // Indexing the vector itself would be a call for each byte.
    let out = unpacked.as_mut_slice();
    let (mut at, mut back) = (0, 1);
    while at < size {
        let code = b.code(&codes);
        if code < 256 {
            out[at] = code as u8;
            at += 1;
            continue;
        }
        let count = b.number(code - 256) + LEAST;
        // The first of these codes means the same distance as before.
        let place = b.code(&places);
        if place > 0 {
            back = b.number(place - 1)
        }
        for i in at..(at + count).min(size) {
            out[i] = out[i - back.min(i)]
        }
        at += count
    }
    unpacked
}
