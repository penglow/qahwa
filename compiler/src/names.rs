//! Interned names. An entry keeps its first and last eight bytes, so names of up to 16 bytes compare
//! without a loop and without calling memcmp.
use crate::lex::word as rd8;
use crate::tok::KEYWORDS;
use alloc::vec::Vec;

#[derive(Clone, Copy)]
struct Ent {
    head: u64,
    tail: u64,
    pos: u32,
    len: u32,
    hash: u32,
}
pub struct Names {
    table: Vec<u32>,
    ents: Vec<Ent>,
    text: Vec<u8>,
}

const K: u64 = 0x9E37_79B9_7F4A_7C15;
#[inline(always)]
fn mix(a: u64) -> u64 {
    let m = a.wrapping_mul(K);
    m ^ (m >> 32)
}

/// A table without any names.
impl Default for Names {
    fn default() -> Names {
        Names {
            table: alloc::vec![0; 64],
            ents: Vec::new(),
            text: Vec::new(),
        }
    }
}
impl Names {
    /// A table in which the id of each keyword is its token.
    pub fn new() -> Names {
        let mut n = Names {
            table: alloc::vec![0; 4096],
            ents: Vec::with_capacity(2048),
            text: Vec::with_capacity(16384),
        };
        // The padding lets the eight-byte loads run past the last word.
        let mut buf = [0u8; 512];
        let k = KEYWORDS.as_bytes();
        if let Some(d) = buf.get_mut(..k.len()) {
            d.copy_from_slice(k)
        }
        let mut p = 0;
        while p < k.len() {
            let mut e = p;
            while buf.get(e).is_some_and(|b| *b > b' ') {
                e += 1
            }
            n.intern(&buf, p, e);
            p = e + 1;
        }
        n
    }
    pub fn len(&self) -> usize {
        self.ents.len()
    }
    /// The id of bytes that are not in the source.
    pub fn id(&mut self, word: impl AsRef<[u8]>) -> u32 {
        self.id_of(word.as_ref())
    }
    #[inline(never)]
    fn id_of(&mut self, word: &[u8]) -> u32 {
        let len = word.len();
        let (mut head, mut tail) = (0u64, 0u64);
        if len <= 8 {
            let mut i = 0;
            while i < len {
                head |= (word[i] as u64) << (i * 8);
                i += 1
            }
        } else {
            head = rd8(word, 0);
            tail = rd8(word, len - 8)
        }
        let mut h = mix(head) ^ tail.rotate_left(23) ^ len as u64;
        let mut q = 8;
        while q + 8 < len {
            h = mix(h) ^ rd8(word, q);
            q += 8
        }
        let hash = mix(h) as u32;
        let mask = self.table.len() - 1;
        let mut i = hash as usize & mask;
        loop {
            let t = self.table.get(i).copied().unwrap_or(0);
            if t == 0 {
                return self.insert(word, 0, len, head, tail, hash, i);
            }
            if let Some(e) = self.ents.get(t as usize - 1)
                && e.head == head
                && e.tail == tail
                && e.len == len as u32
                && (len <= 16 || self.same(e, word, 0))
            {
                return t - 1;
            }
            i = (i + 1) & mask
        }
    }
    pub fn get(&self, id: u32) -> &[u8] {
        match self.ents.get(id as usize) {
            Some(e) => self.text.get(e.pos as usize..(e.pos + e.len) as usize).unwrap_or(&[]),
            None => &[],
        }
    }
    /// `src` must continue for eight bytes after `end`; the lexer pads it.
    #[inline(always)]
    pub fn intern(&mut self, src: &[u8], start: usize, end: usize) -> u32 {
        let len = end - start;
        let (head, tail);
        if len <= 8 {
            head = rd8(src, start) & (u64::MAX >> ((8 - len as u32) * 8 & 63));
            tail = 0;
        } else {
            head = rd8(src, start);
            tail = rd8(src, end - 8);
        }
        let mut h = mix(head) ^ tail.rotate_left(23) ^ len as u64;
        let mut q = start + 8;
        while q + 8 < end {
            h = mix(h) ^ rd8(src, q);
            q += 8;
        }
        let hash = mix(h) as u32;
        let mask = self.table.len() - 1;
        let mut i = hash as usize & mask;
        loop {
            let t = self.table.get(i).copied().unwrap_or(0);
            if t == 0 {
                return self.insert(src, start, len, head, tail, hash, i);
            }
            if let Some(e) = self.ents.get(t as usize - 1)
                && e.head == head
                && e.tail == tail
                && e.len == len as u32
                && (len <= 16 || self.same(e, src, start))
            {
                return t - 1;
            }
            i = (i + 1) & mask;
        }
    }
    #[inline(never)]
    fn same(&self, e: &Ent, src: &[u8], start: usize) -> bool {
        let n = e.len as usize;
        self.text.get(e.pos as usize..e.pos as usize + n) == src.get(start..start + n)
    }
    #[inline(never)]
    fn insert(&mut self, src: &[u8], start: usize, len: usize, head: u64, tail: u64, hash: u32, slot: usize) -> u32 {
        let id = self.ents.len() as u32;
        self.ents.push(Ent {
            head,
            tail,
            pos: self.text.len() as u32,
            len: len as u32,
            hash,
        });
        self.text.extend_from_slice(src.get(start..start + len).unwrap_or(&[]));
        if let Some(s) = self.table.get_mut(slot) {
            *s = id + 1
        }
        if self.ents.len() * 2 > self.table.len() {
            let mask = self.table.len() * 2 - 1;
            let mut t = alloc::vec![0u32; mask + 1];
            for k in 0..self.ents.len() {
                let e = &self.ents[k];
                let mut i = e.hash as usize & mask;
                while t.get(i).is_some_and(|x| *x != 0) {
                    i = (i + 1) & mask
                }
                if let Some(s) = t.get_mut(i) {
                    *s = k as u32 + 1
                }
            }
            self.table = t;
        }
        id
    }
}
