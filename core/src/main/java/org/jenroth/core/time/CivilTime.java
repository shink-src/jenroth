package org.jenroth.core.time;

/**
 * @param year                          Since the Silence.
 * @param month                         In [1,12].
 * @param week                          In [1, 4].
 * @param day                           In [1, 28].
 * @param dayOfWeek                     In [1, 7].
 * @param hour                          In [0, 23].
 * @param hourAmPm                      In [0, 12], note that 12:00 is 12pm.
 * @param isPm                          Whether it's 12:00 or later.
 * @param minute                        In [0, 59].
 * @param second                        In [0, 59].
 */
public record CivilTime(int year, int month, int week, int day, int dayOfWeek, int hour, int hourAmPm, boolean isPm,
                        int minute, int second) {
}
