package padej.soup.api.event.events.callables;

import lombok.Setter;
import padej.soup.api.event.events.Cancellable;
import padej.soup.api.event.events.Event;

public abstract class EventCancellable implements Event, Cancellable {

    @Setter
    private boolean cancelled;

    protected EventCancellable() {
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void cancel() {
        cancelled = true;
    }
}