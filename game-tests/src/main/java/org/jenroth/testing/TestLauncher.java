package org.jenroth.testing;

import static org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder.request;

import java.io.PrintWriter;
import java.util.List;
import java.util.regex.Pattern;

import org.junit.platform.engine.DiscoverySelector;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.launcher.Launcher;
import org.junit.platform.launcher.LauncherDiscoveryRequest;
import org.junit.platform.launcher.MethodFilter;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;
import org.junit.platform.launcher.TestPlan;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.junit.platform.launcher.listeners.TestExecutionSummary;
import org.jenroth.engine.components.control.EngineControlState;
import org.jenroth.testing.game.GameTest;

/**
 * Runs JUnit tests from the test binaries, on the calling thread.
 */
public final class TestLauncher {
    private TestLauncher() {}

    /**
     * @param selectors                     What to run.
     * @param filter                        Regex that the fully qualified method names must contain, or {@code null}.
     * @return                              Discovery request.
     */
    public static LauncherDiscoveryRequest discoveryRequest(List<? extends DiscoverySelector> selectors,
            String filter) {
        var builder = request().selectors(selectors);
        if (filter != null)
            builder.filters(MethodFilter.includeMethodNamePatterns(".*" + Pattern.compile(filter).pattern() + ".*"));
        return builder.build();
    }

    public static void list(LauncherDiscoveryRequest request) {
        TestPlan plan = LauncherFactory.create().discover(request);
        for (TestIdentifier root : plan.getRoots())
            for (TestIdentifier identifier : plan.getDescendants(root))
                if (identifier.isTest())
                    System.out.println(identifier.getDisplayName());
    }

    /**
     * Runs the tests and prints the summary to the standard output.
     *
     * @return                              Process exit code, zero if all tests passed.
     * @throws EngineControlState.TerminationException If the game was terminated while running the tests.
     */
    public static int run(LauncherDiscoveryRequest request) {
        Launcher launcher = LauncherFactory.create();
        SummaryGeneratingListener summaryListener = new SummaryGeneratingListener();
        Throwable[] termination = {null};
        TestExecutionListener terminationListener = new TestExecutionListener() {
            @Override
            public void executionStarted(TestIdentifier identifier) {
                if (identifier.isTest())
                    System.out.println("[ RUN      ] " + identifier.getDisplayName());
            }

            @Override
            public void executionFinished(TestIdentifier identifier, TestExecutionResult result) {
                if (!identifier.isTest())
                    return;

                Throwable throwable = result.getThrowable().orElse(null);
                if (throwable instanceof EngineControlState.TerminationException) {
                    termination[0] = throwable;
                    GameTest.terminate();
                }

                System.out.println("[ " + result.getStatus() + " ] " + identifier.getDisplayName());
                if (throwable != null)
                    throwable.printStackTrace(System.out);
            }
        };

        launcher.execute(request, summaryListener, terminationListener);

        TestExecutionSummary summary = summaryListener.getSummary();
        summary.printTo(new PrintWriter(System.out, true));

        if (termination[0] != null)
            throw (EngineControlState.TerminationException) termination[0]; // Terminates the control routine.

        return summary.getTotalFailureCount() == 0 && summary.getTestsFoundCount() > 0 ? 0 : 1;
    }
}
