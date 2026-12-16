package java2many.formatters

import java.io.{IOException, InputStream}
import java.nio.charset.StandardCharsets
import java.util.concurrent.{Callable, ExecutionException, FutureTask}

trait SourceFormatter {
  def format(source: String): String
}

/**
  * A source formatter that creates a new process to run an external formatter tool.
  * The idea is that each language should have their own formatter, and we should use that
  * instead of relying on manually adding indents to each transpiler backend. 
  *
  * @param name - The name of the formatter, used for error messages.
  * @param command - The command to run the formatter, including any arguments.
  */
private final class ProcessSourceFormatter(name: String, command: Seq[String])
    extends SourceFormatter {
  override def format(source: String): String = {
    val process =
      try new ProcessBuilder(command*).start()
      catch {
        case error: IOException =>
          throw new IllegalStateException(
            s"Could not start the $name formatter '${command.head}'. Ensure it is installed and available on PATH.",
            error
          )
      }

    val stdout = readAsync(process.getInputStream)
    val stderr = readAsync(process.getErrorStream)

    try {
      val stdin = process.getOutputStream
      try stdin.write(source.getBytes(StandardCharsets.UTF_8))
      finally stdin.close()

      val exitCode = process.waitFor()
      val formatted = new String(stdout.get(), StandardCharsets.UTF_8)
      val diagnostics = new String(stderr.get(), StandardCharsets.UTF_8).trim

      if (exitCode != 0) {
        val detail = if (diagnostics.isEmpty) "no diagnostics" else diagnostics
        throw new IllegalStateException(
          s"The $name formatter exited with status $exitCode: $detail"
        )
      }

      formatted
    } catch {
      case error: InterruptedException =>
        process.destroyForcibly()
        Thread.currentThread().interrupt()
        throw new IllegalStateException(s"Interrupted while running the $name formatter", error)
      case error: ExecutionException =>
        process.destroyForcibly()
        throw new IllegalStateException(s"Could not read the $name formatter output", error.getCause)
      case error: IOException =>
        process.destroyForcibly()
        throw new IllegalStateException(s"Failed while running the $name formatter", error)
    }
  }

  private def readAsync(stream: InputStream): FutureTask[Array[Byte]] = {
    val task = new FutureTask[Array[Byte]](new Callable[Array[Byte]] {
      override def call(): Array[Byte] = stream.readAllBytes()
    })
    val thread = new Thread(task, s"java2many-$name-formatter-output")
    thread.setDaemon(true)
    thread.start()
    task
  }
}

object SourceFormatters {
  val go: SourceFormatter = new ProcessSourceFormatter("Go", Seq("gofmt"))
  val rust: SourceFormatter = new ProcessSourceFormatter("Rust", Seq("rustfmt"))
  val dafny: SourceFormatter =
    new ProcessSourceFormatter("Dafny", Seq("dafny", "format", "--stdin", "--print"))
}
