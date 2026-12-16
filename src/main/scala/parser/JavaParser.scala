
package java2many.parser

import com.github.javaparser.StaticJavaParser
import com.github.javaparser.ast.CompilationUnit
import com.github.javaparser.ast.body.{ClassOrInterfaceDeclaration, MethodDeclaration}
import com.github.javaparser.ast.expr.*
import com.github.javaparser.ast.stmt.*
import com.github.javaparser.ast.{`type` as astType}
import java2many.ir.*

import scala.jdk.CollectionConverters.*
import scala.jdk.OptionConverters.*

object JavaToIR {
  private val RequiresRegex = """//\s*@requires\s+(.+)""".r
  private val EnsuresRegex  = """//\s*@ensures\s+(.+)""".r

  def lower(javaSource: String): ProgramIR = {
    val cu: CompilationUnit = StaticJavaParser.parse(javaSource)
    val classes = cu.findAll(classOf[ClassOrInterfaceDeclaration]).asScala.toList.map { cls =>
      val methods = cls.getMethods.asScala.toList.map(lowerMethod)
      ClassIR(cls.getNameAsString, methods)
    }
    ProgramIR(classes)
  }

  private def extractContract(m: MethodDeclaration): Contract = {
    val comments = m.getAllContainedComments.asScala.map(_.getContent.trim).toList
    var reqs = List.empty[String]
    var ens  = List.empty[String]

    for (c <- comments) {
      val line = if (c.startsWith("//")) c else "// " + c
      line match {
        case RequiresRegex(expr) => reqs = reqs :+ expr.trim
        case EnsuresRegex(expr)  => ens  = ens  :+ expr.trim
        case _ => ()
      }
    }
    Contract(reqs, ens)
  }

  private def lowerMethod(m: MethodDeclaration): MethodIR = {
    val params = m.getParameters.asScala.toList.map { p =>
      ParamIR(p.getNameAsString, normalizeType(p.getType))
    }
    val stmts = m.getBody.toScala.toList.flatMap(lowerBlock)
    MethodIR(
      name = m.getNameAsString,
      returnType = normalizeType(m.getType),
      params = params,
      body = stmts,
      contract = extractContract(m)
    )
  }

  private def normalizeType(t: astType.Type): String = t.asString() match {
    case "int" | "Integer"         => "int"
    case "long" | "Long"           => "long"
    case "boolean" | "Boolean"     => "boolean"
    case "double" | "Double"       => "double"
    case "void"                    => "void"
    case other                     => other
  }

  private def lowerBlock(block: BlockStmt): List[StmtIR] =
    block.getStatements.asScala.toList.flatMap(lowerStmt)

  private def lowerVariableDeclaration(v: VariableDeclarationExpr): List[StmtIR] =
    v.getVariables.asScala.toList.map { vd =>
      val initExpr = vd.getInitializer.toScala.map(lowerExpr).getOrElse(IntLitIR(0))
      VarDeclIR(vd.getNameAsString, normalizeType(vd.getType), initExpr)
    }

  private def lowerStmt(s: Statement): List[StmtIR] = s match {
    case e: ExpressionStmt =>
      e.getExpression match {
        case v: VariableDeclarationExpr => lowerVariableDeclaration(v)
        case a: AssignExpr =>
          List(AssignIR(a.getTarget.asNameExpr().getNameAsString, lowerExpr(a.getValue)))
        case _ =>
          throw new UnsupportedOperationException(s"Unsupported expression statement: ${e.getExpression}")
      }
    case r: ReturnStmt =>
      List(ReturnIR(r.getExpression.toScala.map(lowerExpr)))
    case i: IfStmt =>
      val thenStmts = i.getThenStmt match {
        case b: BlockStmt => lowerBlock(b)
        case other        => lowerStmt(other)
      }
      val elseStmts = i.getElseStmt.toScala.toList.flatMap {
        case b: BlockStmt => lowerBlock(b)
        case other        => lowerStmt(other)
      }
      List(IfIR(lowerExpr(i.getCondition), thenStmts, elseStmts))
    case w: WhileStmt =>
      val bodyStmts = w.getBody match {
        case b: BlockStmt => lowerBlock(b)
        case other        => lowerStmt(other)
      }
      List(WhileIR(lowerExpr(w.getCondition), bodyStmts))
    case other =>
      throw new UnsupportedOperationException(s"Unsupported statement: $other")
  }

  private def lowerExpr(e: Expression): ExprIR = e match {
    case i: IntegerLiteralExpr => IntLitIR(i.asInt())
    case b: BooleanLiteralExpr => BoolLitIR(b.getValue)
    case n: NameExpr           => VarIR(n.getNameAsString)
    case u: UnaryExpr =>
      val op = u.getOperator match {
        case UnaryExpr.Operator.MINUS               => "-"
        case UnaryExpr.Operator.LOGICAL_COMPLEMENT  => "!"
        case other => throw new UnsupportedOperationException(s"Unsupported unary op: $other")
      }
      UnaryIR(op, lowerExpr(u.getExpression))
    case bin: BinaryExpr =>
      val op = bin.getOperator match {
        case BinaryExpr.Operator.PLUS            => "+"
        case BinaryExpr.Operator.MINUS           => "-"
        case BinaryExpr.Operator.MULTIPLY        => "*"
        case BinaryExpr.Operator.DIVIDE          => "/"
        case BinaryExpr.Operator.REMAINDER       => "%"
        case BinaryExpr.Operator.EQUALS          => "=="
        case BinaryExpr.Operator.NOT_EQUALS      => "!="
        case BinaryExpr.Operator.LESS            => "<"
        case BinaryExpr.Operator.LESS_EQUALS     => "<="
        case BinaryExpr.Operator.GREATER         => ">"
        case BinaryExpr.Operator.GREATER_EQUALS  => ">="
        case BinaryExpr.Operator.AND             => "&&"
        case BinaryExpr.Operator.OR              => "||"
        case other => throw new UnsupportedOperationException(s"Unsupported binary op: $other")
      }
      BinaryIR(op, lowerExpr(bin.getLeft), lowerExpr(bin.getRight))
    case c: MethodCallExpr =>
      CallIR(c.getNameAsString, c.getArguments.asScala.toList.map(lowerExpr))
    case enc: EnclosedExpr =>
      lowerExpr(enc.getInner)
    case other =>
      throw new UnsupportedOperationException(s"Unsupported expression: $other")
  }
}