"""Approximate validation stack types before every instruction of every function (for question (e))."""
import os, sys
from collections import Counter
sys.path.insert(0, os.path.dirname(__file__))
from model import load_module, load_counts, PROGRAMS, Ins, field_kinds
sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "cold-code"))
from wasm import sections, split, uleb, sleb
from model import ROOT, WASM, sleb_bytes

I32, I64, F32, F64, REF, UNK = 0x7f, 0x7e, 0x7d, 0x7c, 0x70, 0xff

def parse_types(data):
    # returns list of ('func', params, results) or other
    i = 0; n, i = uleb(data, i); types = []
    def vt(i):
        t = data[i]; i += 1
        if t in (0x63, 0x64):
            _, i = sleb(data, i)
        return t, i
    def subtype(i):
        c = data[i]; i += 1
        if c in (0x4f, 0x50):
            m, i = uleb(data, i)
            for _ in range(m): _, i = uleb(data, i)
            c = data[i]; i += 1
        elif c == 0x4e:
            m, i = uleb(data, i); res = []
            for _ in range(m):
                x, i = subtype(i); res.append(x)
            return ('rec', res), i
        if c == 0x60:
            np, i = uleb(data, i); ps = []
            for _ in range(np): t, i = vt(i); ps.append(t)
            nr, i = uleb(data, i); rs = []
            for _ in range(nr): t, i = vt(i); rs.append(t)
            return ('func', ps, rs), i
        if c == 0x5f:
            nf, i = uleb(data, i)
            for _ in range(nf):
                t, i = vt(i); i += 1
            return ('struct',), i
        if c == 0x5e:
            t, i = vt(i); i += 1; return ('array',), i
        raise ValueError("type %#x" % c)
    for _ in range(n):
        x, i = subtype(i)
        if isinstance(x, tuple) and x and x[0] == 'rec':
            types.extend(x[1])
        elif isinstance(x, tuple) and x and x[0] == 'rec':
            types.extend(x[1])
        elif x[0] == 'rec':
            types.extend(x[1])
        else:
            types.append(x)
    return types

def parse_module_extras(b):
    secs = dict(sections(b))
    types = parse_types(secs[1]) if 1 in secs else []
    fsec = secs[3]
    nf, i = uleb(fsec, 0); ftypes = []
    for _ in range(nf):
        x, i = uleb(fsec, i); ftypes.append(x)
    # globals types
    globals_ = []
    if 6 in secs:
        gd = secs[6]; ng, i = uleb(gd, 0)
        for _ in range(ng):
            t = gd[i]; i += 1
            if t in (0x63, 0x64): _, i = sleb(gd, i)
            mut = gd[i]; i += 1
            globals_.append(t)
            # skip init expr: easiest find 0x0b byte; but expressions may have immediates with 0x0b? const small maybe
            # parse constant expr minimally until 0x0b
            while gd[i] != 0x0b: i += 1
            i += 1
    return types, ftypes, globals_

def func_locals(body):
    n, i = uleb(body, 0); out = []
    for _ in range(n):
        cnt, i = uleb(body, i); t = body[i]; i += 1
        if t in (0x63, 0x64): _, i = sleb(body, i)
        out.extend([t] * cnt)
    return out

def classify_sig(t):
    if t in (I32, I64, F32, F64): return t
    if t in (0x7b, 0x70, 0x6f, 0x6e, 0x6d, 0x6c, 0x6b, 0x6a, 0x69, 0x68, 0x63, 0x64): return REF
    return REF

def block_type(bt_raw, types):
    # bt: header already parsed? raw immediate bytes includes opcode at 0; parse from raw[1:]
    x = bt_raw[1] if len(bt_raw) > 1 else 0
    if x in (0x40,): return [], []
    if x in (0x7f,): return [], [I32]
    if x in (0x7e,): return [], [I64]
    if x in (0x7d,): return [], [F32]
    if x in (0x7c,): return [], [F64]
    if x in (0x7b, 0x70, 0x6f): return [], [REF]
    # else type index sleb starting at raw[1]
    if len(bt_raw) > 1:
        v, _ = sleb(bt_raw, 1)
        if 0 <= v < len(types) and types[v][0] == 'func':
            return [classify_sig(t) for t in types[v][1]], [classify_sig(t) for t in types[v][2]]
    # fallback special 0x40 etc
    return [], []

class Frame:
    __slots__ = ("op", "start", "end", "height", "unreach")
    def __init__(self, op, start, end, height):
        self.op = op; self.start = start; self.end = end; self.height = height; self.unreach = False

def run_function(ins_list, params, locals_, ftypes, types, globals_, results=()):
    stack = []; ctrl = [Frame('func', [], list(results), 0)]
    # function frame end types from signature results; pass types list? we'll pass result list separately
    out = []  # stack types tuple before each ins (or None if error)
    def push(t): stack.append(t)
    def pop():
        f = ctrl[-1]
        if len(stack) == f.height:
            if f.unreach: return UNK
            raise ValueError("stack underflow")
        return stack.pop()
    def pop_expect(t):
        x = pop()
        if x != t and x != UNK: raise ValueError("type mismatch %#x %#x" % (x, t))
        return x
    def mark_unreachable():
        f = ctrl[-1]
        del stack[f.height:]
        f.unreach = True
    # initialize locals on stack? locals are not on operand stack; keep separate list
    loc_types = list(params) + list(locals_)
    results = []
    for op, raw in ins_list:
        out.append(tuple(stack))
        try:
            if op in (2, 3, 4):  # block loop if
                if op == 4:  # if pops condition before block params? validation pops i32 then params? blocktype params popped first? wasm: if [t1*] i32 -> [t2*]; pop i32 then params
                    pop_expect(I32)
                ps, rs = block_type(raw, types)
                for t in reversed(ps): pop_expect(t)
                fr = Frame(op, ps, rs, len(stack))
                ctrl.append(fr)
                for t in ps: push(t)
            elif op == 5:  # else
                f = ctrl[-1]
                # check end
                for t in reversed(f.end):
                    x = pop()
                    if f.unreach and x == UNK and len(stack) == f.height: pass
                if len(stack) != f.height: raise ValueError("else stack")
                del stack[f.height:]
                f.unreach = False
                for t in f.start: push(t)
            elif op == 0xb:  # end
                f = ctrl[-1]
                # pop end types
                for t in reversed(f.end): pop_expect(t)
                if len(stack) != f.height and not f.unreach:
                    # pop extras? validation requires exact; be lenient
                    del stack[f.height:]
                del stack[f.height:]
                ctrl.pop()
                op_code = f.op
                if f.op == 'func':
                    for t in f.end: push(t)
                else:
                    for t in f.end: push(t)
            elif op == 0xc:  # br
                depth = uleb(raw, 1)[0]
                f = ctrl[-1 - depth]
                label = f.start if f.op == 3 else f.end
                for t in reversed(label): pop_expect(t)
                mark_unreachable()
            elif op == 0xd:  # br_if
                depth = uleb(raw, 1)[0]
                pop_expect(I32)
                f = ctrl[-1 - depth]
                label = f.start if f.op == 3 else f.end
                # check types without consuming; our stack likely exact; just validate by peeking
                for t in reversed(label):
                    if not stack or (stack[-1] != t and stack[-1] != UNK): raise ValueError("br_if label type")
                    stack.pop()
                for t in label: push(t)
            elif op == 0xe:  # br_table
                n, p = uleb(raw, 1); depths = []
                for _ in range(n + 1):
                    v, p = uleb(raw, p); depths.append(v)
                pop_expect(I32)
                # use default target label
                f = ctrl[-1 - depths[-1]]
                label = f.start if f.op == 3 else f.end
                for t in reversed(label): pop_expect(t)
                mark_unreachable()
            elif op == 0xf:  # return
                f = ctrl[0]
                for t in reversed(f.end): pop_expect(t)
                mark_unreachable()
            elif op == 0x0: mark_unreachable()
            elif op == 0x1: pass
            elif op == 0x10:  # call
                fi = uleb(raw, 1)[0]; ft = types[ftypes[fi]]
                for t in reversed(ft[1]): pop_expect(classify_sig(t))
                for t in ft[2]: push(classify_sig(t))
            elif op == 0x11:  # call_indirect
                ti = uleb(raw, 1)[0]; ft = types[ti]
                pop_expect(I32)
                for t in reversed(ft[1]): pop_expect(classify_sig(t))
                for t in ft[2]: push(classify_sig(t))
            elif op in (0x12,):  # return_call
                fi = uleb(raw, 1)[0]; ft = types[ftypes[fi]]
                for t in reversed(ft[1]): pop_expect(classify_sig(t))
                mark_unreachable()
            elif op in (0x14, 0x15):  # call_ref/return_call_ref
                ti = uleb(raw, 1)[0]; ft = types[ti]
                pop_expect(REF)
                for t in reversed(ft[1]): pop_expect(classify_sig(t))
                for t in ft[2]: push(classify_sig(t))
                if op == 0x15: mark_unreachable()
            elif op in (0x1a,): pop()
            elif op == 0x1b:  # select
                pop_expect(I32); a = pop(); b = pop()
                push(a if a != UNK else b)
            elif op == 0x1c:  # select t
                # skip; pop cond and 2
                pop_expect(I32); pop(); pop(); push(UNK)
            elif op in (0x20, 0x21, 0x22):
                li = uleb(raw, 1)[0]
                if li >= len(loc_types): raise ValueError("local idx")
                t = classify_sig(loc_types[li])
                if op == 0x20: push(t)
                elif op == 0x21: pop_expect(t)
                else: pop_expect(t); push(t)
            elif op in (0x23, 0x24):
                gi = uleb(raw, 1)[0]
                t = classify_sig(globals_[gi]) if gi < len(globals_) else UNK
                if op == 0x23: push(t)
                else: pop_expect(t)
            elif op in (0x25, 0x26):  # table.get/set
                ti = uleb(raw, 1)[0]
                if op == 0x25: pop_expect(I32); push(REF)
                else: pop_expect(REF); pop_expect(I32)
            elif 0x28 <= op <= 0x35:  # loads
                pop_expect(I32)
                t = I32 if op in (0x28,0x2c,0x2d,0x2e,0x2f) else I64 if op in (0x29,0x30,0x31,0x32,0x33,0x34,0x35) else F32 if op==0x2a else F64
                push(t)
            elif 0x36 <= op <= 0x3e:
                t = I32 if op in (0x36,0x3a,0x3b) else I64 if op in (0x37,0x3c,0x3d,0x3e) else F32 if op==0x38 else F64
                pop_expect(t); pop_expect(I32)
            elif op == 0x3f: push(I32)
            elif op == 0x40: pop_expect(I32); push(I32)
            elif op == 0x41: push(I32)
            elif op == 0x42: push(I64)
            elif op == 0x43: push(F32)
            elif op == 0x44: push(F64)
            elif 0x45 <= op <= 0xc4:
                # numeric signatures
                if op == 0x45: pop_expect(I32); push(I32)
                elif 0x46 <= op <= 0x4f: pop_expect(I32); pop_expect(I32); push(I32)
                elif op == 0x50: pop_expect(I64); push(I32)
                elif 0x51 <= op <= 0x5a: pop_expect(I64); pop_expect(I64); push(I32)
                elif 0x5b <= op <= 0x60: pop_expect(F32); pop_expect(F32); push(I32)
                elif 0x61 <= op <= 0x66: pop_expect(F64); pop_expect(F64); push(I32)
                elif 0x67 <= op <= 0x69: pop_expect(I32); push(I32)
                elif 0x6a <= op <= 0x78: pop_expect(I32); pop_expect(I32); push(I32)
                elif 0x79 <= op <= 0x7b: pop_expect(I64); push(I64)
                elif 0x7c <= op <= 0x8a: pop_expect(I64); pop_expect(I64); push(I64)
                elif 0x8b <= op <= 0x91: pop_expect(F32); push(F32)
                elif 0x92 <= op <= 0x98: pop_expect(F32); pop_expect(F32); push(F32)
                elif 0x99 <= op <= 0x9f: pop_expect(F64); push(F64)
                elif 0xa0 <= op <= 0xa6: pop_expect(F64); pop_expect(F64); push(F64)
                elif op == 0xa7: pop_expect(I64); push(I32)
                elif op in (0xa8,0xa9): pop_expect(F32); push(I32)
                elif op in (0xaa,0xab): pop_expect(F64); push(I32)
                elif op in (0xac,0xad): pop_expect(I32); push(I64)
                elif op in (0xae,0xaf): pop_expect(F32); push(I64)
                elif op in (0xb0,0xb1): pop_expect(F64); push(I64)
                elif op in (0xb2,0xb3): pop_expect(I32); push(F32)
                elif op in (0xb4,0xb5): pop_expect(I64); push(F32)
                elif op == 0xb6: pop_expect(F64); push(F32)
                elif op in (0xb7,0xb8): pop_expect(I32); push(F64)
                elif op in (0xb9,0xba): pop_expect(I64); push(F64)
                elif op == 0xbb: pop_expect(F32); push(F64)
                elif op == 0xbc: pop_expect(F32); push(I32)
                elif op == 0xbd: pop_expect(F64); push(I64)
                elif op == 0xbe: pop_expect(I32); push(F32)
                elif op == 0xbf: pop_expect(I64); push(F64)
                elif op in (0xc0,0xc1): pop_expect(I32); push(I32)
                elif op in (0xc2,0xc3,0xc4): pop_expect(I64); push(I64)
                else: raise ValueError("num op %#x" % op)
            elif op == 0xd0: push(REF)
            elif op == 0xd1: pop(); push(I32)
            elif op == 0xd2: push(REF)
            elif op == 0xd3: pop(); pop(); push(I32)
            elif op == 0xd4: pop(); push(REF)
            elif op==0xd5:  # br_on_null
                depth = uleb(raw, 1)[0]; pop(); f = ctrl[-1-depth]; label = f.start if f.op==3 else f.end
                for t in reversed(label): pop_expect(t)
                mark_unreachable()
            elif op==0xd6:
                depth = uleb(raw, 1)[0]; pop(); f = ctrl[-1-depth]; label = f.start if f.op==3 else f.end
                for t in reversed(label): pop_expect(t)
                mark_unreachable()
            elif op == 0xfc00: pop_expect(F32); push(I32)
            elif op == 0xfc01: pop_expect(F32); push(I32)
            elif op == 0xfc02: pop_expect(F64); push(I32)
            elif op == 0xfc03: pop_expect(F64); push(I32)
            elif op == 0xfc04: pop_expect(F32); push(I64)
            elif op == 0xfc05: pop_expect(F32); push(I64)
            elif op == 0xfc06: pop_expect(F64); push(I64)
            elif op == 0xfc07: pop_expect(F64); push(I64)
            elif op == 0xfc08:  # memory.init
                pop_expect(I32); pop_expect(I32); pop_expect(I32)
            elif op == 0xfc09: pop_expect(I32)
            elif op == 0xfc0a: pop_expect(I32); pop_expect(I32); pop_expect(I32)
            elif op == 0xfc0b: pop_expect(I32); pop_expect(I32); pop_expect(I32)
            else:
                raise ValueError("unhandled %#x" % op)
        except Exception as e:
            # mark stack unknown for this and rest until control resets? record error and stop function
            out[-1] = None
            raise
    return out
