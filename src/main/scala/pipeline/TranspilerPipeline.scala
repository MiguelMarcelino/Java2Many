package java2many.pipeline

import java2many.ir.{ConstantFoldingPass, IRPass}
import java2many.parser.JavaToIR
import java2many.formatters.{SourceFormatter, SourceFormatters}
import java2many.transpilers.{
  DafnyBackend,
  GoBackend,
  RustBackend,
  TargetBackend
}

/*
 * The TranspilerPipeline is responsible for orchestrating the transpilation process.
 * We start with the Java source code and perform several transformations:
 * 1. Lowering: We start by converting the Java source code into an intermediate representation (IR).
 * This helps create a representation we can use to then convert the source code to several
 * target languages.
 * 2. Optimization: We apply a series of optimization passes to the IR. For now, this only includes
 * constant folding. 
 * 3. Code Generation: We apply one of the target transpilers to convert the optimized IR
 * into the target language.
 * 4. Formatting: We run the target language's formatter on the generated source.
 */
object TranspilerPipeline {
  private val passes: List[IRPass] = List(ConstantFoldingPass)
  private val backends: Map[String, TargetBackend] = Map(
    RustBackend.name  -> RustBackend,
    GoBackend.name    -> GoBackend,
    DafnyBackend.name -> DafnyBackend
  )
  private val formatters: Map[String, SourceFormatter] = Map(
    GoBackend.name    -> SourceFormatters.go,
    RustBackend.name  -> SourceFormatters.rust,
    DafnyBackend.name -> SourceFormatters.dafny
  )

  def transpile(javaSource: String, target: String): String = {
    val backend = backends.getOrElse(
      target,
      throw new IllegalArgumentException(s"Unsupported target '$target'")
    )
    val initialIR = JavaToIR.lower(javaSource)
    val optimizedIR = passes.foldLeft(initialIR)((ir, pass) => pass.transform(ir))
    val generatedSource = backend.emit(optimizedIR)
    formatters(backend.name).format(generatedSource)
  }
}
