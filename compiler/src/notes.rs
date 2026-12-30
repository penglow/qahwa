//! Annotation interfaces, the checks of their use, and receiver parameters.
use crate::check::*;
use crate::declare::Named;
use crate::errors::Error as E;
use crate::fold::*;
use crate::tok::*;
use crate::tree::*;

pub const T_TYPE: u32 = 1;
pub const T_FIELD: u32 = 2;
pub const T_METHOD: u32 = 4;
pub const T_PARAM: u32 = 8;
pub const T_CTOR: u32 = 16;
pub const T_LOCAL: u32 = 32;
pub const T_ANNOT: u32 = 64;
pub const T_TPARAM: u32 = 256;
pub const T_TYPE_USE: u32 = 512;
pub const T_RECORD: u32 = 1 << 11;
pub const T_TYPE_POS: u32 = 1 << 16;
pub const T_RECV: u32 = 1 << 17;
const ALL_DECL: u32 = 0xFFF ^ T_TYPE_USE;
const TO_TYPE: u32 = T_TYPE_POS;
const READY: u32 = 1 << 16;
const TARGET_MASK: u32 = 0xFFF;
const RET_SHIFT: u32 = 12;
const RET_CLASS: u32 = 1 << RET_SHIFT;
const RET_MASK: u32 = 3 << RET_SHIFT;
const DOC: u32 = 1 << 14;
const INH: u32 = 1 << 15;
const K_TARGET: u8 = 1;
const K_RET: u8 = 2;
const K_DOC: u8 = 3;
const K_INH: u8 = 4;
const K_REP: u8 = 5;
const K_OVERRIDE: u8 = 6;
const KSHIFT: u32 = 24;
// Metadata and kind of each annotation class that the library defines, in its order in lib/files.
const META: [u8; 33] = [
    0x40, 0x60, 1, 0x40, 0x60, 2, 0x40, 0x60, 3, 0x40, 0x60, 4, 0x40, 0x60, 5, 0x02, 0x40, 0, 0x04, 0x00, 6, 0xBF, 0x64, 0, 0xFF, 0x0D, 0, 0x14, 0x60, 8, 0x01, 0x60, 7,
];
pub fn is_type(k: u8) -> bool {
    (TyPrim..=Diamond).contains(&k)
}

impl Checker<'_, '_> {
    #[inline(never)]
    pub fn is_annotation(&self, c: u32) -> bool {
        self.classes.get(c as usize).is_some_and(|x| x.sort & IS_ANNOT != 0)
    }
    fn builtin(&self, c: u32) -> u8 {
        let x = &self.classes[c as usize];
        if x.library { (x.anno >> KSHIFT) as u8 } else { 0 }
    }
    pub fn annotation_class(&mut self) -> u32 {
        let pkg = self.p.names.id(b"java.lang.annotation");
        self.library_class(pkg, "Annotation")
    }
    pub fn notes_init(&mut self) {
        let mut k = 0;
        let mut c = 0;
        while c < self.classes.len() {
            let (lib, sort) = (self.classes[c].library, self.classes[c].sort);
            if lib && sort & IS_ANNOT != 0 && k * 3 + 2 < META.len() {
                let i = k * 3;
                self.classes[c].anno = META[i] as u32 | (META[i + 1] as u32) << 8 | (META[i + 2] as u32) << KSHIFT | READY;
                k += 1;
            }
            if lib && sort & (IS_ANNOT | IS_ENUM) != 0 {
                self.read(c as u32);
            }
            c += 1;
        }
    }
    fn class_of_ty(&self, t: Ty) -> u32 {
        match self.types.get(t as usize) {
            Some(Kind::Class(c)) | Some(Kind::Of(c, _)) => *c,
            _ => NONE,
        }
    }
    pub fn type_child(&self, n: usize) -> usize {
        let first = n + 1 - self.p.tree.size(n);
        let mut found = NOWHERE;
        let mut c = n - 1;
        loop {
            if c < first {
                return found;
            }
            if is_type(self.kind(c)) {
                found = c;
            }
            let start = c + 1 - self.p.tree.size(c);
            if start <= first {
                return found;
            }
            c = start - 1;
        }
    }
    fn type_place_of(&mut self, root: usize) -> usize {
        if root == NOWHERE {
            return 0;
        }
        let mut n = root;
        while self.kind(n) == TyArray {
            let c = self.type_child(n);
            if self.kind(c) != TyArray {
                break;
            }
            n = c;
        }
        if self.kind(n) == TyArray { self.tok(n) } else { self.type_place(n) }
    }
    fn one_note(&mut self, c: usize, place: u32, closest: bool) -> u8 {
        let first = self.p.tree.before_all(c);
        let t = self.type_of(first);
        if t == ERR {
            return 0;
        }
        let ac = self.class_of_ty(t);
        if ac == NONE || !self.is_annotation(ac) {
            self.error(E::Incompatible, self.type_place(first));
            return 0;
        }
        self.sym[c] = ac + 1;
        let kind = self.builtin(ac);
        let before = self.p.errors.len();
        let mut same = false;
        let mut j = 0;
        while j < self.notes.len() {
            if self.sym[self.notes[j]] == ac + 1 {
                same = true;
            }
            j += 1;
        }
        self.notes.push(c);
        self.meta(ac);
        let cont = self.classes[ac as usize].container;
        if same && cont == NONE {
            self.error(E::DuplicateAnnotation, self.tok(c));
        }
        if self.p.errors.len() == before {
            let lacks = self.unsupported;
            self.note_values(c, place, closest);
            if self.entering > 0 && (self.p.errors.len() > before || self.unsupported.is_some() && lacks.is_none()) {
                // It may need a constant that is not entered yet.
                self.p.errors.truncate(before);
                self.unsupported = lacks;
                self.late_notes.push((c, place, closest, self.env.clone()));
            }
        }
        if self.p.errors.len() == before { kind } else { 0 }
    }
    /// Checks the values of the annotation `c`, and whether it may stand at `place`.
    fn note_values(&mut self, c: usize, place: u32, closest: bool) {
        let ac = self.sym[c] - 1;
        let before = self.p.errors.len();
        self.check_elements(c, ac);
        if self.builtin(ac) == K_TARGET {
            self.target_repeats(c);
        }
        if self.p.errors.len() == before {
            let targets = self.meta(ac) & TARGET_MASK;
            if targets & (place & TARGET_MASK) == 0 && !(closest && targets & T_TYPE_USE != 0) {
                let e = if place & TO_TYPE != 0 && (place & T_RECV == 0 || targets & T_PARAM != 0) {
                    E::AnnotationHereToType
                } else {
                    E::AnnotationHere
                };
                self.error(e, self.tok(c));
            }
        }
    }
    /// All members are entered: checks the annotations again that had errors before.
    pub fn check_late_notes(&mut self) {
        let mut late = core::mem::take(&mut self.late_notes);
        for i in 0..late.len() {
            let (c, place, closest, env) = &mut late[i];
            let env = core::mem::replace(&mut self.env, core::mem::take(env));
            for n in self.p.tree.before_all(*c) + 1..*c {
                (self.ty[n], self.need[n], self.sym[n], self.marks[n], self.cst[n]) = (ERR, ERR, NONE, 0, 0)
            }
            self.note_values(*c, *place, *closest);
            self.env = env
        }
    }
    fn check_repeats(&mut self, place: u32, closest: bool) {
        let n = self.notes.len();
        if n < 2 {
            return;
        }
        let mut i = 0;
        while i < n {
            let c = self.notes[i];
            let ac = self.sym[c] - 1;
            let cont = self.classes[ac as usize].container;
            if cont != NONE {
                let (mut count, mut cont_node) = (0, NOWHERE);
                let mut j = 0;
                while j < n {
                    let q = self.notes[j];
                    let qc = self.sym[q] - 1;
                    if qc == ac {
                        if j < i {
                            count = 0;
                            break;
                        }
                        count += 1;
                    } else if qc == cont && cont_node == NOWHERE {
                        cont_node = q;
                    }
                    j += 1;
                }
                if count > 1 {
                    if cont_node != NOWHERE {
                        self.error(E::RepAndContainer, self.tok(cont_node));
                    } else {
                        let targets = self.meta(cont) & TARGET_MASK;
                        if targets & (place & TARGET_MASK) == 0 && !(closest && targets & T_TYPE_USE != 0) {
                            self.error(E::RepNotApplicable, self.tok(c));
                        }
                    }
                }
            }
            i += 1;
        }
    }
    pub fn check_repeatable(&mut self, ann: u32) {
        let node = self.classes[ann as usize].node;
        if node == NOWHERE || self.p.tree.size(node) <= 1 {
            return;
        }
        let mut at = NOWHERE;
        let first = node + 1 - self.p.tree.size(node);
        let mut c = node - 1;
        loop {
            if self.kind(c) == Anno && self.sym[c] != NONE && self.builtin(self.sym[c] - 1) == K_REP {
                at = self.tok(c);
                break;
            }
            let start = c + 1 - self.p.tree.size(c);
            if start <= first {
                break;
            }
            c = start - 1;
        }
        if at == NOWHERE {
            return;
        }
        let am = self.meta(ann);
        let cont = self.classes[ann as usize].container;
        if cont == NONE {
            return;
        }
        self.read(cont);
        let value_name = self.p.names.id(b"value");
        let vm = self.find_element(cont, value_name);
        let shape = if vm == NONE {
            Some(E::RepNoValue)
        } else if !matches!(self.types.get(self.methods[vm as usize].ret as usize), Some(Kind::Array(of)) if self.class_of_ty(*of) == ann) {
            Some(E::RepValueReturn)
        } else {
            let (a, b) = self.range(cont);
            let mut k = a;
            let mut bad = None;
            while k < b {
                if let Member::Method(m) = self.members[k]
                    && m != vm
                    && self.methods[m as usize].flags & HAS_DEFAULT == 0
                {
                    bad = Some(E::RepElemNonDefault);
                }
                k += 1;
            }
            bad
        };
        if let Some(e) = shape {
            self.error(e, at);
            return;
        }
        let cm = self.meta(cont);
        let eff = am & TARGET_MASK | if am & T_TYPE_USE != 0 { T_TYPE | T_ANNOT | T_TPARAM } else { 0 };
        let late = if (cm & RET_MASK) < (am & RET_MASK) {
            Some(E::RepRetention)
        } else if (cm & TARGET_MASK) & !eff != 0 {
            Some(E::RepTarget)
        } else if am & DOC != 0 && cm & DOC == 0 {
            Some(E::RepNotDocumented)
        } else if am & INH != 0 && cm & INH == 0 {
            Some(E::RepNotInherited)
        } else {
            None
        };
        if let Some(e) = late {
            self.lowered.push((e, self.p.toks.pos(at)));
        }
    }
    pub fn notes_of(&mut self, node: usize, place: u32, closest: bool) -> Option<usize> {
        if node == NOWHERE || self.p.tree.size(node) <= 1 || self.env.file >= self.library {
            return None;
        }
        let mut over = None;
        let before = self.p.errors.len();
        self.notes.clear();
        let (from, to) = self.open(node);
        let mut i = from;
        while i < to {
            let c = self.kids[i];
            let k = self.kind(c);
            if k == Anno {
                if self.one_note(c, place, closest) == K_OVERRIDE && over.is_none() {
                    over = Some(c);
                }
            } else if is_type(k) {
                break;
            }
            i += 1;
        }
        self.done(from);
        if self.p.errors.len() == before {
            self.check_repeats(place, closest);
        }
        over
    }
    pub fn type_notes(&mut self, node: usize) {
        if node == NOWHERE || self.p.tree.size(node) <= 1 || self.env.file >= self.library {
            return;
        }
        let split = matches!(self.kind(node), WildExt | WildSup);
        let (mut group, mut after) = (false, false);
        let (from, to) = self.open(node);
        let mut i = from;
        while i <= to {
            let is_anno = i < to && self.kind(self.kids[i]) == Anno;
            let past = is_anno && split && self.tok(self.kids[i]) > self.tok(node);
            if group && (!is_anno || (past && !after)) {
                self.check_repeats(T_TYPE_POS, true);
                group = false;
            }
            if is_anno {
                if !group {
                    self.notes.clear();
                    group = true;
                    after = past;
                }
                self.one_note(self.kids[i], T_TYPE_POS, true);
            }
            i += 1;
        }
        self.done(from);
    }
    pub fn inadmissible(&mut self, node: usize, mut tr: usize, place: u32) {
        if node == NOWHERE || tr == NOWHERE || self.env.file >= self.library {
            return;
        }
        while self.kind(tr) == TyArray {
            tr = self.type_child(tr);
            if tr == NOWHERE {
                return;
            }
        }
        let c = self.class_of_ty(self.ty[tr]);
        let mut at = self.tok(tr);
        if self.kind(tr) == TyArgs {
            tr = self.type_child(tr);
        } else {
            at = at.saturating_sub(1);
        }
        if tr == NOWHERE || self.kind(tr) != TyQual || c == NONE || (self.classes[c as usize].outer != NONE && self.classes[c as usize].flags & STAT == 0) {
            return;
        }
        let (from, to) = self.open(node);
        let mut i = from;
        while i < to {
            let a = self.kids[i];
            let k = self.kind(a);
            if k == Anno && self.sym[a] != NONE {
                let t = self.meta(self.sym[a] - 1) & TARGET_MASK;
                if t & (place & TARGET_MASK) == 0 && t & T_TYPE_USE != 0 {
                    self.error(E::TypeAnnotationInadmissible, at);
                }
            } else if is_type(k) {
                break;
            }
            i += 1;
        }
        self.done(from);
    }
    fn enum_ord(&mut self, e: usize) -> u32 {
        let mut s = self.sym.get(e).copied().unwrap_or(NONE);
        if s == NONE || s & crate::check::FIELD == 0 {
            let _ = self.known(e);
            s = self.sym.get(e).copied().unwrap_or(NONE);
        }
        if s == NONE || s & crate::check::FIELD == 0 {
            return 0;
        }
        let f = s & !crate::check::FIELD;
        let cls = self.fields[f as usize].class;
        f.saturating_sub(self.firsts(cls).0)
    }
    fn enum_mask(&mut self, v: usize) -> u32 {
        let mut mask = 0;
        if self.kind(v) != ArrayInit {
            return 1 << self.enum_ord(v);
        }
        if self.p.tree.size(v) > 1 {
            let (from, to) = self.open(v);
            let mut i = from;
            while i < to {
                mask |= 1 << self.enum_ord(self.kids[i]);
                i += 1;
            }
            self.done(from);
        }
        mask
    }
    pub fn meta(&mut self, class: u32) -> u32 {
        let a = self.classes[class as usize].anno;
        if a & READY != 0 {
            return a;
        }
        let node = self.classes[class as usize].node;
        let mut bits = ALL_DECL | RET_CLASS;
        if node != NOWHERE {
            let env = self.header_env(class, true);
            let old = core::mem::replace(&mut self.env, env);
            let first = node + 1 - self.p.tree.size(node);
            let mut c = node - 1;
            loop {
                if c < first {
                    break;
                }
                if self.kind(c) == Anno {
                    let ac = self.anno_type(c);
                    let kind = if ac == NONE { 0 } else { self.builtin(ac) };
                    match kind {
                        K_DOC => bits |= DOC,
                        K_INH => bits |= INH,
                        K_TARGET | K_RET | K_REP => {
                            if let Some(v) = self.member_value(c) {
                                if kind == K_TARGET {
                                    bits = bits & !TARGET_MASK | self.enum_mask(v) & TARGET_MASK;
                                } else if kind == K_RET {
                                    bits = bits & !RET_MASK | (self.enum_ord(v) & 3) << RET_SHIFT;
                                } else {
                                    let _ = self.known(v);
                                    if self.kind(v) == ClassLit {
                                        let t = self.sym.get(v).copied().unwrap_or(ERR);
                                        let c2 = self.class_of_ty(t);
                                        if c2 != NONE && self.is_annotation(c2) {
                                            self.classes[class as usize].container = c2;
                                        }
                                    }
                                }
                            }
                        }
                        _ => {}
                    }
                }
                let start = c + 1 - self.p.tree.size(c);
                if start <= first {
                    break;
                }
                c = start - 1;
            }
            self.env = old;
        }
        bits |= READY;
        self.classes[class as usize].anno = bits;
        bits
    }
    fn anno_type(&mut self, n: usize) -> u32 {
        let first = self.p.tree.before_all(n);
        let t = self.type_of(first);
        if t == ERR {
            return NONE;
        }
        let c = self.class_of_ty(t);
        if c == NONE || !self.is_annotation(c) {
            self.error(E::Incompatible, self.type_place(first));
            return NONE;
        }
        c
    }
    fn member_value(&mut self, n: usize) -> Option<usize> {
        let (from, to) = self.open(n);
        let mut found = None;
        let mut i = from + 1;
        while i < to {
            let k = self.kids[i];
            if self.kind(k) == AnnoPair {
                if self.p.names.get(self.word(self.tok(k))) == b"value" {
                    found = Some(k - 1);
                    break;
                }
            } else {
                found = Some(k);
                break;
            }
            i += 1;
        }
        self.done(from);
        found
    }
    fn find_element(&self, class: u32, name: u32) -> u32 {
        let mut m = self.method_of.get(name as usize).copied().unwrap_or(NONE);
        while m != NONE && self.methods[m as usize].class != class {
            m = self.methods[m as usize].next;
        }
        m
    }
    fn check_elements(&mut self, n: usize, ac: u32) {
        let value_name = self.p.names.id(b"value");
        let (from, to) = self.open(n);
        let single = to - from == 2 && self.kind(self.kids[from + 1]) != AnnoPair;
        let mut i = from + 1;
        while i < to {
            let c = self.kids[i];
            if self.kind(c) == AnnoPair {
                let name = self.word(self.tok(c));
                let m = self.find_element(ac, name);
                if m == NONE {
                    self.error(E::CannotResolveArgs, self.tok(c));
                } else {
                    let mut twice = false;
                    let mut s = from + 1;
                    while s < i {
                        let q = self.kids[s];
                        if self.kind(q) == AnnoPair && self.word(self.tok(q)) == name {
                            twice = true;
                            break;
                        }
                        s += 1;
                    }
                    if twice {
                        self.error(E::DuplicateMemberValue, self.tok(c));
                    } else {
                        let ret = self.methods[m as usize].ret;
                        self.check_value(c - 1, ret);
                    }
                }
            } else if single {
                let m = self.find_element(ac, value_name);
                if m == NONE {
                    self.error_at(E::CannotResolveArgs, c);
                } else {
                    let ret = self.methods[m as usize].ret;
                    self.check_value(c, ret);
                }
            } else {
                self.error_at(E::AnnotationMustBeNameValue, c);
            }
            i += 1;
        }
        let mut missing = 0;
        self.read(ac);
        let (a, b) = self.range(ac);
        let mut k = a;
        while k < b {
            if let Member::Method(m) = self.members[k] {
                let x = &self.methods[m as usize];
                let (has_default, name) = (x.flags & HAS_DEFAULT != 0, x.name);
                let mut has = has_default || single && name == value_name;
                let mut s = from + 1;
                while !has && s < to {
                    let q = self.kids[s];
                    if self.kind(q) == AnnoPair && self.word(self.tok(q)) == name {
                        has = true;
                    }
                    s += 1;
                }
                if !has {
                    missing += 1;
                }
            }
            k += 1;
        }
        self.done(from);
        if missing > 0 {
            let e = if missing > 1 { E::MissingDefaultValue1 } else { E::MissingDefaultValue };
            self.error(e, self.tok(n));
        }
    }
    fn is_class_ty(&mut self, t: Ty) -> bool {
        let c = self.class_of_ty(t);
        c != NONE && c == self.library_class(self.words.lang, "Class")
    }
    fn is_anno_ty(&self, t: Ty) -> bool {
        let c = self.class_of_ty(t);
        c != NONE && self.is_annotation(c)
    }
    fn enum_const(&self, n: usize) -> bool {
        matches!(self.kind(n), Name | NameLv | FieldGet)
            && self
                .sym
                .get(n)
                .is_some_and(|s| s & crate::check::FIELD != 0 && self.fields[(s & !crate::check::FIELD) as usize].flags & CONSTANT != 0)
    }
    fn check_value(&mut self, n: usize, ty: Ty) {
        if ty == ERR {
            return;
        }
        if let Some(Kind::Array(of)) = self.types.get(ty as usize).copied() {
            if self.kind(n) == ArrayInit {
                if self.p.tree.size(n) > 1 {
                    let (from, to) = self.open(n);
                    let mut i = from;
                    while i < to {
                        self.check_value(self.kids[i], of);
                        i += 1;
                    }
                    self.done(from);
                }
            } else {
                self.check_value(n, of);
            }
            return;
        }
        let kind = self.kind(n);
        let is_anno = self.is_anno_ty(ty);
        if kind == ArrayInit {
            self.error_at(E::AnnotationValueNotAllowable, n);
            return;
        }
        if kind == Anno {
            if !is_anno {
                self.error_at(E::AnnotationNotValidForType, n);
                return;
            }
            let expected = self.class_of_ty(ty);
            let ac = self.anno_type(n);
            if ac != NONE {
                self.sym[n] = ac + 1;
                if ac != expected {
                    self.error(E::Incompatible, self.type_place(self.p.tree.before_all(n)));
                } else {
                    self.check_elements(n, ac);
                }
            }
            return;
        }
        if is_anno {
            self.error_at(E::AnnotationMustBeAnnotation, n);
            return;
        }
        let start = n + 1 - self.p.tree.size(n);
        let mut i = start;
        while i <= n {
            if matches!(
                self.kind(i),
                Call | New | NewArray | Assign | AssignOp | PreInc | PostInc | Index | InstanceOf | Lambda | MethodRef | NewRef | SwitchExpr | This | Super
            ) {
                self.error_at(E::ExpressionNotAllowable, n);
                return;
            }
            i += 1;
        }
        let _ = self.known(n);
        if self.ty[n] == ERR || !self.fit(n, ty) {
            return;
        }
        let e = if self.is_class_ty(ty) {
            if kind == ClassLit { None } else { Some(E::AttributeMustBeConstant) }
        } else if matches!(self.types.get(ty as usize), Some(Kind::Class(c)) if self.is_enum(*c)) {
            if self.enum_const(n) { None } else { Some(E::EnumConstantRequired) }
        } else if self.value(n).is_none() {
            Some(E::AttributeMustBeConstant)
        } else {
            None
        };
        if let Some(e) = e {
            self.error_at(e, n);
        }
    }
    fn target_repeats(&mut self, n: usize) {
        if let Some(v) = self.member_value(n) {
            if self.kind(v) == ArrayInit && self.p.tree.size(v) > 1 {
                let mut seen = 0u32;
                let (from, to) = self.open(v);
                let mut i = from;
                while i < to {
                    let c = self.kids[i];
                    let s = self.sym.get(c).copied().unwrap_or(NONE);
                    if s != NONE && s & crate::check::FIELD != 0 {
                        let bit = 1 << self.enum_ord(c);
                        if seen & bit != 0 {
                            self.error_at(E::RepeatedTarget, c);
                        }
                        seen |= bit;
                    }
                    i += 1;
                }
                self.done(from);
            }
        }
    }
    fn clash(&mut self, class: u32, m: u32, node: usize) {
        let name = self.methods[m as usize].name;
        let annotation = self.annotation_class();
        self.read(OBJECT);
        if annotation != NONE {
            self.read(annotation);
        }
        let mut o = self.method_of[name as usize];
        while o != NONE {
            let x = &self.methods[o as usize];
            let (c, next) = (x.class, x.next);
            if o != m && (c == OBJECT || c == annotation) && x.flags & (PUB | PROT) != 0 && x.flags & FIN == 0 && self.same_signature(m, o, class) {
                self.error(E::AnnotationMemberClash, self.tok(node));
                return;
            }
            o = next;
        }
    }
    pub fn annotation_element(&mut self, m: u32) {
        let class = self.methods[m as usize].class;
        let node = self.methods[m as usize].node;
        if !self.is_annotation(class) || self.classes[class as usize].library || node == NOWHERE {
            return;
        }
        let ret = self.methods[m as usize].ret;
        let mut bad = false;
        if ret != ERR {
            let ok = match self.types.get(ret as usize) {
                Some(Kind::Array(of)) => !matches!(self.types.get(*of as usize), Some(Kind::Array(_))) && self.valid_elem(*of),
                _ => self.valid_elem(ret),
            };
            if !ok {
                let root = self.type_child(node);
                let at = self.type_place_of(root);
                self.error(E::InvalidAnnotationMemberType, at);
                bad = true;
            }
        }
        self.clash(class, m, node);
        if !bad && self.kind(node) == AnnoMethod && node > 0 {
            let def = node - 1;
            if self.kind(def) != Block {
                self.check_value(def, ret);
            }
        }
    }
    fn valid_elem(&mut self, t: Ty) -> bool {
        match self.types.get(t as usize).copied() {
            Some(Kind::Array(of)) => self.valid_elem(of),
            Some(Kind::Class(c)) => {
                c == self.library_class(self.words.lang, "String") || c == self.library_class(self.words.lang, "Class") || self.is_enum(c) || self.is_annotation(c)
            }
            Some(Kind::Of(c, _)) => c == self.library_class(self.words.lang, "Class"),
            Some(_) => primitive(t),
            None => false,
        }
    }
    /// Reports the first element whose type leads back to the annotation interface itself.
    pub fn annotation_cycles(&mut self, class: u32) {
        if !self.is_annotation(class) {
            return;
        }
        // The annotation interfaces found so far. Each is looked at once.
        let mut found = alloc::vec::Vec::new();
        let (a, b) = self.range(class);
        for i in a..b {
            let Member::Method(first) = self.members[i] else { continue };
            let (mut m, mut next) = (first, found.len());
            let mut rest = (0, 0);
            loop {
                if m != NONE {
                    let mut t = self.methods[m as usize].ret;
                    while let Some(Kind::Array(of)) = self.types.get(t as usize) {
                        t = *of
                    }
                    let c = self.class_of_ty(t);
                    if c == class {
                        self.error(E::CyclicAnnotationElement, self.tok(self.methods[first as usize].node));
                        return;
                    }
                    if self.is_annotation(c) && !found.contains(&c) {
                        found.push(c)
                    }
                }
                if rest.0 == rest.1 {
                    let Some(&c) = found.get(next) else { break };
                    next += 1;
                    self.read(c);
                    rest = self.range(c);
                    m = NONE;
                    continue;
                }
                m = if let Member::Method(m) = self.members[rest.0] { m } else { NONE };
                rest.0 += 1
            }
        }
    }
    pub fn receiver_param(&mut self, p: usize, class: u32, ctor: bool, stat: bool) {
        if class == NONE {
            return;
        }
        let tok = self.tok(p);
        let qualified = self.p.toks.kind(tok) == IDENT;
        let dot = tok + 1;
        let mut qual = NONE;
        let (mut err, mut at) = (None, tok);
        if qualified {
            match self.find_class(self.word(tok)) {
                Named::Class(q) => {
                    let mut c = class;
                    let mut hit_static = !ctor && stat;
                    while c != NONE && c != q {
                        hit_static |= self.classes[c as usize].flags & STAT != 0 || self.classes[c as usize].place.stat;
                        c = self.classes[c as usize].outer;
                    }
                    if c == NONE {
                        err = Some(E::NotEnclosing);
                        at = dot;
                    } else if hit_static {
                        err = Some(E::NonStatic);
                        at = dot;
                    } else {
                        qual = q;
                    }
                }
                Named::Wrong(e) => err = Some(e),
                _ => err = Some(E::CannotResolve),
            }
        } else if !ctor && stat {
            err = Some(E::NonStatic);
        }
        if err.is_none() {
            let tr = self.type_child(p);
            let outer = self.classes[class as usize].outer;
            let want = if ctor { outer } else { class };
            if ctor && outer == NONE {
                err = Some(E::ToplevelCtorReceiver);
            } else if tr != NOWHERE {
                let ty = self.type_of(tr);
                if ty != ERR && ty != self.this_type(want) {
                    err = Some(if ctor { E::IncorrectCtorReceiverType } else { E::IncorrectReceiverType });
                    at = self.type_place(tr);
                }
            }
            if err.is_none() && (if qualified { qual != want } else { ctor }) {
                err = Some(if ctor { E::IncorrectCtorReceiverName } else { E::IncorrectReceiverName });
                if qualified {
                    at = dot;
                }
            }
        }
        if let Some(e) = err {
            self.error(e, at);
        }
    }
    pub fn has_note(&self, n: usize, class: u32) -> Option<usize> {
        if n == NOWHERE || class == NONE || self.p.tree.size(n) <= 1 {
            return None;
        }
        let first = n + 1 - self.p.tree.size(n);
        let mut c = n - 1;
        loop {
            if self.kind(c) == Anno && self.sym.get(c).copied() == Some(class + 1) {
                return Some(c);
            }
            let start = c + 1 - self.p.tree.size(c);
            if start <= first {
                return None;
            }
            c = start - 1;
        }
    }
}
