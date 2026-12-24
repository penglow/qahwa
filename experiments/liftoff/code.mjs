// Prints the machine code of one benchmark: node --liftoff-only code.mjs <file.wasm> [function index]
import { machineCode } from './lib.mjs';
const [file, index = '0'] = process.argv.slice(2);
for (const c of machineCode(file, index, process.execArgv)) console.log(c.pc.toString(16).padStart(5), c.text);
