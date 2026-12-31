// Measures packing ideas on the real unpacked library. See experiments/packing/README.md.
use std::collections::HashMap;

const LONGEST: usize = 11;
const CODES: usize = 256 + 18;
const PLACES: usize = 1 + 40;

fn code(v: usize) -> (usize, usize) {
    if v < 4 {
        return (v, 0);
    }
    let top = v.ilog2() as usize;
    (2 * top + (v >> (top - 1) & 1), top - 1)
}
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
fn copies(all: &[u8], cand: usize) -> Vec<Vec<(usize, usize)>> {
    let least = 2;
    let longest = {
        let mut n = least;
        while code(n + 1 - least).0 < CODES - 256 {
            n += 1
        }
        n
    };
    let mut seen: HashMap<&[u8], Vec<usize>> = HashMap::new();
    let mut seen2: HashMap<&[u8], Vec<usize>> = HashMap::new();
    let two = std::env::var_os("PACK_TWO").is_some();
    let mut found = Vec::with_capacity(all.len());
    for i in 0..all.len() {
        let mut here = Vec::new();
            let mut best = if std::env::var_os("PACK_LEN2").is_some() { least - 1 } else { least };
        if two {
            if let Some(start) = all.get(i..i + 2) {
                let places = seen2.entry(start).or_default();
                for from in places.iter().rev().take(cand) {
                    let same = all[*from..].iter().zip(&all[i..]).take(longest).take_while(|(a, b)| a == b).count();
                    if same > best {
                        best = same;
                        here.push((same, i - from))
                    }
                }
                places.push(i);
            }
        }
        if let Some(start) = all.get(i..i + 3) {
            let places = seen.entry(start).or_default();
            for from in places.iter().rev().take(cand) {
                let same = all[*from..].iter().zip(&all[i..]).take(longest).take_while(|(a, b)| a == b).count();
                if same > best || (std::env::var_os("PACK_LEN2").is_some() && same >= 2 && here.is_empty()) {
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

struct Config {
    cand: usize,
    contexts: usize,
    repeat: bool,
}
fn ctx_of(all: &[u8], i: usize, contexts: usize) -> usize {
    if contexts >= 100 {
        return LABELS.with(|l| l.borrow().get(i).copied().unwrap_or(0) as usize);
    }
    if i == 0 || contexts == 1 {
        return 0;
    }
    let b = all[i - 1];
    match contexts {
        2 => (b < 64) as usize,
        3 => {
            if b < 64 {
                0
            } else if b < 128 {
                1
            } else {
                2
            }
        }
        4 => {
            if b < 32 {
                0
            } else if b < 64 {
                1
            } else if b < 128 {
                2
            } else {
                3
            }
        }
        _ => 0,
    }
}
thread_local! {
    static LABELS: std::cell::RefCell<Vec<u8>> = const { std::cell::RefCell::new(Vec::new()) };
}
fn pack(all: &[u8], cfg: &Config) -> (usize, Vec<u8>) {
    let least = 2;
    let cp = copies(all, cfg.cand);
    let nctx = if cfg.contexts >= 100 { 4 } else { cfg.contexts };
    let mut codes = vec![vec![8usize; CODES]; nctx];
    let mut places = vec![6usize; PLACES];
    let mut steps: Vec<(usize, usize, usize)> = Vec::new();
    for _ in 0..5 {
        // best[i]: bits, count, from, back
        let mut best = vec![(usize::MAX, 0, 0, 1); all.len() + 1];
        best[0].0 = 0;
        for i in 0..all.len() {
            let (bits, _, _, back) = best[i];
            if bits == usize::MAX { continue; }
            let cost = |l: usize| if l == 0 { LONGEST + 2 } else { l };
            let ci = ctx_of(all, i, nctx);
            let mut offer = |bits: usize, count: usize, from: usize, back: usize, best: &mut Vec<(usize,usize,usize,usize)>| {
                if bits < best[i + count].0 {
                    best[i + count] = (bits, count, from, back)
                }
            };
            offer(bits + cost(codes[ci][all[i] as usize]), 1, 0, back, &mut best);
            let mut copy = |from: usize, l: usize, m: usize, place: usize, best: &mut Vec<(usize,usize,usize,usize)>| {
                for count in l..=m {
                    let (c, more) = code(count - least);
                    if 256 + c >= CODES { continue; }
                    offer(bits + place + cost(codes[ci][256 + c]) + more, count, from, from, best)
                }
            };
            if back <= i {
                let most = cp.get(i).and_then(|c| c.last()).map_or(8, |c| c.0.max(8));
                let same = all[i - back..].iter().zip(&all[i..]).take(most).take_while(|(a, b)| a == b).count();
                copy(back, least, same, cost(places[0]), &mut best)
            }
            let mut l = least + 1;
            for &(count, from) in &cp[i] {
                let (c, more) = code(from);
                copy(from, l, count, cost(places[1 + c]) + more, &mut best);
                l = count + 1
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
        let mut used = vec![vec![0usize; CODES]; nctx];
        let mut far = vec![0usize; PLACES];
        let mut back = 1;
        for &(i, count, from) in &steps {
            let ci = ctx_of(all, i, nctx);
            if from == 0 {
                used[ci][all[i] as usize] += 1;
                continue;
            }
            used[ci][256 + code(count - least).0] += 1;
            far[if from == back { 0 } else { 1 + code(from).0 }] += 1;
            back = from
        }
        for c in 0..nctx {
            codes[c] = lengths(&used[c]);
        }
        places = lengths(&far);
    }
    // exact bit count including table descriptions
    let mut bits = 24 + nctx * CODES * 4 + PLACES * 4;
    let mut used = vec![vec![0usize; CODES]; nctx];
    let mut far = vec![0usize; PLACES];
    let mut back = 1;
    for &(i, count, from) in &steps {
        let ci = ctx_of(all, i, nctx);
        if from == 0 {
            let b = all[i] as usize;
            bits += codes[ci][b];
            used[ci][b] += 1;
            continue;
        }
        let (c, more) = code(count - least);
        bits += codes[ci][256 + c] + more;
        used[ci][256 + c] += 1;
        let (c, more) = if from == back { (0, 0) } else { (1 + code(from).0, code(from).1) };
        bits += places[c] + more;
        far[c] += 1;
        back = from;
    }
    bits += 63;
    let bytes = (bits + 7) / 8;
    // verify codes nonzero for used symbols (sanity)
    for ci in 0..nctx {
        for s in 0..CODES {
            if used[ci][s] > 0 && codes[ci][s] == 0 {
                codes[ci][s] = 1;
            }
        }
    }
    for s in 0..PLACES {
        if far[s] > 0 && places[s] == 0 {
            places[s] = 1;
        }
    }
    (bytes, Vec::new())
}
fn main() {
    let args: Vec<String> = std::env::args().collect();
    let data = std::fs::read(&args[1]).unwrap();
    let cand = args.get(2).and_then(|s| s.parse().ok()).unwrap_or(64);
    let contexts = args.get(3).and_then(|s| s.parse().ok()).unwrap_or(1);
    if contexts >= 100 {
        let labels = std::fs::read(&args[4]).unwrap();
        LABELS.with(|l| *l.borrow_mut() = labels);
    }
    let (size, _) = pack(&data, &Config { cand, contexts, repeat: true });
    println!("raw {} cand {} contexts {} packed {} saving {} ({:.2}%)", data.len(), cand, contexts, size, 140461 - size as i64, 100.0 * (140461 - size as i64) as f64 / 140461.0);
}
