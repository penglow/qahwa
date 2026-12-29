//! Packs the library as `src/packed.rs` describes it, with the choice of copies that takes the fewest bits.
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
/// For each place, the longest copies: how long, and from how far back. The nearest one for each length.
fn copies(all: &[u8]) -> Vec<Vec<(usize, usize)>> {
    let longest = {
        let mut n = LEAST;
        while code(n + 1 - LEAST).0 < CODES - 256 {
            n += 1
        }
        n
    };
    let mut seen: HashMap<&[u8], Vec<usize>> = HashMap::new();
    let mut found = Vec::with_capacity(all.len());
    for i in 0..all.len() {
        let mut here = Vec::new();
        if let Some(start) = all.get(i..i + 3) {
            let places = seen.entry(start).or_default();
            let mut best = LEAST;
            for from in places.iter().rev().take(64) {
                let same = all[*from..].iter().zip(&all[i..]).take(longest).take_while(|(a, b)| a == b).count();
                if same > best {
                    best = same;
                    here.push((same, i - from))
                }
            }
            places.push(i)
        }
        found.push(here)
    }
    found
}
pub fn pack(all: &[u8]) -> Vec<u8> {
    let copies = copies(all);
    let mut codes = vec![8; CODES];
    let mut places = vec![6; PLACES];
    let mut steps: Vec<(usize, usize, usize)> = Vec::new();
    for _ in 0..5 {
        // For each place: the bits up to it, the length and distance of the last step, and the distance before the next.
        let mut best = vec![(usize::MAX, 0, 0, 1); all.len() + 1];
        best[0].0 = 0;
        // A code that is not in use yet can come up again.
        let cost = |l: usize| if l == 0 { LONGEST + 2 } else { l };
        for i in 0..all.len() {
            let (bits, _, _, back) = best[i];
            let mut offer = |bits: usize, count: usize, from: usize, back: usize| {
                if bits < best[i + count].0 {
                    best[i + count] = (bits, count, from, back)
                }
            };
            offer(bits + cost(codes[all[i] as usize]), 1, 0, back);
            let mut copy = |from: usize, least: usize, most: usize, place: usize| {
                for count in least..=most {
                    let (c, more) = code(count - LEAST);
                    offer(bits + place + cost(codes[256 + c]) + more, count, from, from)
                }
            };
            if back <= i {
                let most = copies.get(i).and_then(|c| c.last()).map_or(8, |c| c.0.max(8));
                let same = all[i - back..].iter().zip(&all[i..]).take(most).take_while(|(a, b)| a == b).count();
                copy(back, LEAST, same, cost(places[0]))
            }
            let mut least = LEAST + 1;
            for &(count, from) in &copies[i] {
                let (c, more) = code(from);
                copy(from, least, count, cost(places[1 + c]) + more);
                least = count + 1
            }
        }
        steps.clear();
        let mut i = all.len();
        while i > 0 {
            let (_, count, from, _) = best[i];
            i -= count;
            steps.push((i, count, from))
        }
        steps.reverse();
        let (mut used, mut far, mut back) = (vec![0; CODES], vec![0; PLACES], 1);
        for &(i, count, from) in &steps {
            if from == 0 {
                used[all[i] as usize] += 1;
                continue;
            }
            used[256 + code(count - LEAST).0] += 1;
            far[if from == back { 0 } else { 1 + code(from).0 }] += 1;
            back = from
        }
        (codes, places) = (lengths(&used), lengths(&far));
    }
    let mut out = Bits::default();
    out.put(all.len(), 24);
    codes.iter().chain(&places).for_each(|l| out.put(*l, 4));
    let (numbers, far) = (numbers(&codes), numbers(&places));
    let mut back = 1;
    for &(i, count, from) in &steps {
        if from == 0 {
            let b = all[i] as usize;
            out.put(numbers[b], codes[b]);
            continue;
        }
        let (c, more) = code(count - LEAST);
        out.put(numbers[256 + c], codes[256 + c]);
        out.put((count - LEAST) & ((1 << more) - 1), more);
        let (c, more) = if from == back { (0, 0) } else { (1 + code(from).0, code(from).1) };
        out.put(far[c], places[c]);
        out.put(from & ((1 << more) - 1), more);
        back = from
    }
    // The reader takes 32 bits at once.
    out.put(0, 63);
    assert!(unpack(&out.bytes) == all, "the packed library differs");
    out.bytes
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
#[derive(Default)]
struct Bits {
    bytes: Vec<u8>,
    rest: usize,
    count: usize,
}
impl Bits {
    fn put(&mut self, v: usize, n: usize) {
        for i in (0..n).rev() {
            self.rest = self.rest << 1 | v >> i & 1;
            self.count += 1;
            if self.count == 8 {
                self.bytes.push(self.rest as u8);
                (self.rest, self.count) = (0, 0)
            }
        }
    }
}
