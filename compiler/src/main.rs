//! `qahwac compile [--main CLASS] FILE.java... OUT.wasm`, and for tests `qahwac parse|check FILE.java...`, which print one
//! line per file, and `qahwac time FILE.java`, which prints how long each pass takes.
use qahwa::{File, Outcome, Program, compile, compile_with};
use std::process::exit;
use std::time::Instant;

fn read(path: &str) -> Vec<u8> {
    std::fs::read(path).unwrap_or_else(|e| {
        eprintln!("qahwac: {path}: {e}");
        exit(3)
    })
}
/// Prints for each pass its microseconds in the first compilation, and the least in 200 more.
fn time(text: &[u8]) {
    let mut first: Vec<(&str, f64, f64)> = Vec::new();
    for round in 0..201 {
        let mut last = Instant::now();
        let mut i = 0;
        compile(&[File { name: b"Main.java", text }], b"", false, |pass| {
            let took = last.elapsed().as_secs_f64() * 1e6;
            if round == 0 {
                first.push((pass, took, took))
            } else {
                first[i].2 = first[i].2.min(took)
            }
            i += 1;
            last = Instant::now();
        });
    }
    for (pass, cold, warm) in first {
        println!("{pass}\t{cold:.1}\t{warm:.1}")
    }
}
fn main() {
    let args: Vec<String> = std::env::args().skip(1).collect();
    let args: Vec<&str> = args.iter().map(String::as_str).collect();
    let (mode, paths) = match args[..] {
        // With the library from its sources in the folder LIB, to check the stored one.
        ["compile-with", lib, path, out] => {
            let list = String::from_utf8(read(&format!("{lib}/files"))).unwrap_or_default();
            let texts: Vec<Vec<u8>> = list.lines().map(|f| read(&format!("{lib}/{f}"))).collect();
            let main = read(path);
            let name = path.rsplit('/').next().unwrap_or(path);
            let mut files = vec![File {
                name: name.as_bytes(),
                text: &main,
            }];
            files.extend(list.lines().zip(&texts).map(|(name, text)| File { name: name.as_bytes(), text }));
            match compile_with(&files, b"", 1, qahwa::direct(), false, |_| {}) {
                Outcome::Module(m) => std::fs::write(out, m).unwrap_or_else(|_| exit(3)),
                _ => exit(1),
            }
            return;
        }
        ["compile", ref rest @ .., out] if !matches!(rest, [] | ["--main"] | ["--main", _]) => {
            let (main, paths) = match rest {
                ["--main", main, paths @ ..] => (*main, paths),
                _ => ("", rest),
            };
            let texts: Vec<Vec<u8>> = paths.iter().map(|p| read(p)).collect();
            let name = |p: &'_ str| p.rsplit('/').next().unwrap_or(p).to_string();
            let names: Vec<String> = paths.iter().map(|p| name(p)).collect();
            let files: Vec<File> = names.iter().zip(&texts).map(|(name, text)| File { name: name.as_bytes(), text }).collect();
            // The file is only named where it is not clear.
            let place = |file: usize| match files.get(file) {
                Some(_) if files.len() == 1 => String::new(),
                Some(f) => format!("{}:", String::from_utf8_lossy(f.name)),
                None => "library:".to_string(),
            };
            match compile(&files, main.as_bytes(), false, |_| {}) {
                Outcome::Module(m) => {
                    if let Err(e) = std::fs::write(out, m) {
                        eprintln!("qahwac: {out}: {e}");
                        exit(3)
                    }
                    return;
                }
                Outcome::Wrong(errors) => {
                    let keys = qahwa::keys();
                    for d in errors {
                        eprintln!("{}{}:{}: compiler.err.{}", place(d.file), d.line, d.column, d.error.key(keys))
                    }
                    exit(1)
                }
                Outcome::Unsupported(what, file, line, column) => {
                    eprintln!("{}{line}:{column}: not supported yet: {what}", place(file));
                    exit(2)
                }
                // The status for a program that `java` could not start.
                Outcome::CannotStart(text) => {
                    eprint!("{}", String::from_utf8_lossy(&text));
                    exit(4)
                }
            }
        }
        ["types", ref paths @ ..] => {
            for path in paths {
                let name = path.rsplit('/').next().unwrap_or(path).as_bytes();
                print!("== {path}\n{}", qahwa::types(&[File { name, text: &read(path) }]))
            }
            return;
        }
        ["api"] => return print!("{}", qahwa::api()),
        ["time", path] => return time(&read(path)),
        ["parse" | "check", ..] => (args[0], &args[1..]),
        _ => {
            eprintln!("usage: qahwac compile [--main CLASS] FILE.java... OUT.wasm");
            exit(3)
        }
    };
    let mut bad = false;
    for path in paths {
        let text = read(path);
        let files = [File {
            name: path.rsplit('/').next().unwrap_or(path).as_bytes(),
            text: &text,
        }];
        let data = qahwa::direct();
        let errors = if mode == "parse" {
            Program::read(&files, data).diagnostics()
        } else {
            match compile(&files, b"", true, |_| {}) {
                Outcome::Module(_) | Outcome::CannotStart(_) => Vec::new(),
                Outcome::Wrong(e) => e,
                Outcome::Unsupported(what, ..) => {
                    println!("{path} not supported yet: {what}");
                    continue;
                }
            }
        };
        bad |= !errors.is_empty();
        match errors.first() {
            Some(d) => println!("{path} {}:{}: compiler.err.{}", d.line, d.column, d.error.key(data.keys)),
            None => println!("{path} ok"),
        }
    }
    exit(bad as i32);
}
