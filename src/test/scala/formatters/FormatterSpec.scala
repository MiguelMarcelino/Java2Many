package java2many.formatters

import org.scalatest.funsuite.AnyFunSuite

class FormatterSpec extends AnyFunSuite {
  test("Go formatter formats generated source from stdin") {
    val source = "package main\nfunc main(){fmt.Println(\"ok\")}\n"

    assert(
      SourceFormatters.go.format(source) ==
        "package main\n\nfunc main() {\n\tfmt.Println(\"ok\")\n}\n"
    )
  }

  test("Rust formatter formats generated source from stdin") {
    val source = "fn main(){println!(\"ok\");}"
    val formatted = SourceFormatters.rust.format(source)

    assert(formatted != source)
    assert(formatted.contains("fn main() {"))
    assert(formatted.contains("    println!(\"ok\");"))
  }

  test("Dafny formatter prints formatted source read from stdin") {
    val source = "class C{\nmethod M(){\n}\n}\n"
    val formatted = SourceFormatters.dafny.format(source)

    assert(formatted != source)
    assert(formatted.contains("class C"))
    assert(formatted.contains("method M"))
  }
}
