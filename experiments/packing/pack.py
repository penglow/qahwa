"""Packs bytes as compiler/pack.rs does, and with a dictionary already unpacked."""
from collections import defaultdict

LONGEST, CODES, PLACES, LEAST = 11, 256 + 18, 1 + 40, 2


def code(v):
    if v < 4:
        return v, 0
    top = v.bit_length() - 1
    return 2 * top + (v >> (top - 1) & 1), top - 1


def lengths(counts):
    counts = list(counts)
    while True:
        trees = [(c, [i]) for i, c in enumerate(counts) if c > 0]
        out = [0] * len(counts)
        while len(trees) > 1:
            trees.sort(reverse=True)
            a, b = trees.pop(), trees.pop()
            both = a[1] + b[1]
            for i in both:
                out[i] += 1
            trees.append((a[0] + b[0], both))
        if all(l <= LONGEST for l in out):
            return out
        counts = [(c + 1) // 2 for c in counts]


def numbers(lens):
    nums = [0] * len(lens)
    nxt = 0
    for length in range(1, LONGEST + 1):
        nxt <<= 1
        for i, l in enumerate(lens):
            if l == length:
                nums[i] = nxt
                nxt += 1
    return nums


def longest_copy():
    n = LEAST
    while code(n + 1 - LEAST)[0] < CODES - 256:
        n += 1
    return n


def copies(all, cand=64, start=0):
    longest = longest_copy()
    seen = defaultdict(list)
    found = [[] for _ in all]
    for i in range(len(all)):
        if i + 3 <= len(all):
            places = seen[all[i:i + 3]]
            best = LEAST
            here = []
            for frm in reversed(places[-cand:]):
                same = 0
                lim = min(longest, len(all) - i, len(all) - frm)
                while same < lim and all[frm + same] == all[i + same]:
                    same += 1
                if same > best:
                    best = same
                    here.append((same, i - frm))
            found[i] = here
            places.append(i)
    return found


def pack(all, cand=64, least=LEAST, dictionary=b""):
    """If dictionary is given, copies may reach into it; the packed form holds only `all`."""
    data = dictionary + all
    base = len(dictionary)
    found = copies(data, cand, start=base)
    codes = [8] * CODES
    places = [6] * PLACES
    steps = []
    cost = lambda l: LONGEST + 2 if l == 0 else l
    for _ in range(5):
        best = [(10**18, 0, 0, 1)] * (len(data) + 1)
        best[base] = (0, 0, 0, 1)
        for i in range(base, len(data)):
            bits, _, _, back = best[i]
            if bits >= 10**18:
                continue

            def offer(nb, count, frm, nbk, i=i):
                if i + count <= len(data) and nb < best[i + count][0]:
                    best[i + count] = (nb, count, frm, nbk)

            offer(bits + cost(codes[data[i]]), 1, 0, back)
            if back <= i - base or (back <= i and i - back < base):
                most = found[i][-1][0] if found[i] else 8
                most = max(most, 8)
                same = 0
                lim = min(most, len(data) - i)
                src = i - back
                if src >= 0 and (src >= base or src < base):
                    while same < lim and data[src + same] == data[i + same]:
                        # copies may not start in a hole: dictionary or this block only
                        if src + same >= base and src < base:
                            break
                        same += 1
                    if src < base:
                        # whole copy must stay in dictionary or in this block
                        if src + same > base and src < base:
                            same = min(same, base - src)
                    for count in range(least, same + 1):
                        c, more = code(count - least)
                        if 256 + c < CODES:
                            offer(bits + cost(places[0]) + cost(codes[256 + c]) + more, count, back, back)
            l = least + 1
            for count, frm in found[i]:
                c, more = code(frm)
                for n in range(l, count + 1):
                    cc, mm = code(n - least)
                    if 256 + cc < CODES:
                        offer(bits + cost(places[1 + c]) + more + cost(codes[256 + cc]) + mm, n, frm, frm)
                l = count + 1
        steps = []
        i = len(data)
        while i > base:
            _, count, frm, _ = best[i]
            i -= count
            steps.append((i, count, frm))
        steps.reverse()
        used, far, back = [0] * CODES, [0] * PLACES, 1
        for i, count, frm in steps:
            if frm == 0:
                used[data[i]] += 1
                continue
            used[256 + code(count - least)[0]] += 1
            far[0 if frm == back else 1 + code(frm)[0]] += 1
            back = frm
        codes, places = lengths(used), lengths(far)
    bits = 24 + (CODES + PLACES) * 4
    used, far, back = [0] * CODES, [0] * PLACES, 1
    for i, count, frm in steps:
        if frm == 0:
            bits += codes[data[i]]
            continue
        c, more = code(count - least)
        bits += codes[256 + c] + more
        if frm == back:
            bits += places[0]
        else:
            c, more = code(frm)
            bits += places[1 + c] + more
        back = frm
    bits += 63
    return (bits + 7) // 8
