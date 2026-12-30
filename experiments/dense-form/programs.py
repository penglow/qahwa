"""Turn three real cold functions (130, 684, 1152) into the three plain forms used by question 2."""
import os, sys, json, struct
sys.path.insert(0, os.path.dirname(__file__))
from model import load_module, ROOT
from stacktypes import parse_module_extras
from wasm import split, uleb

DATA_BASE = 0x40000
FUNCS = [130, 684, 1152]

# opcode numbers shared with interp/src/lib.rs
OPS = {
    "ret": 0, "local.get": 1, "local.set": 2, "local.tee": 3, "const": 4,
    "load32": 5, "load8u": 6, "store32": 7, "store8": 8,
    "add": 9, "sub": 10, "or": 11, "and": 12, "xor": 13, "shl": 14,
    "eq": 15, "ne": 16, "ltu": 17, "gtu": 18,
    "jmp": 19, "br_if": 20, "br_ifz": 21, "call": 22, "call_void": 23,
    # pairs
    "get2": 30, "get_const": 31, "get_load32": 32, "get_load8u": 33,
    "cmp_br_if": 34, "cmp_br_ifz": 35, "mov": 36,
}
CMP_BASE = OPS["eq"]  # compare kinds 15..18 are eq,ne,ltu,gtu

def helper_result(target):
    if target == 303:
        return 0
    return DATA_BASE + ((target & 63) * 4)

def parse_func(fi, module, types, ftypes):
    body = module[fi]
    head, ins = split(body)
    # locals count from body head
    n, i = uleb(body, 0); nloc = 0
    for _ in range(n):
        cnt, i = uleb(body, i); nloc += cnt
        t = body[i]; i += 1
        if t in (0x63, 0x64): _, i = sleb_skip(body, i)
    params = len(types[ftypes[fi]][1])
    rawops = []
    for op, s, e in ins:
        raw = body[s:e]
        rawops.append((op, raw))
    return params, nloc, rawops

def sleb_skip(b, i):
    while True:
        x = b[i]; i += 1
        if x < 128: return 0, i

def sleb_val(raw, i):
    r = 0; s = 0
    while True:
        x = raw[i]; i += 1; r |= (x & 127) << s; s += 7
        if x < 128:
            if x & 64: r -= 1 << s
            return r

def flatten2(rawops, types, ftypes):
    ir = []
    frames = []
    for idx, (op, raw) in enumerate(rawops):
        if op == 0x02:
            ir.append({"op": "nop"}); frames.append({"kind": "block", "start": idx, "branches": []})
        elif op == 0x03:
            ir.append({"op": "nop"}); frames.append({"kind": "loop", "start": idx, "branches": []})
        elif op == 0x04:
            ir.append({"op": "nop"}); frames.append({"kind": "if", "if_ir": len(ir) - 1, "else_ir": None, "branches": []})
        elif op == 0x05:
            fr = frames[-1]
            fr["else_marker"] = len(ir)
            ir.append({"op": "jmp", "target": None})  # true branch jumps over else body
            fr["else_ir"] = len(ir) - 1
        elif op == 0x0b:
            end_pos = len(ir)  # after the nop? we append nop at this position then target should be after it
            ir.append({"op": "nop"})
            end_pos = len(ir)
            if frames:
                fr = frames.pop()
                if fr["kind"] == "if":
                    ir[fr["if_ir"]] = {"op": "br_ifz", "target": (fr["else_ir"] + 1) if fr["else_ir"] is not None else end_pos}
                    if fr["else_ir"] is not None:
                        ir[fr["else_ir"]]["target"] = end_pos
                for (bpos, _) in fr["branches"]:
                    ir[bpos]["target"] = fr["start"] if fr["kind"] == "loop" else end_pos
        elif op == 0x0c:
            depth = uleb(raw, 1)[0]
            bpos = len(ir); ir.append({"op": "jmp", "target": None})
            frames[-1 - depth]["branches"].append((bpos, depth))
        elif op == 0x0d:
            depth = uleb(raw, 1)[0]
            bpos = len(ir); ir.append({"op": "br_if", "target": None})
            frames[-1 - depth]["branches"].append((bpos, depth))
        elif op == 0x0f:
            ir.append({"op": "ret"})
        elif op == 0x10:
            tgt = uleb(raw, 1)[0]; res = len(types[ftypes[tgt]][2])
            ir.append({"op": "call", "kind": 1 if res else 0, "target": tgt})
        elif op == 0x20: ir.append({"op": "local.get", "i": uleb(raw, 1)[0]})
        elif op == 0x21: ir.append({"op": "local.set", "i": uleb(raw, 1)[0]})
        elif op == 0x22: ir.append({"op": "local.tee", "i": uleb(raw, 1)[0]})
        elif op == 0x41: ir.append({"op": "const", "v": sleb_val(raw, 1)})
        elif op in (0x28, 0x2d, 0x36, 0x3a):
            _, p1 = uleb(raw, 1); off, _ = uleb(raw, p1)
            name = {0x28:"load32", 0x2d:"load8u", 0x36:"store32", 0x3a:"store8"}[op]
            ir.append({"op": name, "off": off})
        elif op == 0x6a: ir.append({"op": "add"})
        elif op == 0x6b: ir.append({"op": "sub"})
        elif op == 0x72: ir.append({"op": "or"})
        elif op == 0x71: ir.append({"op": "and"})
        elif op == 0x73: ir.append({"op": "xor"})
        elif op == 0x74: ir.append({"op": "shl"})
        elif op == 0x46: ir.append({"op": "eq"})
        elif op == 0x47: ir.append({"op": "ne"})
        elif op == 0x49: ir.append({"op": "ltu"})
        elif op == 0x4b: ir.append({"op": "gtu"})
        else: raise ValueError("op %#x" % op)
    # final return if not present: append implicit ret? function end nop; execution reaches end; bytecode generator appends ret at end.
    return ir

# ---------- bytecode generators ----------
def build_stack_with_targets(ir):
    # first pass compute byte offset of each ir index
    offsets = [0] * (len(ir) + 1)
    # need instruction sizes
    def size(x):
        op = x["op"]
        if op == "nop": return 0
        if op in ("local.get","local.set","local.tee"): return 2
        if op in ("const",): return 5
        if op in ("load32","load8u","store32","store8"): return 3
        if op in ("add","sub","or","and","xor","shl","eq","ne","ltu","gtu","ret"): return 1
        if op == "call": return 4
        if op in ("jmp","br_if","br_ifz"): return 3
        raise ValueError(op)
    p = 0
    for i, x in enumerate(ir):
        offsets[i] = p; p += size(x)
    offsets[len(ir)] = p
    b = bytearray()
    for i, x in enumerate(ir):
        op = x["op"]
        if op == "nop": continue
        if op == "local.get": b += bytes([OPS[op], x["i"]])
        elif op in ("local.set","local.tee"): b += bytes([OPS[op], x["i"]])
        elif op == "const": b += bytes([OPS[op]]) + struct.pack("<i", x["v"])
        elif op in ("load32","load8u","store32","store8"): b += bytes([OPS[op]]) + struct.pack("<H", x["off"])
        elif op in ("add","sub","or","and","xor","shl","eq","ne","ltu","gtu"): b.append(OPS[op])
        elif op == "call": b += bytes([OPS["call"], x["kind"]]) + struct.pack("<H", x["target"])
        elif op == "ret": b.append(OPS["ret"])
        elif op in ("jmp","br_if","br_ifz"):
            b += bytes([OPS[op]]) + struct.pack("<H", offsets[x["target"]])
    b.append(OPS["ret"])  # end of function
    return bytes(b)

def build_pairs(ir):
    # mark target IR indices; fuse only when second op is not a branch target and in same sequential stream
    targets = set()
    for x in ir:
        if x["op"] in ("jmp","br_if","br_ifz"): targets.add(x["target"])
    # first pass determine instruction list (IR ops with maybe fused representation)
    seq = []
    i = 0
    while i < len(ir):
        x = ir[i]
        if x["op"] == "nop":
            seq.append((i, x)); i += 1; continue
        nxt = ir[i+1] if i+1 < len(ir) else None
        # can fuse only if next is a real op (not nop), not a branch target, and directly follows in bytecode
        can_next = nxt is not None and nxt["op"] != "nop" and (i+1) not in targets
        fused = None
        if x["op"] == "local.get" and can_next:
            if nxt["op"] == "local.get": fused = {"op":"get2","a":x["i"],"b":nxt["i"]}
            elif nxt["op"] == "const": fused = {"op":"get_const","a":x["i"],"v":nxt["v"]}
            elif nxt["op"] == "load32": fused = {"op":"get_load32","a":x["i"],"off":nxt["off"]}
            elif nxt["op"] == "load8u": fused = {"op":"get_load8u","a":x["i"],"off":nxt["off"]}
        elif x["op"] in ("eq","ne","ltu","gtu") and can_next and nxt["op"] in ("br_if","br_ifz"):
            fused = {"op":"cmp_br_if" if nxt["op"]=="br_if" else "cmp_br_ifz","cmp":x["op"],"target":nxt["target"]}
        if fused:
            seq.append((i, fused)); i += 2; continue
        seq.append((i, x)); i += 1
    # map IR index -> sequence position (for targets), need target at original IR index; if fused second op targeted? excluded; nops map maybe
    # compute mapping every IR index to nearest seq position starting at that IR index; build map by scanning seq positions
    # simpler: targets point to IR instructions (non-nop often); map every IR index to byte offset during emit
    def size(x):
        op = x["op"]
        if op == "nop": return 0
        if op in ("local.get","local.set","local.tee"): return 2
        if op == "const": return 5
        if op in ("load32","load8u","store32","store8"): return 3
        if op in ("add","sub","or","and","xor","shl","eq","ne","ltu","gtu","ret"): return 1
        if op == "call": return 4
        if op in ("jmp","br_if","br_ifz"): return 3
        if op == "get2": return 3
        if op == "get_const": return 6
        if op in ("get_load32","get_load8u"): return 4
        if op in ("cmp_br_if","cmp_br_ifz"): return 4
        raise ValueError(op)
    # Need offsets for original IR indices, including fused first and second: second points to after fused (next seq)
    off = {}; p = 0
    # iterate original IR to assign offsets based on seq coverage
    # create for each IR index the seq index whose start corresponds
    seq_start = {ir_idx: k for k, (ir_idx, x) in enumerate(seq)}
    # compute byte offset of each seq item
    seq_off = []
    for k, (ir_idx, x) in enumerate(seq):
        seq_off.append(p); p += size(x)
    total = p
    def target_off(t):
        if t >= len(ir): return total
        # if t is start of fused item or inside nop run: find seq item with ir_idx >= t
        for k in range(len(seq)):
            if seq[k][0] >= t: return seq_off[k]
        return total
    b = bytearray()
    for k, (ir_idx, x) in enumerate(seq):
        op = x["op"]
        if op == "nop": continue
        if op == "local.get": b += bytes([OPS[op], x["i"]])
        elif op in ("local.set","local.tee"): b += bytes([OPS[op], x["i"]])
        elif op == "const": b += bytes([OPS[op]]) + struct.pack("<i", x["v"])
        elif op in ("load32","load8u","store32","store8"): b += bytes([OPS[op]]) + struct.pack("<H", x["off"])
        elif op in ("add","sub","or","and","xor","shl","eq","ne","ltu","gtu"): b.append(OPS[op])
        elif op == "call": b += bytes([OPS["call"], x["kind"]]) + struct.pack("<H", x["target"])
        elif op == "ret": b.append(OPS["ret"])
        elif op == "jmp": b += bytes([OPS["jmp"]]) + struct.pack("<H", target_off(x["target"]))
        elif op == "br_if": b += bytes([OPS["br_if"]]) + struct.pack("<H", target_off(x["target"]))
        elif op == "br_ifz": b += bytes([OPS["br_ifz"]]) + struct.pack("<H", target_off(x["target"]))
        elif op == "get2": b += bytes([OPS["get2"], x["a"], x["b"]])
        elif op == "get_const": b += bytes([OPS["get_const"], x["a"]]) + struct.pack("<i", x["v"])
        elif op in ("get_load32","get_load8u"): b += bytes([OPS[op], x["a"]]) + struct.pack("<H", x["off"])
        elif op in ("cmp_br_if","cmp_br_ifz"):
            b += bytes([OPS[op], CMP_BASE + ("eq","ne","ltu","gtu").index(x["cmp"])]) + struct.pack("<H", target_off(x["target"]))
        else: raise ValueError(op)
    b.append(OPS["ret"])
    return bytes(b)

def build_regs2(ir, nlocals):
    ins = []  # [op,dst,a,b,imm]
    ir_map = [None] * (len(ir) + 1)
    stack = []  # (slot, version)
    local_ver = [0] * 16
    temp_next = 8; max_slot = 8
    def new_temp():
        nonlocal temp_next, max_slot
        s = temp_next; temp_next += 1
        if temp_next > max_slot: max_slot = temp_next
        return s
    def materialize(loc):
        for k, (s, v) in enumerate(stack):
            if s == loc and v == local_ver[loc]:
                t = new_temp(); ins.append([OPS["mov"], t, loc, 0, 0]); stack[k] = (t, None)
    def last_writes_temp(slot):
        return len(ins) > 0 and ins[-1][1] == slot and ins[-1][0] != OPS["mov"]
    for idx, x in enumerate(ir):
        ir_map[idx] = len(ins)
        op = x["op"]
        if op == "nop": continue
        elif op == "local.get":
            s = x["i"]; stack.append((s, local_ver[s]))
        elif op == "const":
            t = new_temp(); ins.append([OPS["const"], t, 0, 0, x["v"] & 0xffffffff]); stack.append((t, None))
        elif op == "local.set":
            v, ver = stack.pop(); loc = x["i"]
            materialize(loc)
            if ver is None and last_writes_temp(v) and not any(s == v for s, _ in stack):
                ins[-1][1] = loc
            elif v != loc:
                ins.append([OPS["mov"], loc, v, 0, 0])
            local_ver[loc] += 1
        elif op == "local.tee":
            v, ver = stack.pop(); loc = x["i"]
            materialize(loc)
            if ver is None and last_writes_temp(v) and not any(s == v for s, _ in stack):
                ins[-1][1] = loc
                stack.append((loc, local_ver[loc] + 1))
            else:
                if v != loc: ins.append([OPS["mov"], loc, v, 0, 0])
                stack.append((v, ver))
            local_ver[loc] += 1
        elif op in ("add","sub","or","and","xor","shl","eq","ne","ltu","gtu"):
            b, vb = stack.pop(); a, va = stack.pop()
            t = new_temp(); ins.append([OPS[op], t, a, b, 0]); stack.append((t, None))
        elif op in ("load32","load8u"):
            a, va = stack.pop(); t = new_temp(); ins.append([OPS[op], t, a, 0, x["off"]]); stack.append((t, None))
        elif op in ("store32","store8"):
            val, vv = stack.pop(); addr, va = stack.pop()
            ins.append([OPS[op], 0, addr, val, x["off"]])
        elif op == "call":
            b, vb = stack.pop(); a, va = stack.pop()
            if x["kind"] == 1:
                t = new_temp(); ins.append([OPS["call"], t, a, b, x["target"]]); stack.append((t, None))
            else:
                ins.append([OPS["call_void"], 0, a, b, x["target"]])
        elif op in ("br_if","br_ifz"):
            c, vc = stack.pop()
            if stack: raise RuntimeError("stack not empty at br_if")
            ins.append([OPS[op], 0, c, 0, x["target"]])
        elif op == "jmp":
            if stack: raise RuntimeError("stack not empty at jmp")
            ins.append([OPS["jmp"], 0, 0, 0, x["target"]])
        elif op == "ret":
            if stack: raise RuntimeError("stack not empty at ret")
            ins.append([OPS["ret"], 0, 0, 0, 0])
        else: raise ValueError(op)
    ir_map[len(ir)] = len(ins)
    # patch targets: IR target index -> instruction index; if target maps to None (shouldn't except nop chain), advance to next non-None
    def map_target(t):
        while t < len(ir_map) and ir_map[t] is None: t += 1
        return ir_map[t] if t < len(ir_map) else len(ins)
    out = bytearray()
    for rec in ins:
        op, dst, a, b, imm = rec
        if op in (OPS["jmp"], OPS["br_if"], OPS["br_ifz"]):
            imm = map_target(imm)
        out += struct.pack("<BBBBI", op, dst & 255, a & 255, b & 255, imm & 0xffffffff)
    # append ret record
    out += struct.pack("<BBBBI", OPS["ret"], 0, 0, 0, 0)
    return bytes(out), max_slot + 1

def main():
    b = open(os.path.join(ROOT, "compiler/target/qahwa.wasm"), "rb").read()
    module = load_module(); types, ftypes, gl = parse_module_extras(b)
    out = []
    # initial data patterns per function
    init_data = {
        130: {8: 7},  # data[8]=7; param1=5 set in locals
        684: {},
        1152: {868: DATA_BASE, 32: DATA_BASE + 5, 28: DATA_BASE + 100, 100: 42},
    }
    init_locals = {
        130: [DATA_BASE, 5, 0],
        684: [DATA_BASE, 0, 0],
        1152: [DATA_BASE, DATA_BASE, 0, 0, 0, 0],
    }
    for fi in FUNCS:
        params, nloc, rawops = parse_func(fi, module, types, ftypes)
        ir = flatten2(rawops, types, ftypes)
        st = build_stack_with_targets(ir)
        pr = build_pairs(ir)
        rg, maxslot = build_regs2(ir, params + nloc)
        loc = [0] * 8
        for i, v in enumerate(init_locals[fi]): loc[i] = v
        # data init: list [offset, value, size]
        data_entries = []
        for off, val in sorted(init_data[fi].items()):
            if off == 100:
                data_entries.append([off, val & 0xff, 1])
            else:
                data_entries.append([off, val & 0xffffffff, 4])
        out.append({
            "name": "f%d" % fi, "body": fi, "wasm_instructions": len(rawops),
            "nlocals": params + nloc, "init_locals": loc, "init_data": data_entries,
            "max_reg_slot": maxslot,
            "stack": list(st), "pairs": list(pr), "regs": list(rg),
        })
    folder = os.path.join(ROOT, "target/dense-form"); os.makedirs(folder, exist_ok=True)
    path = os.path.join(folder, "programs.json")
    with open(path, "w") as f: json.dump({"data_base": DATA_BASE, "programs": out}, f)
    for p in out:
        print(p["name"], "wasm instr", p["wasm_instructions"], "stack", len(p["stack"]), "pairs", len(p["pairs"]), "regs", len(p["regs"]) // 8, "slots", p["max_reg_slot"])

if __name__ == "__main__":
    main()
