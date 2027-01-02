//! The WebAssembly types of a program: one group of structs, arrays and functions.
//!
//! An object is a struct with the number of its class, its hidden hash, and its fields, those of the
//! superclass first. In a packed class, the first field takes the place of the hash. A Java array is an
//! object with one field, the raw array. All arrays of references have one type; the class number tells
//! them apart.
use crate::check::*;
use crate::fold::*;
use crate::link::instance_fields;
use crate::names::Names;
use crate::wasm::*;
use alloc::vec::Vec;

/// How the elements of an array are stored: i8, i16, i32, i64, f32, f64, references.
pub type Store = usize;
pub const REFS: Store = 6;

pub enum Def {
    Class(u32),
    Raw(Store),
    Array(Store),
    /// An array of boxes of this class.
    Boxes(u32),
    /// An array of functions of this type.
    Functions(u32),
    /// Its bytes.
    Function(Vec<u8>),
}
#[derive(Default)]
pub struct Types {
    defs: Vec<Def>,
    keys: Names,
    /// The number of each function type, by key.
    functions: Vec<u32>,
    /// The numbers of classes, raw arrays and Java arrays, plus 1.
    classes: Vec<u32>,
    raw: [u32; 7],
    arrays: [u32; 7],
    /// By class, the type of the array with its shared boxes and the global that has it.
    pub shared: Vec<(u32, u32, u32)>,
    /// For each type, the class whose struct its values have: see `Links::lowest`.
    pub lowest: Vec<u32>,
    /// See `Links::packed`.
    pub packed: Vec<bool>,
    /// The fields that code sets after the object is made. The others never change, and an engine that knows that does
    /// not read them again after a call.
    pub changed: Vec<bool>,
}

pub fn storage(t: Ty) -> Store {
    match t {
        T_BYTE | T_BOOL => 0,
        T_SHORT | T_CHAR => 1,
        T_INT => 2,
        T_LONG => 3,
        T_FLOAT => 4,
        T_DOUBLE => 5,
        _ => REFS,
    }
}
/// The opcode that reads a field or element of type `t`: `plain`, or for narrow types the two after it,
/// which keep the sign or not.
pub fn reads(plain: u8, t: Ty) -> u8 {
    match t {
        T_BYTE | T_SHORT => plain + 1,
        T_BOOL | T_CHAR => plain + 2,
        _ => plain,
    }
}
impl Types {
    fn add(&mut self, d: Def) -> u32 {
        self.defs.push(d);
        self.defs.len() as u32 - 1
    }
    pub fn class(&mut self, c: &Checker, class: u32) -> u32 {
        if self.classes.is_empty() {
            self.classes.resize(c.classes.len(), 0)
        }
        if self.classes[class as usize] == 0 {
            let sup = c.classes[class as usize].sup;
            if sup != NONE {
                self.class(c, sup);
            }
            self.classes[class as usize] = self.add(Def::Class(class)) + 1
        }
        self.classes[class as usize] - 1
    }
    /// Does the first field have the place of the hidden hash?
    pub fn is_packed(&self, c: &Checker, mut class: u32) -> bool {
        while class != NONE && !self.packed[class as usize] {
            class = c.classes[class as usize].sup
        }
        class != NONE
    }
    /// The struct of a value of the type `t`, a class, interface or array.
    pub fn heap(&mut self, c: &Checker, t: Ty) -> u32 {
        match (self.lowest.get(t as usize), c.types.get(t as usize)) {
            // Also if none of this type is created: `T[]` can be `A[]` for the method and `B[]` for its caller.
            (_, Some(Kind::Array(of))) => self.array(c, storage(*of)),
            (Some(&NONE), _) => NOTHING,
            (Some(&k), _) => self.class(c, k),
            _ => self.class(c, OBJECT),
        }
    }
    pub fn raw(&mut self, s: Store) -> u32 {
        if self.raw[s] == 0 {
            self.raw[s] = self.add(Def::Raw(s)) + 1
        }
        self.raw[s] - 1
    }
    /// The array for the boxes of a class that all code shares, as its type and its global, which `make` adds.
    pub fn shared(&mut self, class: u32, make: impl FnOnce(u32) -> u32) -> (u32, u32) {
        for &(k, t, g) in &self.shared {
            if k == class {
                return (t, g);
            }
        }
        let t = self.add(Def::Boxes(class));
        let g = make(t);
        self.shared.push((class, t, g));
        (t, g)
    }
    pub fn functions(&mut self, t: u32) -> u32 {
        self.add(Def::Functions(t))
    }
    pub fn array(&mut self, c: &Checker, s: Store) -> u32 {
        if self.arrays[s] == 0 {
            self.class(c, OBJECT);
            self.arrays[s] = self.add(Def::Array(s)) + 1
        }
        self.arrays[s] - 1
    }
    pub fn function(&mut self, params: &[W], results: &[W]) -> u32 {
        let t = function_type(params, results);
        let i = self.keys.id(&t);
        if i as usize == self.functions.len() {
            let n = self.add(Def::Function(t));
            self.functions.push(n)
        }
        self.functions[i as usize]
    }
    /// The type of a variable of the Java type `t`.
    pub fn value(&mut self, c: &Checker, t: Ty) -> W {
        match t {
            ERR..=T_INT | T_BOOL | T_VOID => I32,
            T_LONG => I64,
            T_FLOAT => F32,
            T_DOUBLE => F64,
            T_NULL => NULLREF,
            _ => {
                REF | match c.types.get(t as usize) {
                    Some(Kind::Class(k)) if *k == c.trace => return EXTERNREF,
                    Some(Kind::Class(k)) if *k == c.chars => self.raw(1),
                    _ => self.heap(c, t),
                }
            }
        }
    }
    fn field(&mut self, c: &Checker, t: Ty, out: &mut Vec<u8>) {
        match storage(t) {
            0 => out.push(0x78),
            1 => out.push(0x77),
            _ => {
                let w = self.value(c, t);
                value_type(out, w)
            }
        }
        out.push(1);
    }
    pub fn section(&mut self, c: &Checker, out: &mut Vec<u8>) {
        // A class with no class below it is final, which makes type tests faster.
        let mut extended = alloc::vec![false; c.classes.len()];
        for x in &c.classes {
            if x.sup != NONE && !x.flags & FACE != 0 {
                extended[x.sup as usize] = true
            }
        }
        let object = self.class(c, OBJECT);
        let mut bytes = Vec::new();
        let mut i = 0;
        while i < self.defs.len() {
            match self.defs[i] {
                Def::Class(class) => {
                    let packed = self.is_packed(c, class);
                    let mut fields = List::default();
                    let mut chain = Vec::new();
                    let mut k = class;
                    while k != NONE {
                        chain.push(k);
                        k = c.classes[k as usize].sup
                    }
                    while let Some(k) = chain.pop() {
                        for f in instance_fields(c, k) {
                            self.field(c, c.fields[f as usize].ty, &mut fields.bytes);
                            // The place of the hidden hash can change in the superclass.
                            if !(fields.next() == 0 && packed || self.changed[f as usize]) {
                                *fields.bytes.last_mut().unwrap_or(&mut 0) = 0
                            }
                        }
                    }
                    let sup = c.classes[class as usize].sup;
                    let sup = if sup == NONE { None } else { Some(self.class(c, sup)) };
                    header(&mut bytes, !extended[class as usize] && class != OBJECT, sup);
                    unsigned(&mut bytes, fields.count + 2 - packed as u32);
                    bytes.extend_from_slice(if packed { &HEADER[..2] } else { &HEADER });
                    bytes.extend_from_slice(&fields.bytes);
                }
                Def::Raw(s) => {
                    bytes.push(0x5e);
                    let t = [T_BYTE, T_SHORT, T_INT, T_LONG, T_FLOAT, T_DOUBLE, T_OBJECT][s];
                    self.field(c, t, &mut bytes);
                }
                Def::Functions(t) => {
                    bytes.push(0x5e);
                    value_type(&mut bytes, SOLID | REF | t);
                    bytes.push(0);
                }
                Def::Boxes(class) => {
                    bytes.push(0x5e);
                    let box_type = self.class(c, class);
                    value_type(&mut bytes, REF | box_type);
                    bytes.push(1);
                }
                Def::Array(s) => {
                    let raw = self.raw(s);
                    header(&mut bytes, true, Some(object));
                    bytes.push(3);
                    bytes.extend_from_slice(&HEADER);
                    value_type(&mut bytes, REF | SOLID | raw);
                    bytes.push(0);
                }
                Def::Function(ref t) => bytes.extend_from_slice(t),
            }
            i += 1
        }
        let mut group = Vec::from([0x4e]);
        unsigned(&mut group, self.defs.len() as u32);
        group.extend_from_slice(&bytes);
        section(out, 1, &List { count: 1, bytes: group });
    }
}
/// The class number, which never changes, and the hidden hash.
const HEADER: [u8; 4] = [0x7f, 0, 0x7f, 1];
fn header(out: &mut Vec<u8>, last: bool, sup: Option<u32>) {
    out.push(if last { 0x4f } else { 0x50 });
    out.push(sup.is_some() as u8);
    if let Some(s) = sup {
        unsigned(out, s)
    }
    out.push(0x5f);
}
