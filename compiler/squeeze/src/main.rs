mod count;
mod wasm;

use std::fs;

fn fail(msg: &str) -> ! {
    eprintln!("squeeze: {msg}");
    std::process::exit(2);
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
            let input = fs::read(&args[2]).unwrap_or_else(|e| fail(&format!("cannot read {}: {e}", args[2])));
            let output = count::count_bytes(&input);
            fs::write(&args[3], &output).unwrap_or_else(|e| fail(&format!("cannot write {}: {e}", args[3])));
        }
        "split" => fail("split is not implemented yet"),
        other => fail(&format!("unknown command {other}")),
    }
}
