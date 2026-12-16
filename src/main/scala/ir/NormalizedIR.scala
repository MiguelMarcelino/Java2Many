package java2many.ir

/**
  * A contract represents the preconditions and postconditions of a method. It is used to capture the
  * specifications of a method in a formal way, allowing for reasoning about the correctness of the 
  * method's implementation.
  *
  * @param requires - A list of preconditions that must hold true before the method is executed.
  * @param ensures - A list of postconditions that must hold true after the method has executed.
  */
final case class Contract(
  requires: List[String] = Nil,
  ensures: List[String] = Nil
)

sealed trait ExprIR
final case class IntLitIR(value: Int) extends ExprIR
final case class BoolLitIR(value: Boolean) extends ExprIR
final case class VarIR(name: String) extends ExprIR
final case class UnaryIR(op: String, operand: ExprIR) extends ExprIR
final case class BinaryIR(op: String, left: ExprIR, right: ExprIR) extends ExprIR
final case class CallIR(callee: String, args: List[ExprIR]) extends ExprIR

sealed trait StmtIR
final case class VarDeclIR(name: String, javaType: String, init: ExprIR) extends StmtIR
final case class AssignIR(name: String, value: ExprIR) extends StmtIR
final case class ReturnIR(value: Option[ExprIR]) extends StmtIR
final case class IfIR(cond: ExprIR, thenBranch: List[StmtIR], elseBranch: List[StmtIR]) extends StmtIR
final case class WhileIR(cond: ExprIR, body: List[StmtIR]) extends StmtIR

final case class ParamIR(name: String, javaType: String)
final case class MethodIR(
  name: String,
  returnType: String,
  params: List[ParamIR],
  body: List[StmtIR],
  contract: Contract
)
final case class ClassIR(name: String, methods: List[MethodIR])
final case class ProgramIR(classes: List[ClassIR])
