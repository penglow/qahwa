Three fresh processes per row. Wall 3 s, heap 96 MiB, stack 512 KiB, sampled RSS cutoff 256 MiB.
| case | size | source bytes | median s | min s | max sampled RSS MiB | outcomes |
|---|---:|---:|---:|---:|---:|---|
| `kp1_cycle` | 0 | 81 | 0.166 | 0.165 | 72.4 | 3/3 `compiler.err.prob.found.req` (exit 1; 1 shown) |
| `kp2_expanding` | 0 | 96 | 0.189 | 0.167 | 77.9 | 3/3 StackOverflowError (exit 3) |
| `kp3_exponential_proof` | 8 | 380 | 0.268 | 0.266 | 77.3 | 3/3 StackOverflowError (exit 3) |
| `kp3_exponential_proof` | 16 | 657 | 0.223 | 0.207 | 77.1 | 3/3 StackOverflowError (exit 3) |
| `grigore_machine` | 3 | 577 | 0.177 | 0.171 | 77.5 | 3/3 StackOverflowError (exit 3) |
| `grigore_machine` | 30 | 1171 | 0.188 | 0.168 | 77.7 | 3/3 StackOverflowError (exit 3) |
| `nested_lambda_single` | 10 | 206 | 0.207 | 0.207 | 79.2 | 3/3 accepted (exit 0) |
| `nested_lambda_single` | 100 | 1016 | 0.166 | 0.166 | 72.7 | 3/3 StackOverflowError (exit 3) |
| `parens` | 100 | 243 | 0.153 | 0.151 | 72.6 | 3/3 accepted (exit 0) |
| `parens` | 3000 | 6043 | 0.116 | 0.116 | 74.5 | 3/3 StackOverflowError (exit 3) |
| `generic_type_depth` | 100 | 640 | 0.166 | 0.164 | 72.7 | 3/3 accepted (exit 0) |
| `generic_type_depth` | 3000 | 18040 | 0.118 | 0.112 | 71.6 | 3/3 StackOverflowError (exit 3) |
| `expanding_supertypes` | 10 | 434 | 0.169 | 0.167 | 77.7 | 3/3 `compiler.err.prob.found.req` (exit 1; 1 shown) |
| `expanding_supertypes` | 24 | 980 | 1.167 | 1.151 | 175.9 | 3/3 OutOfMemoryError (exit 3) |
| `doubling_constant_string` | 14 | 472 | 0.166 | 0.166 | 72.8 | 3/3 accepted (exit 0) |
| `doubling_constant_string` | 15 | 505 | 0.168 | 0.167 | 72.4 | 3/3 `compiler.err.limit.string` (exit 1; 1 shown) |
| `array_dims` | 255 | 527 | 0.167 | 0.164 | 72.2 | 3/3 accepted (exit 0) |
| `array_dims` | 256 | 529 | 0.152 | 0.151 | 72.7 | 3/3 `compiler.err.limit.dimensions` (exit 1; 1 shown) |
| `many_type_errors` | 50 | 649 | 0.165 | 0.164 | 72.4 | 3/3 `compiler.err.prob.found.req` (exit 1; 5 shown) |
