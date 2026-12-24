"""Turn the packed signatures from api/count.py --pack into the inputs of table.rs.

Writes build-time offset indexes for the varint form, and a fixed-width form that needs no decoding.
"""
import struct
import sys
from pathlib import Path

d = Path(sys.argv[1])
types, rows = (d / "types").read_bytes(), (d / "rows").read_bytes()


def varint(b, at):
    n = shift = 0
    while True:
        c = b[at]
        at += 1
        n |= (c & 127) << shift
        shift += 7
        if c < 128:
            return n, at


type_at, type_off, tokens, at = [], [0], [], 0
while at < len(types):
    type_at.append(at)
    n, at = varint(types, at)
    for _ in range(n):
        t, at = varint(types, at)
        tokens.append(t)
    type_off.append(len(tokens))

row_at, records, sig, at = [], [], [], 0
while at < len(rows):
    if rows[at] == 0xFF:  # class header: not a member
        _, at = varint(rows, at + 1)
        continue
    row_at.append(at)
    flags, at = varint(rows, at)
    name, at = varint(rows, at)
    n, at = varint(rows, at)
    records.append(struct.pack("<IHBB", len(sig), name, flags, n + 1))
    for _ in range(n + 1):
        t, at = varint(rows, at)
        sig.append(t)

pack = lambda code, xs: struct.pack(f"<{len(xs)}{code}", *xs)
out = {
    "type_at": pack("H", type_at),
    "row_at": pack("H", row_at),
    "type_off": pack("H", type_off),
    "tokens": pack("H", tokens),
    "records": b"".join(records),
    "sig": pack("H", sig),
}
for name, data in out.items():
    (d / name).write_bytes(data)
(d / "consts.rs").write_text(
    f"const ROWS: usize = {len(row_at)};\nconst TYPES: usize = {len(type_at)};\n"
    f"const TOKENS: usize = {len(tokens)};\nconst SIGS: usize = {len(sig)};\n"
)
fixed = sum(len(out[k]) for k in ("type_off", "tokens", "records", "sig"))
index = len(out["type_at"]) + len(out["row_at"])
print(f"members {len(row_at)}, types {len(type_at)}; bytes: varint rows+types {len(rows) + len(types)}, "
      f"offset index {index}, fixed width {fixed}")
