// 081-Handler.java
// Author: Furkan Yavuz Genç
// Description: One link of the chain. It either decides about a request or
// passes it to the next link.

package approval;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public abstract class Handler {

    // What a single handler thinks about a request.
    protected record Verdict(Decision.Status status, String explanation) {
    }

    private final String name;
    private Handler next;

    protected Handler(String name) {
        this.name = name;
    }

    public String name() {
        return name;
    }

    public Handler next() {
        return next;
    }

    // Connect the handlers in the given order and return the first one.
    public static Handler chain(Handler... handlers) {

        for (int i = 0; i < handlers.length - 1; i++) {
            handlers[i].next = handlers[i + 1];
        }

        return handlers[0];
    }

    public Decision handle(ExpenseRequest request) {
        return handle(request, new ArrayList<>());
    }

    // This method is private: subclasses only decide, they cannot break the chain.
    private Decision handle(ExpenseRequest request, List<String> trail) {

        Optional<Verdict> verdict = examine(request);

        if (verdict.isPresent()) {
            trail.add(name + ": " + verdict.get().status());
            return new Decision(request, verdict.get().status(), name, verdict.get().explanation(),
                    List.copyOf(trail));
        }

        trail.add(name + ": passed on");

        if (next == null) {
            return new Decision(request, Decision.Status.REJECTED, "System",
                    "Nobody in the chain may decide about this request.", List.copyOf(trail));
        }

        return next.handle(request, trail);
    }

    // An empty result means: this handler is not responsible.
    protected abstract Optional<Verdict> examine(ExpenseRequest request);
}
