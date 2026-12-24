use qahwa::{Checker, File, Program};
use std::process::exit;

fn main() {
    let args: Vec<String> = std::env::args().collect();
    let mode = args[1].as_str();
    let paths = if mode == "compile" { &args[2..3] } else { &args[2..] };
    let mut bad = 0;
    for path in paths {
        let text = std::fs::read(path).unwrap_or_else(|e| {
            eprintln!("qahwac: {path}: {e}");
            exit(3)
        });
        let name = path.rsplit('/').next().unwrap_or(path);
        let files = [
            File { name, text: &text },
            File {
                name: "PrintStream.java",
                text: include_bytes!("../../lib/PrintStream.java"),
            },
        ];
        let mut p = Program::read(&files);
        let mut todo = None;
        if mode != "parse" && p.errors.is_empty() {
            todo = Checker::new(&mut p, 1).unsupported;
        }
        let d = p.diagnostics();
        if mode == "compile" {
            if let Some((what, at)) = todo {
                let (_, line, column) = p.locate(at);
                eprintln!("{line}:{column}: not supported yet: {what}");
                exit(2);
            }
            for d in &d {
                eprintln!("{}:{}: compiler.err.{}", d.line, d.column, d.error.key());
            }
        } else {
            let text = match (todo, d.first()) {
                (Some((what, _)), _) => format!("not supported yet: {what}"),
                (_, Some(d)) => format!("{}:{}: compiler.err.{}", d.line, d.column, d.error.key()),
                _ => "ok".into(),
            };
            println!("{path} {text}");
        }
        bad += d.len();
    }
    exit((bad > 0) as i32);
}
