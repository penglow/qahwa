use qahwa::{File, Program};
use std::process::exit;

fn main() {
    let args: Vec<String> = std::env::args().collect();
    let mut bad = 0;
    for path in &args[2..] {
        let text = std::fs::read(path).unwrap_or_else(|e| {
            eprintln!("qahwac: {path}: {e}");
            exit(3)
        });
        let name = path.rsplit('/').next().unwrap_or(path);
        let files = [File { name, text: &text }];
        let p = Program::read(&files);
        let d = p.diagnostics();
        if args.len() > 3 {
            println!("{path} {}", d.first().map_or("ok".into(), |d| format!("{}:{}: compiler.err.{}", d.line, d.column, d.error.key())));
        } else {
            for d in &d {
                eprintln!("{}:{}: compiler.err.{}", d.line, d.column, d.error.key());
            }
        }
        bad += d.len();
    }
    exit((bad > 0) as i32);
}
