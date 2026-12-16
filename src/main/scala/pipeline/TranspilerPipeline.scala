package java2many.pipeline

import java2many.ir.{ConstantFoldingPass, IRPass}
import java2many.parser.JavaToIR
import java2many.transpilers.{DafnyBackend, GoBackend, RustBackend, TargetBackend}

object TranspilerPipeline {
  private val passes: List[IRPass] = List(ConstantFoldingPass)
  private val backends: Map[String, TargetBackend] = Map(
    RustBackend.name  -> RustBackend,
    GoBackend.name    -> GoBackend,
    DafnyBackend.name -> DafnyBackend
  )

  def transpile(javaSource: String, target: String): String = {
    val backend = backends.getOrElse(
      target,
      throw new IllegalArgumentException(s"Unsupported target '$target'")
    )
    val initialIR = JavaToIR.lower(javaSource)
    val optimizedIR = passes.foldLeft(initialIR)((ir, pass) => pass.transform(ir))
    backend.emit(optimizedIR)
  }
}
