mod body;

use std::io::{self, Write};

fn main() -> io::Result<()> {
    let mut bytes = Vec::new();
    let mut fixups = Vec::new();
    body::library_body(&mut bytes, |out, symbol| {
        fixups.extend_from_slice(&[u8::try_from(out.len()).unwrap(), symbol]);
    });
    let mut stdout = io::stdout().lock();
    stdout.write_all(&fixups)?;
    stdout.write_all(&bytes)
}
