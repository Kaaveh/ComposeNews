---
trigger: always_on
---

# Free the RAM after Gradle work

Gradle and Kotlin daemons hold gigabytes of RAM after a build. Once a task that ran Gradle is finished, stop the Java processes it left behind before handing back:

- `./gradlew --stop` in the repo. It stops every daemon of this Gradle version, so if another project or Android Studio might be using the same version, say so in your summary.
- Kill any leftover Kotlin compile daemon (`kotlin-daemon` / `kotlin-build-tools` on the command line) that your build started, by PID.
- Check that nothing is left: `ps -axo pid,rss,command | grep -E 'GradleDaemon|kotlin-daemon|kotlin-build-tools'`.
- Never kill Android Studio, never `killall java`, and never kill a process you can't tie to your own work without asking.

"Finished" means the task is done or the user is ending the session. Daemons can stay up between builds inside the same task.
