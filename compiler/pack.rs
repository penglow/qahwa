//! Packs the library as `src/packed.rs` describes it, with the choice of copies that takes the fewest bits.
//! Uses 2-byte and 3-byte match hashing and two remembered distances.
use crate::packed::*;
use std::collections::HashMap;

/// The code of a number, and how many bits follow it.
fn code(v: usize) -> (usize, usize) {
    if v < 4 {
        return (v, 0);
    }
    let top = v.ilog2() as usize;
    (2 * top + (v >> (top - 1) & 1), top - 1)
}
/// The lengths of the best codes for these counts, none longer than `LONGEST`.
fn lengths(counts: &[usize]) -> Vec<usize> {
    let mut counts = counts.to_vec();
    loop {
        let mut trees: Vec<(usize, Vec<usize>)> = counts.iter().enumerate().filter(|c| *c.1 > 0).map(|(i, c)| (*c, vec![i])).collect();
        let mut lengths = vec![0; counts.len()];
        if trees.is_empty() {
            return lengths;
        }
        while trees.len() > 1 {
            trees.sort_by(|a, b| b.cmp(a));
            let (a, b) = (trees.pop().unwrap(), trees.pop().unwrap());
            let both = [a.1, b.1].concat();
            both.iter().for_each(|i| lengths[*i] += 1);
            trees.push((a.0 + b.0, both))
        }
        if lengths.iter().all(|l| *l <= LONGEST) {
            return lengths;
        }
        counts.iter_mut().for_each(|c| *c = c.div_ceil(2))
    }
}
/// For each place from `base`, the longest copies (2+ bytes): how long, and from how far back.
fn copies(all: &[u8], base: usize, longest: usize, cand: usize) -> Vec<Vec<(usize, usize)>> {
    let mut seen2: HashMap<&[u8], Vec<usize>> = HashMap::new();
    let mut seen3: HashMap<&[u8], Vec<usize>> = HashMap::new();
    let mut found = vec![Vec::new(); all.len()];
    for i in 0..all.len() {
        let mut best = LEAST - 1;
        if let Some(start) = all.get(i..i + 2) {
            let places = seen2.entry(start).or_default();
            if i >= base {
                for place in places.iter().rev().take(cand.min(32)) {
                    let same = all[*place..].iter().zip(&all[i..]).take(longest).take_while(|(a, b)| a == b).count();
                    if same > best {
                        best = same;
                        found[i].push((same, i - place))
                    }
                }
            }
            places.push(i)
        }
        if let Some(start) = all.get(i..i + 3) {
            let places = seen3.entry(start).or_default();
            if i >= base {
                for place in places.iter().rev().take(cand) {
                    let same = all[*place..].iter().zip(&all[i..]).take(longest).take_while(|(a, b)| a == b).count();
                    if same > best {
                        best = same;
                        found[i].push((same, i - place))
                    }
                }
            }
            places.push(i)
        }
    }
    found
}
pub fn pack(all: &[u8]) -> Vec<u8> {
    pack_from(all, &[])
}
/// Packs `all` with the fast Huffman coder. Copies may also reach into `dict`, which is already unpacked before `all`.
pub fn pack_from(all: &[u8], dict: &[u8]) -> Vec<u8> {
    let mut data = Vec::with_capacity(dict.len() + all.len());
    data.extend_from_slice(dict);
    data.extend_from_slice(all);
    let base = dict.len();
    let longest = {
        let mut n = LEAST;
        while code(n + 1 - LEAST).0 < CODES - 256 {
            n += 1
        }
        n
    };
    let copies = copies(&data, base, longest, 256);
    pack_data(&data, base, copies)
}
fn pack_data(all: &[u8], base: usize, copies: Vec<Vec<(usize, usize)>>) -> Vec<u8> {
    let packed_len = all.len() - base;
    let mut codes = vec![8; CODES];
    let mut places = vec![6; PLACES];
    let mut steps: Vec<(usize, usize, usize)> = Vec::new();
    for _ in 0..5 {
        // For each place: bits up to it, count, distance, last distance, second-last distance.
        let mut best = vec![(usize::MAX, 0, 0, 1, 2); all.len() + 1];
        best[base].0 = 0;
        // A code that is not in use yet can come up again.
        let cost = |l: usize| if l == 0 { LONGEST + 2 } else { l };
        for i in base..all.len() {
            let (bits, _, _, back, back2) = best[i];
            if bits == usize::MAX {
                continue;
            }
            let mut offer = |bits: usize, count: usize, from: usize, back: usize, back2: usize| {
                if bits < best[i + count].0 {
                    best[i + count] = (bits, count, from, back, back2)
                }
            };
            offer(bits + cost(codes[all[i] as usize]), 1, 0, back, back2);
            let mut copy = |from: usize, least: usize, most: usize, place: usize, nb: usize, nb2: usize| {
                for count in least..=most {
                    let (c, more) = code(count - LEAST);
                    if 256 + c < CODES {
                        offer(bits + place + cost(codes[256 + c]) + more, count, from, nb, nb2)
                    }
                }
            };
            if back <= i {
                let most = copies.get(i).and_then(|c| c.last()).map_or(8, |c| c.0.max(8));
                let same = all[i - back..].iter().zip(&all[i..]).take(most).take_while(|(a, b)| a == b).count();
                if same >= LEAST {
                    copy(back, LEAST, same, cost(places[0]), back, back2)
                }
            }
            if back2 <= i && back2 != back {
                let most = copies.get(i).and_then(|c| c.last()).map_or(8, |c| c.0.max(8));
                let same = all[i - back2..].iter().zip(&all[i..]).take(most).take_while(|(a, b)| a == b).count();
                if same >= LEAST {
                    copy(back2, LEAST, same, cost(places[1]), back2, back)
                }
            }
            let mut least = LEAST;
            for &(count, from) in &copies[i] {
                if count < least {
                    continue;
                }
                let (c, more) = code(from);
                if 2 + c < PLACES {
                    copy(from, least, count, cost(places[2 + c]) + more, from, back)
                }
                least = count + 1
            }
        }
        steps.clear();
        let mut i = all.len();
        while i > base {
            let (_, count, from, _, _) = best[i];
            i -= count;
            steps.push((i, count, from))
        }
        steps.reverse();
        let (mut used, mut far, mut back, mut back2) = (vec![0; CODES], vec![0; PLACES], 1, 2);
        for &(i, count, from) in &steps {
            if from == 0 {
                used[all[i] as usize] += 1;
                continue;
            }
            used[256 + code(count - LEAST).0] += 1;
            if from == back {
                far[0] += 1
            } else if from == back2 {
                far[1] += 1;
                std::mem::swap(&mut back, &mut back2)
            } else {
                far[2 + code(from).0] += 1;
                back2 = back;
                back = from
            }
        }
        (codes, places) = (lengths(&used), lengths(&far))
    }
    let mut out = Bits::default();
    out.put(packed_len, 24);
    codes.iter().chain(&places).for_each(|l| out.put(*l, 4));
    let (numbers, far) = (numbers(&codes), numbers(&places));
    let (mut back, mut back2) = (1, 2);
    for &(i, count, from) in &steps {
        if from == 0 {
            let b = all[i] as usize;
            out.put(numbers[b], codes[b]);
            continue;
        }
        let (c, more) = code(count - LEAST);
        out.put(numbers[256 + c], codes[256 + c]);
        out.put(count - LEAST, more);
        if from == back {
            out.put(far[0], places[0]);
            continue;
        }
        if from == back2 {
            out.put(far[1], places[1]);
            std::mem::swap(&mut back, &mut back2);
            continue;
        }
        let (c, more) = code(from);
        out.put(far[2 + c], places[2 + c]);
        out.put(from, more);
        back2 = back;
        back = from
    }
    // The reader takes 32 bits at once.
    out.put(0, 32);
    out.put(0, 32);
    let mut dst = vec![0; packed_len];
    unpack_into(&out.bytes, &all[..base], &mut dst);
    assert!(dst == all[base..], "the packed library differs");
    out.bytes
}
fn put32(out: &mut Vec<u8>, n: usize) {
    out.extend_from_slice(&(n as u32).to_le_bytes())
}
/// Packs the joined library as six blocks: prefix, hot members, cold members, JDK names, identifiers, keys.
/// `prefix_end` is where the member bytes start in `image` (including the 12-byte offset header).
pub fn pack_library(image: &[u8], prefix_end: usize, hot_len: usize) -> Vec<u8> {
    let jdk = u32::from_le_bytes(image[0..4].try_into().unwrap()) as usize;
    let ids = u32::from_le_bytes(image[4..8].try_into().unwrap()) as usize;
    let keys = u32::from_le_bytes(image[8..12].try_into().unwrap()) as usize;
    let hot_end = prefix_end + hot_len;
    let ranges = [
        (0, prefix_end, 0),
        (prefix_end, hot_end, prefix_end),
        (hot_end, jdk, hot_end),
        (jdk, ids, 0),
        (ids, keys, 0),
        (keys, image.len(), 0),
    ];
    let mut packed_blocks = Vec::new();
    let mut entries = Vec::new();
    for (start, end, dict) in ranges {
        let start = start.min(image.len());
        let end = end.min(image.len()).max(start);
        let dict = dict.min(start);
        let block = pack_from(&image[start..end], &image[..dict]);
        entries.push((start, end - start, block.len()));
        packed_blocks.push(block)
    }
    let mut header = Vec::new();
    put32(&mut header, image.len());
    header.push(ranges.len() as u8);
    put32(&mut header, prefix_end);
    put32(&mut header, hot_len);
    for (start, len, packed_len) in entries {
        put32(&mut header, start);
        put32(&mut header, len);
        put32(&mut header, packed_len)
    }
    for block in packed_blocks {
        header.extend(block)
    }
    assert!(unpack_all(&header) == image, "the packed library differs");
    header
}
/// The bits of each code: they go up with the length, then with the code.
fn numbers(lengths: &[usize]) -> Vec<usize> {
    let mut numbers = vec![0; lengths.len()];
    let mut next = 0;
    for length in 1..=LONGEST {
        next <<= 1;
        for (i, _) in lengths.iter().enumerate().filter(|l| *l.1 == length) {
            numbers[i] = next;
            next += 1
        }
    }
    numbers
}
/// Writes bits, the highest of each byte first.
#[derive(Default)]
struct Bits {
    bytes: Vec<u8>,
    bits: u64,
    count: usize,
}
impl Bits {
    fn put(&mut self, v: usize, n: usize) {
        self.bits = self.bits << n | (v & ((1 << n) - 1)) as u64;
        self.count += n;
        while self.count >= 8 {
            self.count -= 8;
            self.bytes.push((self.bits >> self.count) as u8)
        }
    }
}
