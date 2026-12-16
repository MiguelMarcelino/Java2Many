
package java2many.ir

trait IRPass {
  def transform(prog: ProgramIR): ProgramIR
}

object ConstantFoldingPass extends IRPass {
  override def transform(prog: ProgramIR): ProgramIR =
    prog.copy(classes = prog.classes.map { cls =>
      cls.copy(methods = cls.methods.map { m =>
        m.copy(body = foldStmts(m.body))
      })
    })

  /*
   * foldStmts will traverse the statements list and apply foldExpr to each expression
   * that belongs to a statement. 
   */
  private def foldStmts(stmts: List[StmtIR]): List[StmtIR] = stmts.map {
    case VarDeclIR(name, t, init)   => VarDeclIR(name, t, foldExpr(init))
    case AssignIR(name, v)          => AssignIR(name, foldExpr(v))
    case ReturnIR(v)                => ReturnIR(v.map(foldExpr))
    case IfIR(c, tBranch, eBranch)  => IfIR(foldExpr(c), foldStmts(tBranch), foldStmts(eBranch))
    case WhileIR(c, body)           => WhileIR(foldExpr(c), foldStmts(body))
  }

  /* The idea of foldExpr is to simplify an expression when we are in the presence
    * of compile-time literals. For instance, if we have an expression like 2 + 3, we can
    * fold it into 5.
   */
  private def foldExpr(expr: ExprIR): ExprIR = expr match {
    case UnaryIR("-", IntLitIR(v))          => IntLitIR(-v)
    case UnaryIR("!", BoolLitIR(v))         => BoolLitIR(!v)
    case UnaryIR(op, operand)               => UnaryIR(op, foldExpr(operand))
    case CallIR(fn, args)                   => CallIR(fn, args.map(foldExpr))
    case BinaryIR(op, l, r) =>
      (foldExpr(l), foldExpr(r)) match {
        case (fl @ IntLitIR(a), fr @ IntLitIR(b)) =>
          op match {
            case "+"  => IntLitIR(a + b)
            case "-"  => IntLitIR(a - b)
            case "*"  => IntLitIR(a * b)
            case "/" if b != 0 => IntLitIR(a / b) // Java truncates toward zero
            case "%" if b != 0 => IntLitIR(a % b)
            case "<"  => BoolLitIR(a < b)
            case "<=" => BoolLitIR(a <= b)
            case ">"  => BoolLitIR(a > b)
            case ">=" => BoolLitIR(a >= b)
            case "==" => BoolLitIR(a == b)
            case "!=" => BoolLitIR(a != b)
            case _    => BinaryIR(op, fl, fr)
          }
        case (fl, fr) => BinaryIR(op, fl, fr)
      }
    case other => other
  }
}
