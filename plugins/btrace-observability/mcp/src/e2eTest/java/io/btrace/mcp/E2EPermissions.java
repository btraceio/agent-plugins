package io.btrace.mcp;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * The permission policy the sample JVMs start with. The probes export counters with {@code @Export},
 * which since BTrace 3.1.0 comes from the privileged {@code btrace-jvmstat} extension; the agent
 * refuses to deploy such a probe unless the target JVM's policy allows that extension. Before 3.1.0
 * {@code @Export} needed no extension, so the setting changes nothing for the pinned BTrace.
 */
final class E2EPermissions {
  private E2EPermissions() {}

  /** Writes the policy into {@code logDir} and returns the JVM argument that selects it. */
  static String jvmArgument(File logDir) throws IOException {
    logDir.mkdirs();
    File policy = new File(logDir, "e2e-permissions.properties");
    Files.write(policy.toPath(), "allowExtensions=btrace-jvmstat\n".getBytes(StandardCharsets.UTF_8));
    return "-Dbtrace.permissions=" + policy.getAbsolutePath();
  }
}
