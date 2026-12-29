// Runs the compiler's WebAssembly build. Like program.mjs, this works in any host with WebAssembly. The
// layout of the input and the result is described in compiler/src/web.rs.

// The compiler module sends keys only; the plain sentences live here to keep the module small.
const MESSAGES = {
  "compiler.err.illegal.char": "this character cannot be used",
  "compiler.err.unclosed.char.lit": "the char literal is not closed",
  "compiler.err.empty.char.lit": "the char literal is empty",
  "compiler.err.illegal.line.end.in.char.lit": "a line end cannot be in a char literal",
  "compiler.err.illegal.char.literal.multiple.surrogates": "this character needs two chars",
  "compiler.err.illegal.esc.char": "unknown escape sequence",
  "compiler.err.unclosed.str.lit": "the string is not closed",
  "compiler.err.unclosed.text.block": "the text block is not closed",
  "compiler.err.illegal.text.block.open": "a text block must start on a new line",
  "compiler.err.unclosed.comment": "the comment is not closed",
  "compiler.err.illegal.underscore": "underscore must be between digits",
  "compiler.err.invalid.hex.number": "hexadecimal needs at least one digit",
  "compiler.err.invalid.binary.number": "binary needs at least one digit",
  "compiler.err.illegal.digit.in.octal.literal": "not an octal digit; a leading 0 is octal",
  "compiler.err.illegal.digit.in.binary.literal": "only 0 and 1 exist in binary",
  "compiler.err.malformed.fp.lit": "this floating-point is incomplete",
  "compiler.err.illegal.unicode.esc": "Unicode escape needs four hex digits",
  "compiler.err.int.number.too.large": "this number is too large",
  "compiler.err.fp.number.too.large": "floating-point number is too large",
  "compiler.err.fp.number.too.small": "floating-point number is too small",
  "compiler.err.expected": "something is missing here",
  "compiler.err.expected2": "something is missing here",
  "compiler.err.expected3": "something is missing here",
  "compiler.err.premature.eof": "file ends too early; a brace may be missing",
  "compiler.err.illegal.start.of.expr": "an expression cannot start here",
  "compiler.err.illegal.start.of.stmt": "a statement cannot start here",
  "compiler.err.illegal.start.of.type": "a type cannot start here",
  "compiler.err.not.stmt": "this is not a statement",
  "compiler.err.class.method.or.field.expected": "class, method or field expected",
  "compiler.err.statement.not.expected": "a statement must be in a method",
  "compiler.err.switch.case.unexpected.statement": "after -> comes an expression or block",
  "compiler.err.dot.class.expected": "a type has no value here",
  "compiler.err.illegal.dot": "there is a dot too many here",
  "compiler.err.else.without.if": "this else has no if",
  "compiler.err.catch.without.try": "this catch has no try",
  "compiler.err.finally.without.try": "this finally has no try",
  "compiler.err.try.without.catch.finally.or.resource.decls": "this try has no catch or finally",
  "compiler.err.orphaned": "this case is not inside a switch",
  "compiler.err.switch.mixing.case.types": "one switch cannot mix -> and :",
  "compiler.err.repeated.modifier": "this modifier is repeated",
  "compiler.err.invalid.meth.decl.ret.type.req": "this method needs a return type",
  "compiler.err.array.dimension.missing": "the array needs a size or initializer",
  "compiler.err.variable.not.allowed": "a variable cannot be declared here",
  "compiler.err.class.not.allowed": "a class cannot be declared here",
  "compiler.err.restricted.type.not.allowed.compound": "var declares only one variable at a time",
  "compiler.err.restricted.type.not.allowed.array": "var cannot be followed by []",
  "compiler.err.restricted.type.not.allowed.here": "this word cannot be a type here",
  "compiler.err.restricted.type.not.allowed": "this word cannot name a type",
  "compiler.err.enum.as.identifier": "enum cannot be used as a name",
  "compiler.err.invalid.yield": "write the class before a method named yield",
  "compiler.err.qahwa.too.deep": "this program is nested too deeply",
  "compiler.err.qahwa.too.large": "this program is too large",
  "compiler.err.implicit.class.should.not.have.package.declaration": "a file without a class cannot have a package",
  "compiler.err.import.requires.canonical": "import this class from the class that declares it",
  "compiler.err.doesnt.exist": "this package does not exist",
  "compiler.err.cant.deref": "this type has no fields or methods",
  "compiler.err.report.access": "this is private to its class",
  "compiler.err.not.def.access.class.intf.cant.access": "this is private to its class",
  "compiler.err.not.def.public.cant.access": "this is only visible in its own package",
  "compiler.err.cant.resolve.location": "this name is not known here",
  "compiler.err.cant.resolve.location.args": "no method has this name",
  "compiler.err.already.defined": "this name is already defined",
  "compiler.err.duplicate.class": "this class is already defined",
  "compiler.err.class.public.should.be.in.file": "a public class needs a file of its name",
  "compiler.err.prob.found.req": "this type does not fit here",
  "compiler.err.operator.cant.be.applied.1": "this operator does not work on these types",
  "compiler.err.operator.cant.be.applied": "this operator cannot be used here",
  "compiler.err.incomparable.types": "these two types cannot be compared",
  "compiler.err.unexpected.type": "a variable is needed here",
  "compiler.err.void.not.allowed.here": "a void method has no result",
  "compiler.err.cant.apply.symbol": "this method does not take these arguments",
  "compiler.err.cant.apply.symbols": "no method accepts these arguments",
  "compiler.err.ref.ambiguous": "more than one method fits equally well",
  "compiler.err.non-static.cant.be.ref": "this belongs to an object, not static code",
  "compiler.err.cant.assign.val.to.var": "a final variable cannot be changed",
  "compiler.err.illegal.forward.ref": "this field is used before declaration",
  "compiler.err.illegal.self.ref": "this field is used in its initializer",
  "compiler.err.cant.infer.local.var.type": "this variable has no known type",
  "compiler.err.missing.meth.body.or.decl.abstract": "this method needs a body or abstract",
  "compiler.err.mod.not.allowed.here": "this modifier is not allowed here",
  "compiler.err.illegal.combination.of.modifiers": "these modifiers exclude each other",
  "compiler.err.implicit.class.does.not.have.main.method": "a file without a class needs main",
  "compiler.err.break.outside.switch.loop": "break is not inside a switch or loop",
  "compiler.err.cont.outside.loop": "continue is not inside a loop",
  "compiler.err.undef.label": "no enclosing statement has label",
  "compiler.err.not.loop.label": "label does not belong to a loop",
  "compiler.err.label.already.in.use": "label already in use",
  "compiler.err.ret.outside.meth": "return is not inside a method",
  "compiler.err.break.outside.switch.expression": "break cannot leave a switch expression",
  "compiler.err.continue.outside.switch.expression": "continue cannot leave a switch",
  "compiler.err.return.outside.switch.expression": "return cannot leave a switch expression",
  "compiler.err.no.switch.expression": "yield is not inside a switch expression",
  "compiler.err.no.switch.expression.qualify": "yield is not in a switch; write the class before yield as a method name",
  "compiler.err.const.expr.req": "a case label must be a constant",
  "compiler.err.duplicate.case.label": "this case is already there",
  "compiler.err.duplicate.default.label": "this switch already has a default",
  "compiler.err.preview.feature.disabled.plural": "this switch type is a preview feature",
  "compiler.err.switch.expression.empty": "a switch expression needs a case",
  "compiler.err.switch.expression.no.result.expressions": "this switch never gives a value",
  "compiler.err.limit.string": "this constant string is too long",
  "compiler.err.limit.string.overflow": "this string does not fit",
  "compiler.err.limit.parameters": "too many parameters",
  "compiler.err.limit.code": "this method is too large",
  "compiler.err.not.exhaustive": "this switch does not cover every value",
  "compiler.err.unreachable.stmt": "this statement can never run",
  "compiler.err.missing.ret.stmt": "this method can end without a value",
  "compiler.err.rule.completes.normally": "this case can end without a value",
  "compiler.err.switch.expression.completes.normally": "this switch can end without a value",
  "compiler.err.initializer.must.be.able.to.complete.normally": "this initializer can never finish",
  "compiler.err.var.might.not.have.been.initialized": "variable might not have a value yet",
  "compiler.err.var.might.already.be.assigned": "this final variable might already be set",
  "compiler.err.var.might.be.assigned.in.loop": "final variable might be assigned twice in loop",
  "compiler.err.final.parameter.may.not.be.assigned": "a final parameter cannot change",
  "compiler.err.illegal.ref.to.restricted.type": "this word cannot name a type here",
  "compiler.err.cant.resolve": "nothing with this name exists here",
  "compiler.err.cant.resolve.args": "no method with this name exists",
  "compiler.err.already.defined.single.import": "another class with this name is already imported",
  "compiler.err.already.defined.this.unit": "this file has its own class with this name",
  "compiler.err.import.module.not.found": "there is no module with this name",
  "compiler.err.package.in.other.module": "this package belongs to Java itself",
  "compiler.err.cyclic.inheritance": "a class cannot extend itself",
  "compiler.err.cant.inherit.from.final": "a final class cannot be extended",
  "compiler.err.intf.expected.here": "an interface is needed here",
  "compiler.err.no.intf.expected.here": "a class is needed here, not an interface",
  "compiler.err.wrong.number.type.args": "wrong number of type arguments",
  "compiler.err.type.doesnt.take.params": "this type takes no type arguments",
  "compiler.err.not.within.bounds": "this type argument does not fit the bound of its parameter",
  "compiler.err.type.var.may.not.be.followed.by.other.bounds": "a type parameter as a bound must stand alone",
  "compiler.err.improperly.formed.type.param.missing": "type arguments are missing here",
  "compiler.err.improperly.formed.type.inner.raw.param": "the class around this one needs its type arguments",
  "compiler.err.cant.select.static.class.from.param.type": "write a static class without the type arguments of its outer class",
  "compiler.err.cant.inherit.diff.arg": "this class inherits an interface with two different type arguments",
  "compiler.err.generic.array.creation": "Java cannot create an array of a generic type",
  "compiler.err.instanceof.reifiable.not.safe": "instanceof cannot check the type arguments",
  "compiler.err.name.clash.same.erasure": "without type arguments these methods have the same parameters",
  "compiler.err.name.clash.same.erasure.no.override": "without type arguments this method has the parameters of an inherited one, but does not replace it",
  "compiler.err.name.clash.same.erasure.no.override.1": "without type arguments two inherited methods have the same parameters as this one",
  "compiler.err.name.clash.same.erasure.no.hide": "without type arguments this method has the parameters of an inherited one, but does not hide it",
  "compiler.err.incompatible.diff.ret.same.type": "two inherited methods have the same parameters here, but different results",
  "compiler.err.concrete.inheritance.conflict": "two inherited methods have the same parameters here",
  "compiler.err.qahwa.too.complex": "these types are too complex",
  "compiler.err.type.found.req": "a class or interface is needed here",
  "compiler.err.repeated.interface": "this interface is named twice",
  "compiler.err.does.not.override.abstract": "this class must write an abstract method it inherits",
  "compiler.err.types.incompatible": "two supertypes have different versions of a method",
  "compiler.err.override.static": "a static method cannot replace an instance method",
  "compiler.err.override.meth": "this method cannot be replaced",
  "compiler.err.override.weaker.access": "a replacement cannot be less visible",
  "compiler.err.override.incompatible.ret": "a replacement must have a fitting result type",
  "compiler.err.default.overrides.object.member": "a default method cannot replace one of Object",
  "compiler.err.method.does.not.override.superclass": "no inherited method has this name and parameters",
  "compiler.err.static.methods.cannot.be.annotated.with.override": "a static method cannot override",
  "compiler.err.annotation.type.not.applicable": "this annotation cannot be used here",
  "compiler.err.abstract.meth.cant.have.body": "an abstract method has no body",
  "compiler.err.intf.meth.cant.have.body": "an interface method with a body needs 'default'",
  "compiler.err.native.meth.cant.have.body": "a native method has no body",
  "compiler.err.initializer.not.allowed": "an interface cannot have an initializer block",
  "compiler.err.abstract.cant.be.instantiated": "an abstract class or interface cannot be created",
  "compiler.err.abstract.cant.be.accessed.directly": "this method is abstract, so it cannot be called",
  "compiler.err.illegal.static.intf.meth.call": "call this static method with the interface's name",
  "compiler.err.call.must.only.appear.in.ctor": "only a constructor can call this(...) or super(...)",
  "compiler.err.redundant.superclass.init": "a constructor can call this(...) or super(...) once",
  "compiler.err.ctor.calls.not.allowed.here": "this call must stand directly in the constructor",
  "compiler.err.recursive.ctor.invocation": "these constructors call each other forever",
  "compiler.err.cant.ref.before.ctor.called": "the object does not exist before super(...)",
  "compiler.err.cant.assign.initialized.before.ctor.called": "this field gets its value after super(...)",
  "compiler.err.return.before.superclass.initialized": "cannot return before super(...)",
  "compiler.err.not.encl.class": "this is not a class around this one",
  "compiler.err.illegal.default.super.call": "another supertype already replaces this method",
  "compiler.err.array.req.but.found": "only an array can be used with [ ]",
  "compiler.err.illegal.initializer.for.type": "only an array can be written as { ... }",
  "compiler.err.foreach.not.applicable.to.type": "for-each needs an array or a collection",
  "compiler.err.string.const.req": "a case needs a constant string",
  "compiler.err.array.and.varargs": "an array and '...' count as the same parameters",
  "compiler.err.varargs.must.be.last": "only the last parameter can have '...'",
  "compiler.err.var.not.initialized.in.default.constructor": "this final field never gets a value",
  "compiler.err.illegal.nonascii.digit": "only the digits 0 to 9 can be used here",
  "compiler.err.cannot.create.array.with.diamond": "an array cannot be created with <>",
  "compiler.err.assert.as.identifier": "assert cannot be used as a name",
  "compiler.err.this.as.identifier": "this cannot be used as a name",
  "compiler.err.unexpected.lambda": "a lambda can only stand where an interface with one method is needed",
  "compiler.err.unexpected.mref": "a method reference can only stand where an interface with one method is needed",
  "compiler.err.invalid.mref": "this method reference does not name a method or constructor that fits",
  "compiler.err.incompatible.thrown.types.in.mref": "this method can throw an exception that the interface does not allow",
  "compiler.err.lambda.body.neither.value.nor.void.compatible": "this lambda gives a value only sometimes",
  "compiler.err.bad.functional.intf.anno.1": "this is not an interface with exactly one abstract method",
  "compiler.err.invalid.lambda.parameter.declaration": "write the types of all parameters of a lambda, or of none",
  "compiler.err.default.label.not.allowed": "default cannot stand here",
  "compiler.err.pattern.expected": "a pattern is needed here",
  "compiler.err.use.of.underscore.not.allowed.non.variable": "_ can only name a local variable, a lambda parameter or an exception that is not used",
  "compiler.err.use.of.underscore.not.allowed": "_ cannot be used as a name here",
  "compiler.err.use.of.underscore.not.allowed.with.brackets": "[ ] cannot follow _",
  "compiler.err.illegal.parenthesized.expression": "a type cannot stand in parentheses here",
  "compiler.err.cant.resolve.location.args.params": "no method with this name takes these type arguments",
  "compiler.err.cant.resolve.args.params": "no method with this name takes these type arguments",
  "compiler.err.already.defined.in.clinit": "this name is already defined in this initializer",
  "compiler.err.already.defined.static.single.import": "another static member with this name is already imported",
  "compiler.err.cant.assign.val.to.this": "this cannot be changed",
  "compiler.err.cant.apply.symbol.noargs": "the type arguments do not fit this method",
  "compiler.err.cant.apply.diamond.1": "the type arguments for <> cannot be found",
  "compiler.err.cant.apply.diamond": "the type arguments for <> cannot be found",
  "compiler.err.bad.initializer": "this cannot start a for loop",
  "compiler.err.illegal.array.creation.both.dimension.and.initialization": "an array has either a size or a list of values",
  "compiler.err.varargs.and.old.array.syntax": "[ ] cannot follow the name of a parameter with '...'",
  "compiler.err.encl.class.required": "this class needs an object of the class around it",
  "compiler.err.illegal.qual.not.icls": "this class is not an inner class",
  "compiler.err.qualified.new.of.static.class": "a static class is created without an object in front",
  "compiler.err.no.encl.instance.of.type.in.scope": "there is no object of the class around this one here",
  "compiler.err.local.cant.be.inst.static": "this local class uses variables that do not exist here",
  "compiler.err.anon.class.impl.intf.no.qual.for.new": "an interface needs no object in front of new",
  "compiler.err.anon.class.impl.intf.no.args": "an interface has no constructor, so it takes no arguments",
  "compiler.err.anon.class.impl.intf.no.typeargs": "an interface has no constructor, so it takes no type arguments",
  "compiler.err.anonymous.diamond.method.does.not.override.superclass": "with <>, every method that is not private must replace an inherited one",
  "compiler.err.cant.ref.non.effectively.final.var": "a lambda or inner class can only use a local variable that never changes",
  "compiler.err.unreported.exception.need.to.catch.or.throw": "this exception must be caught, or declared with throws",
  "compiler.err.unreported.exception.default.constructor": "the constructor above can throw an exception, so this class needs its own",
  "compiler.err.unreported.exception.implicit.close": "close() can throw an exception, which must be caught or declared",
  "compiler.err.except.already.caught": "an earlier catch already takes this exception",
  "compiler.err.except.never.thrown.in.try": "nothing in this try can throw this exception",
  "compiler.err.override.meth.doesnt.throw": "a replacement cannot throw an exception that the inherited method does not declare",
  "compiler.err.generic.throwable": "a generic class cannot be an exception",
  "compiler.err.multicatch.types.must.be.disjoint": "one of these exceptions already includes the other",
  "compiler.err.multicatch.parameter.may.not.be.assigned": "the variable of a catch for several exceptions cannot be changed",
  "compiler.err.try.resource.may.not.be.assigned": "the variable of a resource cannot be changed",
  "compiler.err.try.with.resources.expr.effectively.final.var": "a resource must be a variable that never changes",
  "compiler.err.try.with.resources.expr.needs.var": "a resource must be a declaration or a variable"
};

/**
 * Takes the bytes of the compiler and returns a function that compiles a program. Its argument is a list of
 * files, each with a `name` such as "Main.java" and a `text` (a string or bytes), and options. The option
 * `main` names the class to start, as for the command `java`; without it, the first class with a `main` method
 * starts. The result has one of these:
 * - `module`, the bytes of the program.
 * - `errors`, a list with `file`, `line`, `column`, `key` and `message`. With `unsupported: true`, the program
 *   may be correct, but Qahwa cannot compile it yet.
 * - `cannotStart`: the program is correct, but it has no such class or no `main` method that can run. This is
 *   the text that `java` prints then, before it ends with status 1.
 */
export function load(bytes, imports = {}) {
  const module = new WebAssembly.Module(bytes);
  let exports = new WebAssembly.Instance(module, imports).exports;
  const encoder = new TextEncoder();
  return (files, { main = "" } = {}) => {
    try {
      const pack = (...texts) => {
        const strings = texts.map((text) => (typeof text === "string" ? encoder.encode(text) : text));
        const sizes = new DataView(new ArrayBuffer(4 * strings.length));
        strings.forEach((s, i) => sizes.setUint32(4 * i, s.length, true));
        return [new Uint8Array(sizes.buffer), ...strings];
      };
      const parts = [...pack(main), ...files.flatMap(({ name, text }) => pack(name, text))];
      const size = parts.reduce((sum, part) => sum + part.length, 0);
      const input = exports.alloc(size);
      const memory = new Uint8Array(exports.memory.buffer);
      let at = input;
      for (const part of parts) {
        memory.set(part, at);
        at += part.length;
      }
      const result = exports.compile(input, size);
      const head = new DataView(exports.memory.buffer, result, 8);
      const status = head.getUint32(0, true);
      // A copy, because the next compilation overwrites it.
      const out = new Uint8Array(exports.memory.buffer, result + 8, head.getUint32(4, true)).slice();
      if (status === 0) return { module: out };
      if (status === 3) return { cannotStart: new TextDecoder().decode(out) };
      const errors = new TextDecoder().decode(out).split("\n").slice(0, -1).map((text) => {
        const [file, line, column, key, message] = text.split("\t");
        return { file: files[file]?.name, line: +line, column: +column, key, message: MESSAGES[key] ?? message };
      });
      return { errors, unsupported: status === 2 };
    } catch (error) {
      // A trap leaves the compiler's stack pointer lowered, so the instance cannot be used again.
      exports = new WebAssembly.Instance(module, imports).exports;
      throw error;
    }
  };
}
