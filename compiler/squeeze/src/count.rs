//! Puts a 32-bit counter in front of every basic block, in a second memory exported as `counts`.

use crate::wasm::*;

fn resets_want(op: u32) -> bool {
    matches!(op, 0x00 | 0x02 | 0x03 | 0x04 | 0x05 | 0x0b | 0x0c | 0x0d | 0x0e | 0x0f)
}

fn i32_const(v: i32) -> Node {
    Node::Instr(Instr {
        op: 0x41,
        imm: Imm::I32(v),
        tag: 0,
    })
}

fn counter(id: u32, mem: u32) -> Vec<Node> {
    let addr = 4 * id;
    let load = Instr {
        op: 0x28,
        imm: Imm::MemArg {
            align: 2,
            offset: addr,
            mem: Some(mem),
        },
        tag: 0,
    };
    let store = Instr {
        op: 0x36,
        imm: Imm::MemArg {
            align: 2,
            offset: addr,
            mem: Some(mem),
        },
        tag: 0,
    };
    vec![
        i32_const(0),
        i32_const(0),
        Node::Instr(load),
        i32_const(1),
        Node::Instr(Instr {
            op: 0x6a,
            imm: Imm::None,
            tag: 0,
        }),
        Node::Instr(store),
    ]
}

fn instrument_nodes(nodes: Vec<Node>, want: &mut bool, next: &mut u32, mem: u32) -> Vec<Node> {
    let mut out = Vec::with_capacity(nodes.len() + 4);
    for node in nodes {
        match node {
            Node::Instr(instr) => {
                if *want && instr.op != 0x05 && instr.op != 0x0b {
                    out.extend(counter(*next, mem));
                    *next += 1;
                    *want = false;
                }
                let op = instr.op;
                out.push(Node::Instr(instr));
                if resets_want(op) {
                    *want = true;
                }
            }
            Node::Block(mut block) => {
                if *want && block.op != 5 && block.op != 0x0b {
                    out.extend(counter(*next, mem));
                    *next += 1;
                    *want = false;
                }
                if resets_want(block.op as u32) {
                    *want = true;
                }
                block.body = instrument_nodes(block.body, want, next, mem);
                if let Some(else_body) = block.else_body.take() {
                    // The else token itself has no counter and starts a new block.
                    *want = true;
                    block.else_body = Some(instrument_nodes(else_body, want, next, mem));
                }
                // The end token starts a new block after the structured instruction.
                *want = true;
                out.push(Node::Block(block));
            }
        }
    }
    out
}

pub fn instrument(module: &mut Module) -> u32 {
    let mem_index = (module.imported_memories + module.memories_mut().len()) as u32;
    let mut next = 0u32;
    {
        let code = module.code_mut();
        for func in code.iter_mut() {
            let mut want = true;
            let body = std::mem::take(&mut func.body);
            func.body = instrument_nodes(body, &mut want, &mut next, mem_index);
        }
    }
    assert!(next * 4 < 16 * 65536, "too many basic blocks for the counter memory");
    // Second memory: flags 0, 16 pages (1 MB).
    module.memories_mut().push(vec![0x00, 0x10]);
    // Export the second memory as `counts`.
    let mut export = Vec::new();
    write_u32(&mut export, 6);
    export.extend_from_slice(b"counts");
    export.push(0x02);
    write_u32(&mut export, mem_index);
    module.exports_mut().push(export);
    // Export a function that returns the number of blocks.
    let ty = module.intern_type(Vec::new(), vec![vec![0x7f]]);
    let func_index = (module.imported_func_types.len() + module.functions().len()) as u32;
    module.functions_mut().push(ty);
    module.code_mut().push(Func {
        locals: Vec::new(),
        body: vec![i32_const(next as i32)],
    });
    let mut export = Vec::new();
    write_u32(&mut export, 6);
    export.extend_from_slice(b"blocks");
    export.push(0x00);
    write_u32(&mut export, func_index);
    module.exports_mut().push(export);
    next
}

pub fn count_bytes(bytes: &[u8]) -> Vec<u8> {
    let mut module = Module::parse(bytes);
    instrument(&mut module);
    module.encode()
}
