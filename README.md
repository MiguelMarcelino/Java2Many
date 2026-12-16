# Java2Many
Java2Many translates a supported subset of Java source code into several target languages.

## Supported Languages
- Go
- Rust
- Dafny

## Requirements
- Java 17
- Scala 3
- Go (for `gofmt`)
- Rust (including `rustfmt`)
- Dafny 4.11.0 and its .NET runtime

## Running

Pass one Java file and a target language to the CLI:

```text
sbt "run --file path/to/Input.java --language go"
```

The generated source is written to standard output. The supported `--language` values are `go`, `rust`, and `dafny`.
The corresponding formatter (`gofmt`, `rustfmt`, or `dafny format`) runs after code generation. Its executable must be available on `PATH`; formatter startup or formatting errors are reported and stop transpilation.

## Transpiler pipeline

The CLI delegates to `TranspilerPipeline`, which runs these stages:

1. `JavaToIR` parses Java with JavaParser and lowers classes, methods, statements, expressions, and contracts into the normalized representation in `java2many.ir`.
2. The pipeline applies its configured IR passes, currently constant folding.
3. A target backend emits source code from the optimized IR. Backends implement `TargetBackend` and are selected by their language name.
4. The pipeline formats the generated source with the target language's formatter.

The implementation is organized by responsibility under `src/main/scala`: `parser` lowers Java into IR, `ir` defines and transforms the shared representation, `pipeline` coordinates parsing/optimization/emission, and `transpilers` contains target backends.

This is not a complete Java compiler. The parser currently supports a limited set of class members, primitive types, variable declarations, assignments, returns, `if`/`while`, and expressions. Unsupported Java constructs or targets are reported as errors.

## Contributing
We welcome contributions from the community! Please read our [CONTRIBUTING.md](CONTRIBUTING.md) file for guidelines on how to contribute to this project.
