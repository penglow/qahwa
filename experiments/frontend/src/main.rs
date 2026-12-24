use std::{env, fs, time::Instant};

fn main() {
    let mut args = env::args().skip(1);
    let file = args.next().expect("usage: qfront-bench FILE VARIANT SAMPLES");
    let variant = args.next().unwrap().parse().unwrap();
    let samples: usize = args.next().unwrap().parse().unwrap();
    let mut src = fs::read(file).unwrap();
    let len = src.len();
    src.resize(len + qfront::lex::PAD, 0);
    let start = Instant::now();
    for i in 0..samples + 3 {
        let report = qfront::bench::run(&src, len, variant, || start.elapsed().as_secs_f64() * 1000.0);
        if i >= 3 {
            println!("{report:?}");
        }
    }
}
