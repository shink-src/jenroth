package org.jenroth.utility.system;

/**
 * @param exitCode                          128 plus the signal number on POSIX if the process was killed by a signal.
 * @param timedOut                          Whether the process was killed for running past its timeout.
 * @param stdOut                            Standard output of the process, decoded as UTF-8.
 * @param stdErr                            Standard error of the process, decoded as UTF-8.
 */
public record ProcessResult(int exitCode, boolean timedOut, String stdOut, String stdErr) {}
