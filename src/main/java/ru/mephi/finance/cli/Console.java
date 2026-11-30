package ru.mephi.finance.cli;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;

public final class Console {
  private final BufferedReader in;
  private final PrintStream out;

  public Console(BufferedReader in, PrintStream out) {
    this.in = in;
    this.out = out;
  }

  public String readLine(String prompt) {
    out.print(prompt);
    out.flush();
    try {
      return in.readLine();
    } catch (IOException e) {
      return null;
    }
  }

  public void println(String text) {
    out.println(text);
  }

  public void println() {
    out.println();
  }
}
