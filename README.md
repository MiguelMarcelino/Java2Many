# Java2Many
Java2Many translates a supported subset of Java source code into several target languages.

# A bit of history
Recently, I had been thinking about building a transpiler that allows me to convert code I have in Java (and maybe Scala) to languages like Go and Rust. Besides just converting code, I wanted to also find a way to verify the code I was translating had identical behavior on both the source and the target language. In other words, I wanted to be able to define something in a formal language, such as Dafny, and be able to prove my conversion was correct.

The initial project was using ASTs from Eclipse. While that would have worked, it was cumbersome to use and I even ran into some bugs back then, which eventually made me stop developing this project alltogether.

Luckily, today we live in a world where it is much easier to develop side-projects like this one. Since AI models have gotten better, this has allowed me to explore this idea further, and I am not trying to see if it's possible to combine formal proofs and code translation.

The idea itself is very simple:
1. Start from Java source code
2. Build an AST from the source code
3. Create an intermediate representation, which will allow us to then use as a baseline when converting the code into other languages
4. Optionally apply some optimizations (removing dead code is one I want to experiment with in the future)
5. Convert the code to the target language using one of the available backends (one backend per target language)
6. Format the code using an official formatter and voila!

What's not so simple is proving the conversion is correct. I faced some issues when exploring this topic on [another project](https://github.com/py2many/py2many) and wanted to give it another try for the conversion of Java to many (C-like) languages. 

As you can imagine, this is an experimental project. So if you want to use it, be my guest. Just don't expect a polished experience, as this was meant to be (and will likely always remain) an experiment.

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
