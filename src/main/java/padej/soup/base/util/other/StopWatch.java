package padej.soup.base.util.other;

import lombok.Getter;

@Getter
public class StopWatch {

    private long startTime;

    public StopWatch() {
        reset();
    }

    public boolean finished(final double delay) {
        return System.currentTimeMillis() - delay >= startTime;
    }

    public void reset() {
        this.startTime = System.currentTimeMillis();
    }

    public int elapsedTime() {
        return Math.toIntExact(System.currentTimeMillis() - this.startTime);
    }

    public StopWatch setMs(long ms) {
        this.startTime = System.currentTimeMillis() - ms;
        return this;
    }
}