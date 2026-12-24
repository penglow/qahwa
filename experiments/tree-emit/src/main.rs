mod emit;
use std::time::Instant;
fn main() {
    let a: Vec<String> = std::env::args().collect();
    let (dt, dc) = emit::directory(); let mut e = emit::Emitter::new(); let mut o = Vec::with_capacity(1 << 17);
    if a[1] == "check" {
        let want = std::fs::read(&a[2]).unwrap(); let mut t = vec![]; let mut c = vec![]; emit::uleb(&mut t, 82); emit::uleb(&mut c, 82); let mut bad = 0;
        for m in 0..82 { let (x, y) = (t.len(), c.len()); e.method(m, dt[m] as usize, &mut t); emit::copy(dc[m] as usize, &mut c); if t[x..] != c[y..] { bad += 1; println!("method {m} differs:\n {:x?}\n {:x?}", &t[x..], &c[y..]); } }
        println!("decoded 82 methods; {bad} differ; trees = reference: {}; copies = reference: {}; {} bytes", t == want, c == want, want.len()); std::process::exit((t != want || c != want) as i32);
    }
    let tree = a[1] == "tree"; let n: usize = a[2].parse().unwrap(); let mut ts = vec![];
    for _ in 0..201 { o.clear(); let s = Instant::now(); for i in 0..n { let m = i * 37 % 82; if tree { e.method(m, dt[m] as usize, &mut o) } else { emit::copy(dc[m] as usize, &mut o) } } ts.push(s.elapsed().as_nanos() as f64 / 1000.0); std::hint::black_box(&o); }
    let cold = ts[0]; ts.remove(0); ts.sort_by(f64::total_cmp); println!("{} {} {} {} {}", o.len(), cold, ts[0], ts[100], 0);
}
