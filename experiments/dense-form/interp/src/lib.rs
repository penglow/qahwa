#![cfg_attr(not(test), no_std)]
#![feature(explicit_tail_calls)]

use core::panic::PanicInfo;
#[panic_handler]
fn panic(_: &PanicInfo) -> ! { core::arch::wasm32::unreachable() }

const DATA_BASE: i32 = 0x40000;

#[inline(always)]
unsafe fn r16(p: *const u8) -> u32 { *p as u32 | ((*p.add(1) as u32) << 8) }
#[inline(always)]
unsafe fn r32(p: *const u8) -> u32 { core::ptr::read_unaligned(p as *const u32) }
#[inline(always)]
unsafe fn ld32(addr: i32) -> i32 { core::ptr::read_unaligned(addr as *const i32) }
#[inline(always)]
unsafe fn st32(addr: i32, v: i32) { core::ptr::write_unaligned(addr as *mut i32, v) }
#[inline(always)]
unsafe fn ld8(addr: i32) -> i32 { core::ptr::read_volatile(addr as *const u8) as i32 }
#[inline(always)]
unsafe fn st8(addr: i32, v: i32) { core::ptr::write_volatile(addr as *mut u8, v as u8) }

#[inline(never)]
extern "C" fn helper_i32_a(target: i32, _a: i32, _b: i32) -> i32 {
    if target == 303 { 0 } else { DATA_BASE + ((target & 63) * 4) }
}
#[inline(never)]
extern "C" fn helper_i32_b(target: i32, _a: i32, _b: i32) -> i32 {
    if target == 9999 { unsafe { core::ptr::write_volatile(DATA_BASE as *mut i32, 1) }; }
    if target == 303 { 0 } else { DATA_BASE + ((target & 63) * 4) }
}
#[inline(never)]
extern "C" fn helper_void_a(target: i32, _a: i32, _b: i32) {
    if target == 9998 { unsafe { core::ptr::write_volatile(DATA_BASE as *mut i32, 1) }; }
}
#[inline(never)]
extern "C" fn helper_void_b(target: i32, _a: i32, _b: i32) {
    if target == 9999 { unsafe { core::ptr::write_volatile(DATA_BASE as *mut i32, 1) }; }
}
static TABLE_I32: [extern "C" fn(i32, i32, i32) -> i32; 2] = [helper_i32_a, helper_i32_b];
static TABLE_VOID: [extern "C" fn(i32, i32, i32); 2] = [helper_void_a, helper_void_b];

#[inline(always)]
unsafe fn cmp_op(kind: u8, a: i32, b: i32) -> bool {
    match kind {
        15 => a == b,
        16 => a != b,
        17 => (a as u32) < (b as u32),
        18 => (a as u32) > (b as u32),
        _ => false,
    }
}

#[inline(always)]
unsafe fn arith_op(op: u8, a: i32, b: i32) -> i32 {
    match op {
        9 => a.wrapping_add(b),
        10 => a.wrapping_sub(b),
        11 => a | b,
        12 => a & b,
        13 => a ^ b,
        14 => a.wrapping_shl(b as u32),
        15 => if a == b { 1 } else { 0 },
        16 => if a != b { 1 } else { 0 },
        17 => if (a as u32) < (b as u32) { 1 } else { 0 },
        18 => if (a as u32) > (b as u32) { 1 } else { 0 },
        _ => 0,
    }
}

#[inline(always)]
unsafe fn copy_locals(frame: *mut i32, init: *const i32) {
    let mut k = 0usize;
    while k < 8 {
        *frame.add(k) = *init.add(k);
        k += 1;
    }
}

// ---------------- (1) stack machine, match ----------------
#[cfg(feature = "stack")]
#[no_mangle]
pub unsafe extern "C" fn run(prog: *const u8, frame: *mut i32, stack: *mut i32, init: *const i32, iters: u32) -> i32 {
    let mut it = 0u32;
    while it < iters {
        copy_locals(frame, init);
        let mut pc = prog;
        let mut sp = stack;
        loop {
            let op = *pc; pc = pc.add(1);
            match op {
                0 => break,
                1 => { let i = *pc as usize; pc = pc.add(1); *sp = *frame.add(i); sp = sp.add(1); }
                2 => { let i = *pc as usize; pc = pc.add(1); sp = sp.sub(1); *frame.add(i) = *sp; }
                3 => { let i = *pc as usize; pc = pc.add(1); *frame.add(i) = *sp.sub(1); }
                4 => { let v = r32(pc) as i32; pc = pc.add(4); *sp = v; sp = sp.add(1); }
                5 => { let off = r16(pc) as i32; pc = pc.add(2); let a = *sp.sub(1); *sp.sub(1) = ld32(a.wrapping_add(off)); }
                6 => { let off = r16(pc) as i32; pc = pc.add(2); let a = *sp.sub(1); *sp.sub(1) = ld8(a.wrapping_add(off)); }
                7 => { let off = r16(pc) as i32; pc = pc.add(2); let v = *sp.sub(1); let a = *sp.sub(2); sp = sp.sub(2); st32(a.wrapping_add(off), v); }
                8 => { let off = r16(pc) as i32; pc = pc.add(2); let v = *sp.sub(1); let a = *sp.sub(2); sp = sp.sub(2); st8(a.wrapping_add(off), v); }
                9..=18 => { let b = *sp.sub(1); let a = *sp.sub(2); sp = sp.sub(1); *sp.sub(1) = arith_op(op, a, b); }
                19 => { let t = r16(pc) as usize; pc = prog.add(t); }
                20 => { let t = r16(pc) as usize; pc = pc.add(2); let c = *sp.sub(1); sp = sp.sub(1); if c != 0 { pc = prog.add(t); } }
                21 => { let t = r16(pc) as usize; pc = pc.add(2); let c = *sp.sub(1); sp = sp.sub(1); if c == 0 { pc = prog.add(t); } }
                22 => {
                    let kind = *pc as usize & 1; pc = pc.add(1);
                    let target = r16(pc) as i32; pc = pc.add(2);
                    let b = *sp.sub(1); let a = *sp.sub(2); sp = sp.sub(2);
                    if kind == 0 { TABLE_VOID[kind](target, a, b); }
                    else { *sp = TABLE_I32[kind](target, a, b); sp = sp.add(1); }
                }
                _ => break,
            }
        }
        it += 1;
    }
    0
}

// ---------------- (2) stack machine with pairs ----------------
#[cfg(feature = "pairs")]
#[no_mangle]
pub unsafe extern "C" fn run(prog: *const u8, frame: *mut i32, stack: *mut i32, init: *const i32, iters: u32) -> i32 {
    let mut it = 0u32;
    while it < iters {
        copy_locals(frame, init);
        let mut pc = prog;
        let mut sp = stack;
        loop {
            let op = *pc; pc = pc.add(1);
            match op {
                0 => break,
                1 => { let i = *pc as usize; pc = pc.add(1); *sp = *frame.add(i); sp = sp.add(1); }
                2 => { let i = *pc as usize; pc = pc.add(1); sp = sp.sub(1); *frame.add(i) = *sp; }
                3 => { let i = *pc as usize; pc = pc.add(1); *frame.add(i) = *sp.sub(1); }
                4 => { let v = r32(pc) as i32; pc = pc.add(4); *sp = v; sp = sp.add(1); }
                5 => { let off = r16(pc) as i32; pc = pc.add(2); let a = *sp.sub(1); *sp.sub(1) = ld32(a.wrapping_add(off)); }
                6 => { let off = r16(pc) as i32; pc = pc.add(2); let a = *sp.sub(1); *sp.sub(1) = ld8(a.wrapping_add(off)); }
                7 => { let off = r16(pc) as i32; pc = pc.add(2); let v = *sp.sub(1); let a = *sp.sub(2); sp = sp.sub(2); st32(a.wrapping_add(off), v); }
                8 => { let off = r16(pc) as i32; pc = pc.add(2); let v = *sp.sub(1); let a = *sp.sub(2); sp = sp.sub(2); st8(a.wrapping_add(off), v); }
                9..=18 => { let b = *sp.sub(1); let a = *sp.sub(2); sp = sp.sub(1); *sp.sub(1) = arith_op(op, a, b); }
                19 => { let t = r16(pc) as usize; pc = prog.add(t); }
                20 => { let t = r16(pc) as usize; pc = pc.add(2); let c = *sp.sub(1); sp = sp.sub(1); if c != 0 { pc = prog.add(t); } }
                21 => { let t = r16(pc) as usize; pc = pc.add(2); let c = *sp.sub(1); sp = sp.sub(1); if c == 0 { pc = prog.add(t); } }
                22 => {
                    let kind = *pc as usize & 1; pc = pc.add(1);
                    let target = r16(pc) as i32; pc = pc.add(2);
                    let b = *sp.sub(1); let a = *sp.sub(2); sp = sp.sub(2);
                    if kind == 0 { TABLE_VOID[kind](target, a, b); }
                    else { *sp = TABLE_I32[kind](target, a, b); sp = sp.add(1); }
                }
                30 => { let a = *pc as usize; let b = *pc.add(1) as usize; pc = pc.add(2); *sp = *frame.add(a); *sp.add(1) = *frame.add(b); sp = sp.add(2); }
                31 => { let a = *pc as usize; let v = r32(pc.add(1)) as i32; pc = pc.add(5); *sp = *frame.add(a); *sp.add(1) = v; sp = sp.add(2); }
                32 => { let a = *pc as usize; let off = r16(pc.add(1)) as i32; pc = pc.add(3); *sp = ld32((*frame.add(a)).wrapping_add(off)); sp = sp.add(1); }
                33 => { let a = *pc as usize; let off = r16(pc.add(1)) as i32; pc = pc.add(3); *sp = ld8((*frame.add(a)).wrapping_add(off)); sp = sp.add(1); }
                34 | 35 => {
                    let kind = *pc; let t = r16(pc.add(1)) as usize; pc = pc.add(3);
                    let b = *sp.sub(1); let a = *sp.sub(2); sp = sp.sub(2);
                    let c = cmp_op(kind, a, b);
                    if (op == 34 && c) || (op == 35 && !c) { pc = prog.add(t); }
                }
                _ => break,
            }
        }
        it += 1;
    }
    0
}

// ---------------- (3) register form ----------------
#[cfg(feature = "regs")]
#[no_mangle]
pub unsafe extern "C" fn run(prog: *const u8, frame: *mut i32, _stack: *mut i32, init: *const i32, iters: u32) -> i32 {
    let mut it = 0u32;
    while it < iters {
        copy_locals(frame, init);
        let mut ip = 0usize;
        loop {
            let base = prog.add(ip << 3);
            let op = *base;
            let dst = *base.add(1) as usize;
            let a = *base.add(2) as usize;
            let b = *base.add(3) as usize;
            let imm = r32(base.add(4));
            match op {
                0 => break,
                4 => { *frame.add(dst) = imm as i32; ip += 1; }
                36 => { *frame.add(dst) = *frame.add(a); ip += 1; }
                5 => { *frame.add(dst) = ld32((*frame.add(a)).wrapping_add(imm as i32)); ip += 1; }
                6 => { *frame.add(dst) = ld8((*frame.add(a)).wrapping_add(imm as i32)); ip += 1; }
                7 => { st32((*frame.add(a)).wrapping_add(imm as i32), *frame.add(b)); ip += 1; }
                8 => { st8((*frame.add(a)).wrapping_add(imm as i32), *frame.add(b)); ip += 1; }
                9..=18 => { *frame.add(dst) = arith_op(op, *frame.add(a), *frame.add(b)); ip += 1; }
                19 => { ip = imm as usize; }
                20 => { if *frame.add(a) != 0 { ip = imm as usize; } else { ip += 1; } }
                21 => { if *frame.add(a) == 0 { ip = imm as usize; } else { ip += 1; } }
                22 => {
                    let k = ((imm as usize) ^ a ^ b) & 1;
                    *frame.add(dst) = TABLE_I32[k](imm as i32, *frame.add(a), *frame.add(b));
                    ip += 1;
                }
                23 => {
                    let k = ((imm as usize) ^ a ^ b) & 1;
                    TABLE_VOID[k](imm as i32, *frame.add(a), *frame.add(b));
                    ip += 1;
                }
                _ => break,
            }
        }
        it += 1;
    }
    0
}

// ---------------- (4) table dispatch ----------------
#[cfg(any(feature = "dispatch_loop", feature = "dispatch_tail"))]
#[repr(C)]
struct State {
    pc: *const u8,
    sp: *mut i32,
    frame: *mut i32,
    prog: *const u8,
    done: i32,
}

#[cfg(feature = "dispatch_loop")]
macro_rules! next { ($st:expr) => { return } }
#[cfg(feature = "dispatch_tail")]
macro_rules! next { ($st:expr) => { become dispatch($st) } }

#[cfg(any(feature = "dispatch_loop", feature = "dispatch_tail"))]
unsafe extern "C" fn h_ret(st: *mut State) {
    #[cfg(feature = "dispatch_loop")]
    { (*st).done = 1; }
    let _ = st;
}
#[cfg(any(feature = "dispatch_loop", feature = "dispatch_tail"))]
unsafe extern "C" fn h_local_get(st: *mut State) {
    let s = &mut *st;
    let i = *s.pc as usize; s.pc = s.pc.add(1);
    *s.sp = *s.frame.add(i); s.sp = s.sp.add(1);
    next!(st);
}
#[cfg(any(feature = "dispatch_loop", feature = "dispatch_tail"))]
unsafe extern "C" fn h_local_set(st: *mut State) {
    let s = &mut *st;
    let i = *s.pc as usize; s.pc = s.pc.add(1);
    s.sp = s.sp.sub(1); *s.frame.add(i) = *s.sp;
    next!(st);
}
#[cfg(any(feature = "dispatch_loop", feature = "dispatch_tail"))]
unsafe extern "C" fn h_local_tee(st: *mut State) {
    let s = &mut *st;
    let i = *s.pc as usize; s.pc = s.pc.add(1);
    *s.frame.add(i) = *s.sp.sub(1);
    next!(st);
}
#[cfg(any(feature = "dispatch_loop", feature = "dispatch_tail"))]
unsafe extern "C" fn h_const(st: *mut State) {
    let s = &mut *st;
    let v = r32(s.pc) as i32; s.pc = s.pc.add(4);
    *s.sp = v; s.sp = s.sp.add(1);
    next!(st);
}
#[cfg(any(feature = "dispatch_loop", feature = "dispatch_tail"))]
unsafe extern "C" fn h_load32(st: *mut State) {
    let s = &mut *st; let off = r16(s.pc) as i32; s.pc = s.pc.add(2);
    let a = *s.sp.sub(1); *s.sp.sub(1) = ld32(a.wrapping_add(off));
    next!(st);
}
#[cfg(any(feature = "dispatch_loop", feature = "dispatch_tail"))]
unsafe extern "C" fn h_load8(st: *mut State) {
    let s = &mut *st; let off = r16(s.pc) as i32; s.pc = s.pc.add(2);
    let a = *s.sp.sub(1); *s.sp.sub(1) = ld8(a.wrapping_add(off));
    next!(st);
}
#[cfg(any(feature = "dispatch_loop", feature = "dispatch_tail"))]
unsafe extern "C" fn h_store32(st: *mut State) {
    let s = &mut *st; let off = r16(s.pc) as i32; s.pc = s.pc.add(2);
    let v = *s.sp.sub(1); let a = *s.sp.sub(2); s.sp = s.sp.sub(2); st32(a.wrapping_add(off), v);
    next!(st);
}
#[cfg(any(feature = "dispatch_loop", feature = "dispatch_tail"))]
unsafe extern "C" fn h_store8(st: *mut State) {
    let s = &mut *st; let off = r16(s.pc) as i32; s.pc = s.pc.add(2);
    let v = *s.sp.sub(1); let a = *s.sp.sub(2); s.sp = s.sp.sub(2); st8(a.wrapping_add(off), v);
    next!(st);
}
#[cfg(any(feature = "dispatch_loop", feature = "dispatch_tail"))]
unsafe extern "C" fn h_arith(st: *mut State) {
    let s = &mut *st;
    let op = *s.pc.sub(1);
    let b = *s.sp.sub(1); let a = *s.sp.sub(2); s.sp = s.sp.sub(1); *s.sp.sub(1) = arith_op(op, a, b);
    next!(st);
}
#[cfg(any(feature = "dispatch_loop", feature = "dispatch_tail"))]
unsafe extern "C" fn h_jmp(st: *mut State) {
    let s = &mut *st; let t = r16(s.pc) as usize; s.pc = s.prog.add(t);
    next!(st);
}
#[cfg(any(feature = "dispatch_loop", feature = "dispatch_tail"))]
unsafe extern "C" fn h_br_if(st: *mut State) {
    let s = &mut *st; let t = r16(s.pc) as usize; s.pc = s.pc.add(2);
    let c = *s.sp.sub(1); s.sp = s.sp.sub(1);
    if c != 0 { s.pc = s.prog.add(t); }
    next!(st);
}
#[cfg(any(feature = "dispatch_loop", feature = "dispatch_tail"))]
unsafe extern "C" fn h_br_ifz(st: *mut State) {
    let s = &mut *st; let t = r16(s.pc) as usize; s.pc = s.pc.add(2);
    let c = *s.sp.sub(1); s.sp = s.sp.sub(1);
    if c == 0 { s.pc = s.prog.add(t); }
    next!(st);
}
#[cfg(any(feature = "dispatch_loop", feature = "dispatch_tail"))]
unsafe extern "C" fn h_call(st: *mut State) {
    let s = &mut *st;
    let kind = *s.pc as usize & 1; s.pc = s.pc.add(1);
    let target = r16(s.pc) as i32; s.pc = s.pc.add(2);
    let b = *s.sp.sub(1); let a = *s.sp.sub(2); s.sp = s.sp.sub(2);
    if kind == 0 { TABLE_VOID[kind](target, a, b); }
    else { *s.sp = TABLE_I32[kind](target, a, b); s.sp = s.sp.add(1); }
    next!(st);
}
#[cfg(any(feature = "dispatch_loop", feature = "dispatch_tail"))]
unsafe extern "C" fn h_arith_guard(st: *mut State) {
    // unused slot
    next!(st);
}

#[cfg(any(feature = "dispatch_loop", feature = "dispatch_tail"))]
static HANDLERS: [unsafe extern "C" fn(*mut State); 32] = [
    h_ret, h_local_get, h_local_set, h_local_tee, h_const, h_load32, h_load8, h_store32,
    h_store8, h_arith, h_arith, h_arith, h_arith, h_arith, h_arith, h_arith,
    h_arith, h_arith, h_arith, h_jmp, h_br_if, h_br_ifz, h_call, h_ret,
    h_arith_guard, h_arith_guard, h_arith_guard, h_arith_guard, h_arith_guard, h_arith_guard, h_arith_guard, h_arith_guard,
];

#[cfg(feature = "dispatch_tail")]
unsafe extern "C" fn dispatch(st: *mut State) {
    let op = *(*st).pc as usize;
    (*st).pc = (*st).pc.add(1);
    let f = HANDLERS[op & 31];
    become f(st);
}

#[cfg(any(feature = "dispatch_loop", feature = "dispatch_tail"))]
#[no_mangle]
pub unsafe extern "C" fn run(prog: *const u8, frame: *mut i32, stack: *mut i32, init: *const i32, iters: u32) -> i32 {
    let mut it = 0u32;
    while it < iters {
        copy_locals(frame, init);
        let mut st = State { pc: prog, sp: stack, frame, prog, done: 0 };
        loop {
            #[cfg(feature = "dispatch_loop")]
            {
                let op = *st.pc as usize;
                st.pc = st.pc.add(1);
                let f = HANDLERS[op & 31];
                f(&mut st);
                if st.done != 0 { break; }
            }
            #[cfg(feature = "dispatch_tail")]
            {
                dispatch(&mut st);
                break;
            }
        }
        it += 1;
    }
    0
}

// ---------------- call costs ----------------
#[cfg(feature = "calls")]
mod calls {
    const PROG_BASE: usize = 0x20000;
    const FRAME_PTR: usize = 0x30000;
    const STACK_PTR: usize = 0x31000;

    #[inline(never)]
    pub unsafe extern "C" fn exec_once(prog: *const u8, frame: *mut i32, stack: *mut i32) -> i32 {
        let mut pc = prog;
        let mut sp = stack;
        loop {
            let op = *pc; pc = pc.add(1);
            match op {
                0 => return 0,
                1 => { let i = *pc as usize; pc = pc.add(1); *sp = *frame.add(i); sp = sp.add(1); }
                2 => { let i = *pc as usize; pc = pc.add(1); sp = sp.sub(1); *frame.add(i) = *sp; }
                3 => { let i = *pc as usize; pc = pc.add(1); *frame.add(i) = *sp.sub(1); }
                4 => { let v = super::r32(pc) as i32; pc = pc.add(4); *sp = v; sp = sp.add(1); }
                5 => { let off = super::r16(pc) as i32; pc = pc.add(2); let a = *sp.sub(1); *sp.sub(1) = super::ld32(a.wrapping_add(off)); }
                6 => { let off = super::r16(pc) as i32; pc = pc.add(2); let a = *sp.sub(1); *sp.sub(1) = super::ld8(a.wrapping_add(off)); }
                7 => { let off = super::r16(pc) as i32; pc = pc.add(2); let v = *sp.sub(1); let a = *sp.sub(2); sp = sp.sub(2); super::st32(a.wrapping_add(off), v); }
                8 => { let off = super::r16(pc) as i32; pc = pc.add(2); let v = *sp.sub(1); let a = *sp.sub(2); sp = sp.sub(2); super::st8(a.wrapping_add(off), v); }
                9..=18 => { let b = *sp.sub(1); let a = *sp.sub(2); sp = sp.sub(1); *sp.sub(1) = super::arith_op(op, a, b); }
                19 => { let t = super::r16(pc) as usize; pc = prog.add(t); }
                20 => { let t = super::r16(pc) as usize; pc = pc.add(2); let c = *sp.sub(1); sp = sp.sub(1); if c != 0 { pc = prog.add(t); } }
                21 => { let t = super::r16(pc) as usize; pc = pc.add(2); let c = *sp.sub(1); sp = sp.sub(1); if c == 0 { pc = prog.add(t); } }
                22 => {
                    let kind = *pc as usize & 1; pc = pc.add(1);
                    let target = super::r16(pc) as i32; pc = pc.add(2);
                    let b = *sp.sub(1); let a = *sp.sub(2); sp = sp.sub(2);
                    if kind == 0 { super::TABLE_VOID[kind](target, a, b); }
                    else { *sp = super::TABLE_I32[kind](target, a, b); sp = sp.add(1); }
                }
                _ => return 0,
            }
        }
    }

    #[inline(never)]
    unsafe extern "C" fn enter_impl(fid: i32, frame: *mut i32, stack: *mut i32) -> i32 {
        let prog = (PROG_BASE as *const u8).add(if fid == 0 { 0 } else if fid == 1 { 0x100 } else { 0x200 });
        exec_once(prog, frame, stack)
    }

    #[inline(never)]
    extern "C" fn empty_callee() -> i32 { 0 }

    #[no_mangle]
    pub unsafe extern "C" fn call_into(iters: u32, fid: i32) -> i32 {
        let frame = FRAME_PTR as *mut i32;
        let stack = STACK_PTR as *mut i32;
        let mut acc = 0i32; let mut i = 0u32;
        while i < iters {
            core::ptr::write_volatile(frame, 0x40000);
            core::ptr::write_volatile(frame.add(1), 5);
            let r = enter_impl(fid, frame, stack);
            acc = acc.wrapping_add(r);
            i += 1;
        }
        acc
    }

    #[no_mangle]
    pub unsafe extern "C" fn direct_into(iters: u32) -> i32 {
        let frame = FRAME_PTR as *mut i32;
        let mut acc = 0i32; let mut i = 0u32;
        while i < iters {
            let r = empty_callee();
            core::ptr::write_volatile(frame.add(2), r);
            acc = acc.wrapping_add(r);
            i += 1;
        }
        acc
    }

    #[inline(never)]
    extern "C" fn compiled_a(a: i32, b: i32) -> i32 { a.wrapping_add(b) }
    #[inline(never)]
    extern "C" fn compiled_b(a: i32, b: i32) -> i32 { a.wrapping_sub(b) }
    #[inline(never)]
    extern "C" fn compiled_c(a: i32, b: i32) -> i32 { a ^ b }
    #[inline(never)]
    extern "C" fn compiled_d(a: i32, b: i32) -> i32 { (a as u32).wrapping_mul(b as u32) as i32 }

    #[inline(never)]
    unsafe extern "C" fn helper0(f: *mut i32) -> i32 {
        let a = *f; let b = *f.add(1); let r = compiled_a(a, b); *f.add(2) = r; r
    }
    #[inline(never)]
    unsafe extern "C" fn helper1(f: *mut i32) -> i32 {
        let a = *f; let b = *f.add(1); let r = compiled_b(a, b); *f.add(2) = r; r
    }
    #[inline(never)]
    unsafe extern "C" fn helper2(f: *mut i32) -> i32 {
        let a = *f; let b = *f.add(1); let r = compiled_c(a, b); *f.add(2) = r; r
    }
    #[inline(never)]
    unsafe extern "C" fn helper3(f: *mut i32) -> i32 {
        let a = *f; let b = *f.add(1); let r = compiled_d(a, b); *f.add(2) = r; r
    }
    static HELPERS: [unsafe extern "C" fn(*mut i32) -> i32; 4] = [helper0, helper1, helper2, helper3];

    #[no_mangle]
    pub unsafe extern "C" fn bench_callout(iters: u32, kind: u32) -> i32 {
        let frame = FRAME_PTR as *mut i32;
        let mut acc = 0i32; let mut i = 0u32;
        while i < iters {
            core::ptr::write_volatile(frame, 0x40000);
            core::ptr::write_volatile(frame.add(1), 5);
            let idx = ((kind ^ i) as usize) & 3;
            let f = core::hint::black_box(HELPERS[idx]);
            let r = f(frame);
            acc = acc.wrapping_add(r);
            i += 1;
        }
        acc
    }

    #[no_mangle]
    pub unsafe extern "C" fn bench_direct_regs(iters: u32, kind: u32) -> i32 {
        let frame = FRAME_PTR as *mut i32;
        let mut acc = 0i32; let mut i = 0u32;
        while i < iters {
            let a = *frame; let b = *frame.add(1);
            let r = match (kind ^ i) & 3 {
                0 => compiled_a(a, b),
                1 => compiled_b(a, b),
                2 => compiled_c(a, b),
                _ => compiled_d(a, b),
            };
            core::ptr::write_volatile(frame.add(2), r);
            acc = acc.wrapping_add(r);
            i += 1;
        }
        acc
    }
}

#[cfg(feature = "decoder")]
mod decoder;

#[cfg(any(feature = "dec_v2_lut12", feature = "dec_v2_lut9", feature = "dec_v2_lut8", feature = "dec_v2_canon"))]
mod decoder_v2;

#[cfg(any(feature = "dec_v3_u32", feature = "dec_v3_u64"))]
mod decoder_v3;

#[cfg(feature = "dec_v4")]
mod decoder_v4;

#[cfg(feature = "dec_qdf1")]
mod decoder_qdf1;

#[cfg(any(feature = "dec_qdf1_tiny", feature = "dec_qdf1_fast"))]
mod decoder_qdf1_tiny;

#[cfg(feature = "dec_qdf1_micro")]
mod decoder_qdf1_micro;

#[cfg(any(feature = "dec_qdf2", feature = "dec_qdf2_fast"))]
mod decoder_qdf2;

// ---------------- (1b) stack_v2: single-dispatch match, u16 unaligned loads ----------------
#[cfg(feature = "stack_v2")]
#[no_mangle]
pub unsafe extern "C" fn run(prog: *const u8, frame: *mut i32, stack: *mut i32, init: *const i32, iters: u32) -> i32 {
    let mut it = 0u32;
    while it < iters {
        copy_locals(frame, init);
        let mut pc = prog;
        let mut sp = stack;
        loop {
            let op = *pc;
            pc = pc.add(1);
            match op {
                0 => break,
                1 => { let i = *pc as usize; pc = pc.add(1); *sp = *frame.add(i); sp = sp.add(1); }
                2 => { let i = *pc as usize; pc = pc.add(1); sp = sp.sub(1); *frame.add(i) = *sp; }
                3 => { let i = *pc as usize; pc = pc.add(1); *frame.add(i) = *sp.sub(1); }
                4 => { *sp = r32(pc) as i32; pc = pc.add(4); sp = sp.add(1); }
                5 => { let off = core::ptr::read_unaligned(pc as *const u16) as i32; pc = pc.add(2); *sp.sub(1) = ld32((*sp.sub(1)).wrapping_add(off)); }
                6 => { let off = core::ptr::read_unaligned(pc as *const u16) as i32; pc = pc.add(2); *sp.sub(1) = ld8((*sp.sub(1)).wrapping_add(off)); }
                7 => { let off = core::ptr::read_unaligned(pc as *const u16) as i32; pc = pc.add(2); sp = sp.sub(2); st32((*sp).wrapping_add(off), *sp.add(1)); }
                8 => { let off = core::ptr::read_unaligned(pc as *const u16) as i32; pc = pc.add(2); sp = sp.sub(2); st8((*sp).wrapping_add(off), *sp.add(1)); }
                9 => { sp = sp.sub(1); *sp.sub(1) = (*sp.sub(1)).wrapping_add(*sp); }
                10 => { sp = sp.sub(1); *sp.sub(1) = (*sp.sub(1)).wrapping_sub(*sp); }
                11 => { sp = sp.sub(1); *sp.sub(1) |= *sp; }
                12 => { sp = sp.sub(1); *sp.sub(1) &= *sp; }
                13 => { sp = sp.sub(1); *sp.sub(1) ^= *sp; }
                14 => { sp = sp.sub(1); *sp.sub(1) = (*sp.sub(1)).wrapping_shl(*sp as u32); }
                15 => { sp = sp.sub(1); *sp.sub(1) = (*sp.sub(1) == *sp) as i32; }
                16 => { sp = sp.sub(1); *sp.sub(1) = (*sp.sub(1) != *sp) as i32; }
                17 => { sp = sp.sub(1); *sp.sub(1) = ((*sp.sub(1) as u32) < (*sp as u32)) as i32; }
                18 => { sp = sp.sub(1); *sp.sub(1) = ((*sp.sub(1) as u32) > (*sp as u32)) as i32; }
                19 => { pc = prog.add(core::ptr::read_unaligned(pc as *const u16) as usize); }
                20 => { let t = core::ptr::read_unaligned(pc as *const u16) as usize; pc = pc.add(2); sp = sp.sub(1); if *sp != 0 { pc = prog.add(t); } }
                21 => { let t = core::ptr::read_unaligned(pc as *const u16) as usize; pc = pc.add(2); sp = sp.sub(1); if *sp == 0 { pc = prog.add(t); } }
                22 => {
                    let kind = *pc as usize & 1; pc = pc.add(1);
                    let target = core::ptr::read_unaligned(pc as *const u16) as i32; pc = pc.add(2);
                    sp = sp.sub(2);
                    let a = *sp; let b = *sp.add(1);
                    if kind == 0 { TABLE_VOID[kind](target, a, b); }
                    else { *sp = TABLE_I32[kind](target, a, b); sp = sp.add(1); }
                }
                _ => break,
            }
        }
        it += 1;
    }
    0
}

// ---------------- (3b) regs_v2: single-dispatch match, single u32 header load ----------------
#[cfg(feature = "regs_v2")]
#[no_mangle]
pub unsafe extern "C" fn run(prog: *const u8, frame: *mut i32, _stack: *mut i32, init: *const i32, iters: u32) -> i32 {
    let mut it = 0u32;
    while it < iters {
        copy_locals(frame, init);
        let mut ip = 0usize;
        loop {
            let base = prog.add(ip << 3);
            let w = r32(base);
            let op = w & 255;
            let dst = ((w >> 8) & 255) as usize;
            let a = ((w >> 16) & 255) as usize;
            let b = (w >> 24) as usize;
            let imm = r32(base.add(4)) as i32;
            match op {
                0 => break,
                4 => { *frame.add(dst) = imm; ip += 1; }
                5 => { *frame.add(dst) = ld32((*frame.add(a)).wrapping_add(imm)); ip += 1; }
                6 => { *frame.add(dst) = ld8((*frame.add(a)).wrapping_add(imm)); ip += 1; }
                7 => { st32((*frame.add(a)).wrapping_add(imm), *frame.add(b)); ip += 1; }
                8 => { st8((*frame.add(a)).wrapping_add(imm), *frame.add(b)); ip += 1; }
                9 => { *frame.add(dst) = (*frame.add(a)).wrapping_add(*frame.add(b)); ip += 1; }
                10 => { *frame.add(dst) = (*frame.add(a)).wrapping_sub(*frame.add(b)); ip += 1; }
                11 => { *frame.add(dst) = *frame.add(a) | *frame.add(b); ip += 1; }
                12 => { *frame.add(dst) = *frame.add(a) & *frame.add(b); ip += 1; }
                13 => { *frame.add(dst) = *frame.add(a) ^ *frame.add(b); ip += 1; }
                14 => { *frame.add(dst) = (*frame.add(a)).wrapping_shl(*frame.add(b) as u32); ip += 1; }
                15 => { *frame.add(dst) = (*frame.add(a) == *frame.add(b)) as i32; ip += 1; }
                16 => { *frame.add(dst) = (*frame.add(a) != *frame.add(b)) as i32; ip += 1; }
                17 => { *frame.add(dst) = ((*frame.add(a) as u32) < (*frame.add(b) as u32)) as i32; ip += 1; }
                18 => { *frame.add(dst) = ((*frame.add(a) as u32) > (*frame.add(b) as u32)) as i32; ip += 1; }
                19 => { ip = imm as usize; }
                20 => { if *frame.add(a) != 0 { ip = imm as usize; } else { ip += 1; } }
                21 => { if *frame.add(a) == 0 { ip = imm as usize; } else { ip += 1; } }
                22 => {
                    let k = ((imm as usize) ^ a ^ b) & 1;
                    *frame.add(dst) = TABLE_I32[k](imm, *frame.add(a), *frame.add(b));
                    ip += 1;
                }
                23 => {
                    let k = ((imm as usize) ^ a ^ b) & 1;
                    TABLE_VOID[k](imm, *frame.add(a), *frame.add(b));
                    ip += 1;
                }
                36 => { *frame.add(dst) = *frame.add(a); ip += 1; }
                _ => break,
            }
        }
        it += 1;
    }
    0
}
