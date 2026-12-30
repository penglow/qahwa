mod count;
mod split;
mod wasm;

use std::fs;

fn fail(msg: &str) -> ! {
    eprintln!("squeeze: {msg}");
    std::process::exit(2);
}

fn read(path: &str) -> Vec<u8> {
    fs::read(path).unwrap_or_else(|e| fail(&format!("cannot read {path}: {e}")))
}

fn write(path: &str, bytes: &[u8]) {
    fs::write(path, bytes).unwrap_or_else(|e| fail(&format!("cannot write {path}: {e}")));
}

fn main() {
    let args: Vec<String> = std::env::args().collect();
    if args.len() < 4 {
        fail("usage: squeeze count IN OUT, or squeeze split IN COUNTS OUT [--limit N | --all] [--report]");
    }
    match args[1].as_str() {
        "count" => {
            if args.len() != 4 {
                fail("usage: squeeze count IN OUT");
            }
            let input = read(&args[2]);
            let output = count::count_bytes(&input);
            write(&args[3], &output);
        }
        "split" => {
            if args.len() < 5 {
                fail("usage: squeeze split IN COUNTS OUT [--limit N | --all] [--report]");
            }
            let input = read(&args[2]);
            let counts = read(&args[3]);
            let out = &args[4];
            let mut opts = split::Options {
                limit: 5.0,
                all: false,
                report: false,
            };
            let mut i = 5;
            while i < args.len() {
                match args[i].as_str() {
                    "--limit" => {
                        if i + 1 >= args.len() {
                            fail("--limit needs a number");
                        }
                        opts.limit = args[i + 1].parse().unwrap_or_else(|_| fail("--limit needs a number"));
                        i += 2;
                    }
                    "--all" => {
                        opts.all = true;
                        i += 1;
                    }
                    "--report" => {
                        opts.report = true;
                        i += 1;
                    }
                    other => fail(&format!("unknown option {other}")),
                }
            }
            let (output, report) = split::split_bytes(&input, &counts, &opts);
            write(out, &output);
            if opts.report {
                report.print();
            }
        }
        other => fail(&format!("unknown command {other}")),
    }
}
