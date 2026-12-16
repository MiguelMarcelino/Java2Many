package java2many

import org.scalatest.funsuite.AnyFunSuite

import java2many.ir.*
import java2many.parser.JavaToIR
import java2many.pipeline.TranspilerPipeline

class BaselineSpec extends AnyFunSuite {
  test("constant folding evaluates arithmetic and boolean expressions") {
    val method = MethodIR(
      name = "calculate",
      returnType = "int",
      params = Nil,
      body = List(
        ReturnIR(Some(BinaryIR("+", IntLitIR(2), BinaryIR("*", IntLitIR(3), IntLitIR(4)))))
      ),
      contract = Contract()
    )
    val program = ProgramIR(List(ClassIR("Calculator", List(method))))
    val folded = ConstantFoldingPass.transform(program)

    assert(folded.classes.head.methods.head.body == List(ReturnIR(Some(IntLitIR(14)))))
    val booleanMethod = method.copy(
      body = List(ReturnIR(Some(UnaryIR("!", BoolLitIR(false)))))
    )
    val booleanProgram = ProgramIR(List(ClassIR("Flags", List(booleanMethod))))
    assert(
      ConstantFoldingPass.transform(booleanProgram).classes.head.methods.head.body ==
        List(ReturnIR(Some(BoolLitIR(true))))
    )
  }

  test("constant folding preserves division by zero expressions") {
    val expression = BinaryIR("/", IntLitIR(10), IntLitIR(0))
    val method = MethodIR("divide", "int", Nil, List(ReturnIR(Some(expression))), Contract())

    val transformed = ConstantFoldingPass.transform(
      ProgramIR(List(ClassIR("Calculator", List(method))))
    )

    assert(transformed.classes.head.methods.head.body == List(ReturnIR(Some(expression))))
  }

  test("Java source lowers to the normalized IR") {
    val program = JavaToIR.lower(
      """class Calculator {
        |  int add(int left, int right) {
        |    return left + right;
        |  }
        |}""".stripMargin
    )

    assert(
      program == ProgramIR(
        List(
          ClassIR(
            "Calculator",
            List(
              MethodIR(
                "add",
                "int",
                List(ParamIR("left", "int"), ParamIR("right", "int")),
                List(ReturnIR(Some(BinaryIR("+", VarIR("left"), VarIR("right"))))),
                Contract()
              )
            )
          )
        )
      )
    )
  }

  test("the pipeline emits code for each supported target") {
    val source =
      """class Calculator {
        |  int answer() {
        |    return 2 + 3;
        |  }
        |}""".stripMargin

    val outputs = Map(
      "go" -> ("func (Calculator) Answer() int32", "return 5"),
      "rust" -> ("fn answer() -> i32", "return 5;"),
      "dafny" -> ("method answer() returns (result: int)", "result := 5;")
    )

    outputs.foreach { case (target, (expectedSignature, foldedResult)) =>
      val output = TranspilerPipeline.transpile(source, target)
      assert(output.contains(expectedSignature))
      assert(output.contains(foldedResult))
    }
  }
}
