package java2many.transpilers

import java2many.ir.ProgramIR

trait TargetBackend {
  def name: String
  def emit(prog: ProgramIR): String
}