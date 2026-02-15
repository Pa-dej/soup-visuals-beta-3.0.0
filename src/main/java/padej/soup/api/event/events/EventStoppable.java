package padej.soup.api.event.events;

import lombok.Getter;

@Getter
public abstract class EventStoppable implements Event {

    private boolean stopped;

    protected EventStoppable() {
    }

}