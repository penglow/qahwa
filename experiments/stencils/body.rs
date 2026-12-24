pub fn i32_const(out: &mut Vec<u8>, mut value: i32) {
    out.push(0x41);
    loop {
        let byte = (value & 0x7f) as u8;
        value >>= 7;
        if (value == 0 && byte & 0x40 == 0) || (value == -1 && byte & 0x40 != 0) {
            out.push(byte);
            break;
        }
        out.push(byte | 0x80);
    }
}

fn mix(out: &mut Vec<u8>, rounds: std::ops::RangeInclusive<i32>) {
    for round in rounds {
        i32_const(out, 31);
        out.push(0x6c); // i32.mul
        i32_const(out, 101 * round);
        out.push(0x6a); // i32.add
    }
}

pub fn library_body(out: &mut Vec<u8>, mut call_target: impl FnMut(&mut Vec<u8>, u8)) {
    out.extend_from_slice(&[0, 0x20, 0]); // no locals, local.get 0
    mix(out, 1..=6);
    out.push(0x10); // call
    call_target(out, 0);
    mix(out, 7..=12);
    out.push(0x10);
    call_target(out, 1);
    mix(out, 13..=17);
    out.push(0x0b); // end
}
