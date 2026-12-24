Outcomes only. javac's default stack (2 MiB on this machine), heap 512 MiB, stopped after 5 s.
| case | size | outcome |
|---|---:|---|
| `kp1_cycle` | 0 | `compiler.err.prob.found.req` (exit 1; 1 shown) |
| `kp2_expanding` | 0 | StackOverflowError (exit 3) |
| `kp3_exponential_proof` | 8 | accepted (exit 0) |
| `kp3_exponential_proof` | 12 | StackOverflowError (exit 3) |
| `grigore_machine` | 3 | StackOverflowError (exit 3) |
| `tate_fig4_decl2` | 0 | StackOverflowError (exit 3) |
| `tate_fig9_implicit` | 0 | StackOverflowError (exit 3) |
| `tate_fig10_growing_context` | 0 | `compiler.err.prob.found.req` (exit 1; 1 shown) |
| `tree_equatable` | 0 | StackOverflowError (exit 3) |
| `expanding_supertypes` | 20 | `compiler.err.prob.found.req` (exit 1; 1 shown) |
| `expanding_supertypes` | 24 | OutOfMemoryError (exit 3) |
| `recursive_lub` | 0 | `compiler.err.cant.resolve.location.args` (exit 1; 1 shown) |
| `nested_list_of_mixed` | 10 | accepted (exit 0) |
| `nested_list_of_mixed` | 40 | accepted (exit 0) |
| `parens` | 1000 | accepted (exit 0) |
| `parens` | 3000 | accepted (exit 0) |
| `parens` | 10000 | StackOverflowError (exit 3) |
| `blocks` | 1000 | accepted (exit 0) |
| `blocks` | 3000 | StackOverflowError (exit 3) |
| `binary_left` | 3000 | accepted (exit 0) |
| `binary_left` | 10000 | StackOverflowError (exit 3) |
| `string_concat_vars` | 3000 | accepted (exit 0) |
| `method_chain` | 1000 | accepted (exit 0) |
| `method_chain` | 3000 | StackOverflowError (exit 3) |
| `else_if_chain` | 1000 | accepted (exit 0) |
| `else_if_chain` | 3000 | StackOverflowError (exit 3) |
| `generic_type_depth` | 1000 | accepted (exit 0) |
| `generic_type_depth` | 3000 | StackOverflowError (exit 3) |
| `nested_calls_generic` | 100 | accepted (exit 0) |
| `nested_diamond` | 12 | accepted (exit 0) |
| `nested_diamond` | 20 | accepted (exit 0) |
| `nested_lambda_single` | 300 | accepted (exit 0) |
| `nested_lambda_overloads` | 6 | `compiler.err.ref.ambiguous` (exit 1; 5 shown) |
| `nested_lambda_overloads` | 8 | `compiler.err.ref.ambiguous` (exit 1; 5 shown) |
| `nested_lambda_generic` | 8 | `compiler.err.ref.ambiguous` (exit 1; 5 shown) |
| `nested_lambda_generic` | 10 | `compiler.err.ref.ambiguous` (exit 1; 5 shown) |
| `nested_anonymous_diamond` | 7 | accepted (exit 0) |
| `nested_anonymous_diamond` | 9 | accepted (exit 0) |
| `nested_switch_expr` | 20 | accepted (exit 0) |
| `nested_finally` | 10 | accepted (exit 0) |
| `nested_finally` | 14 | `compiler.err.limit.code.too.large.for.try.stmt` (exit 1; 5 shown) |
| `exhaustiveness` | 8 | `compiler.err.pattern.dominated` (exit 1; 3 shown) |
| `exhaustiveness` | 12 | accepted (exit 0) |
| `exhaustiveness` | 16 | `compiler.err.pattern.dominated` (exit 1; 1 shown) |
| `string_literal_length` | 65534 | accepted (exit 0) |
| `string_literal_length` | 65535 | `compiler.err.limit.string` (exit 1; 1 shown) |
| `string_literal_length` | 65536 | `compiler.err.limit.string` (exit 1; 1 shown) |
| `many_params` | 255 | accepted (exit 0) |
| `many_params` | 256 | `compiler.err.limit.parameters` (exit 1; 1 shown) |
| `inheritance_chain` | 1000 | accepted (exit 0) |
| `inheritance_chain` | 3000 | stopped after 5 s |
| `interface_diamonds` | 20 | accepted (exit 0) |
| `cyclic_bounds` | 0 | `compiler.err.cyclic.inheritance` (exit 1; 1 shown) |
| `big_method` | 5000 | accepted (exit 0) |
| `big_method` | 20000 | `compiler.err.limit.code` (exit 1; 1 shown) |
| `random_tokens` | 1000 | `compiler.err.class.method.or.field.expected, compiler.err.expected` (exit 1; 5 shown) |
