package java2many

import scala.collection.mutable
import java.nio.file.Files
import java.nio.file.Paths

import java2many.pipeline.TranspilerPipeline

object Main {

  final def main(args: Array[String]): Unit = {
    println("Welcome to Java2Many, a Java to many transpiler (obviously...)")

    val options = parseArgs(mutable.Map(), args.toList)

    validateArgs(options)

    val source = Files.readString(Paths.get(options("file")))
    val target = options("language")
    println(TranspilerPipeline.transpile(source, target))
  }

  private def parseArgs(
      map: mutable.Map[String, String],
      list: List[String]
  ): Map[String, String] = {
    list match {
      case Nil => map.toMap
      case "--file" :: value :: tail =>
        parseArgs(map ++ Map("file" -> value), tail)
      case "--language" :: value :: tail =>
        parseArgs(map ++ Map("language" -> value), tail)
      case value :: Nil =>
        parseArgs(map ++ Map("filename" -> value), list.tail)
      case unknown :: _ =>
        throw new IllegalArgumentException(
          s"Failed to parse arguments. Unknown option $unknown"
        )
    }
  }

  private def validateArgs(value: Map[String, String]): Unit = {
    val usage = "Usage: java2many --file <file> --language <go|rust|dafny>"

    if (!value.contains("file")) {
      throw new IllegalArgumentException(
        s"Failed to parse arguments. The --file option is required.\n$usage"
      )
    }
    if (!value.contains("language")) {
      throw new IllegalArgumentException(
        s"Failed to parse arguments. Missing --language option.\n$usage"
      )
    }
  }

}
