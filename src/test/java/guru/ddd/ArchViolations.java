//: guru.ddd.ArchViolations.java

package guru.ddd;


import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.lang.EvaluationResult;


public final class ArchViolations {

    private ArchViolations() {
    }

    public static Set<String> originsOf(EvaluationResult result) {

        Set<String> origins = new HashSet<>();
        List<String> handled = new ArrayList<>();

        result.handleViolations((Collection<Dependency> dependencies, String message) -> {
            handled.add(message);
            dependencies.forEach(dependency ->
                    origins.add(dependency.getOriginClass().getName()));
        });

        // the typed handler silently skips violations whose objects aren't dependencies
        List<String> unhandled = new ArrayList<>(result.getFailureReport().getDetails());
        handled.forEach(unhandled::remove);
        if (!unhandled.isEmpty()) {
            throw new IllegalArgumentException("Not dependency violations: " + unhandled);
        }

        return Set.copyOf(origins);
    }

}
