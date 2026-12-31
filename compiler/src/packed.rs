//! Unpacks the library, once for each instance of the compiler. Every block uses the same fast form like gzip:
//! a byte, or a copy of what came before (with two remembered distances), each with a code whose length depends on
//! how frequent it is. `compiler/pack.rs` writes it.
use alloc::vec;
use alloc::vec::Vec;

/// The longest code.
pub const LONGEST: usize = 11;
/// The codes that stand for bytes and for the lengths of copies, and those for how far back a copy starts.
pub const CODES: usize = 256 + 18;
pub const PLACES: usize = 2 + 40;
/// The shortest copy.
pub const LEAST: usize = 2;

/// Reads bits, the highest of each byte first.
struct Bits<'a> {
    all: &'a [u8],
    bits: u64,
    count: usize,
}
impl Bits<'_> {
    /// Puts at least 32 bits into `bits`. Feeds zero bytes past the end so damaged input never panics.
    #[inline(always)]
    fn fill(&mut self) {
        if self.count < 32 {
            self.refill();
        }
    }
    #[inline(always)]
    fn refill(&mut self) {
        let word = if let Some((four, rest)) = self.all.split_first_chunk() {
            self.all = rest;
            u32::from_be_bytes(*four)
        } else {
            let mut buf = [0u8; 4];
            let n = self.all.len().min(4);
            if let Some(d) = buf.get_mut(..n) {
                d.copy_from_slice(&self.all[..n])
            }
            self.all = &[];
            u32::from_be_bytes(buf)
        };
        self.bits = self.bits << 32 | word as u64;
        self.count += 32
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
#[allow(dead_code)]
pub fn unpack(packed: &[u8]) -> Vec<u8> {
    let mut unpacked = vec![0; size_of(packed)];
    unpack_into(packed, &[], &mut unpacked);
    unpacked
}
/// The unpacked length written at the start of one packed block.
pub fn size_of(packed: &[u8]) -> usize {
    let mut b = Bits { all: packed, bits: 0, count: 0 };
    b.take(24)
}
/// Unpacks one block into `dst`. Copies may reach into `dict`, which is strictly disjoint from `dst` and precedes it.
pub fn unpack_into(packed: &[u8], dict: &[u8], dst: &mut [u8]) {
    let mut b = Bits { all: packed, bits: 0, count: 0 };
    let size = b.take(24);
    let mut lengths = [0; CODES + PLACES];
    for n in &mut lengths {
        *n = b.take(4);
    }
    let (codes, places) = (table(&lengths[..CODES]), table(&lengths[CODES..]));
    let end = size.min(dst.len());
    let dst = &mut dst[..end];
    let dlen = dict.len();
    let (mut at, mut back, mut back2) = (0usize, 1usize, 2usize);
    while at < end {
        let code = b.code(&codes);
        if code < 256 {
            dst[at] = code as u8;
            at += 1;
            continue;
        }
        let count = b.number(code - 256) + LEAST;
        // 0 reuses the last distance, 1 swaps the last two distances.
        let place = b.code(&places);
        if place == 1 {
            core::mem::swap(&mut back, &mut back2)
        } else if place > 1 {
            back2 = back;
            back = b.number(place - 2)
        }
        let stop = at.saturating_add(count).min(end);
        if back > 0 {
            if back <= at {
                for i in at..stop {
                    dst[i] = dst[i - back]
                }
            } else if back - at <= dlen {
                let mut src = dlen + at - back;
                for i in at..stop {
                    dst[i] = if src < dlen { dict[src] } else { dst[src - dlen] };
                    src += 1
                }
            }
        }
        at = stop
    }
}
fn u32_at(packed: &[u8], at: usize) -> usize {
    packed.get(at..).and_then(|b| b.first_chunk::<4>()).map_or(0, |b| u32::from_le_bytes(*b) as usize)
}
/// Header layout: image_len (4), count (1), prefix_end (4), hot_len (4),
/// then per block: start (4), len (4), packed_len (4).
pub const HEAD: usize = 13;
/// The unpacked length of a library with several blocks.
pub fn image_len(packed: &[u8]) -> usize {
    u32_at(packed, 0)
}
/// Where the member bytes start in the full image (including the 12-byte `stored::HEAD`), and how long hot members are.
#[cfg(target_arch = "wasm32")]
pub fn prefix_end(packed: &[u8]) -> usize {
    u32_at(packed, 5)
}
#[cfg(target_arch = "wasm32")]
pub fn hot_len(packed: &[u8]) -> usize {
    u32_at(packed, 9)
}
fn block_entry(packed: &[u8], i: usize) -> Option<(usize, usize, usize, usize)> {
    let n = packed.get(4).copied()? as usize;
    if i >= n {
        return None;
    }
    let head = HEAD.checked_add(i.checked_mul(12)?)?;
    if head.checked_add(12)? > packed.len() {
        return None;
    }
    let start = u32_at(packed, head);
    let len = u32_at(packed, head + 4);
    let packed_len = u32_at(packed, head + 8);
    let mut data = HEAD.checked_add(n.checked_mul(12)?)?;
    for k in 0..i {
        data = data.checked_add(u32_at(packed, HEAD + k * 12 + 8))?;
    }
    Some((start, len, data, packed_len))
}
/// Start and unpacked length of block `i`.
#[cfg(target_arch = "wasm32")]
pub fn block_bounds(packed: &[u8], i: usize) -> Option<(usize, usize)> {
    let (start, len, _, _) = block_entry(packed, i)?;
    Some((start, len))
}
/// Unpacks block `i` into `dst`, allowing copies from the disjoint preceding slice `dict`.
pub fn unpack_block(packed: &[u8], dict: &[u8], dst: &mut [u8], i: usize) {
    let Some((_, len, data, packed_len)) = block_entry(packed, i) else {
        return;
    };
    if len == 0 || dst.len() < len {
        return;
    }
    let Some(end) = data.checked_add(packed_len) else {
        return;
    };
    let Some(block) = packed.get(data..end) else {
        return;
    };
    if size_of(block) == len {
        unpack_into(block, dict, &mut dst[..len])
    }
}
/// Unpacks every block, for the native build and for the check in the build script.
pub fn unpack_all(packed: &[u8]) -> Vec<u8> {
    let total = image_len(packed);
    let mut image = vec![0; total];
    let n = packed.get(4).copied().unwrap_or(0) as usize;
    for i in 0..n {
        let Some((start, len, _, _)) = block_entry(packed, i) else {
            continue;
        };
        let Some(end) = start.checked_add(len) else {
            continue;
        };
        if end > total {
            continue;
        }
        let (head, tail) = image.split_at_mut(start);
        let dict = if i == HOT || i == COLD { &*head } else { &[] };
        unpack_block(packed, dict, &mut tail[..len], i)
    }
    image
}
/// Block numbers: the prefix every compilation reads, the members of the classes ordinary programs use,
/// the other members, the JDK names, the identifier table, and the error keys.
#[cfg(target_arch = "wasm32")]
pub const PREFIX: usize = 0;
pub const HOT: usize = 1;
pub const COLD: usize = 2;
#[cfg(target_arch = "wasm32")]
pub const JDK: usize = 3;
#[cfg(target_arch = "wasm32")]
pub const IDS: usize = 4;
#[cfg(target_arch = "wasm32")]
pub const KEYS: usize = 5;
