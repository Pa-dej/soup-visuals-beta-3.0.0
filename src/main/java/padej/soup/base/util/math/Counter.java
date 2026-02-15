package padej.soup.base.util.math;

import lombok.Getter;

@Getter
public class Counter {
    public long lastMS = System.currentTimeMillis();

    public Counter() {
        this.resetCounter();
    }

    public static Counter create() {
        return new Counter();
    }

    public void resetCounter() {
        lastMS = System.currentTimeMillis();
    }

    public boolean isReached(long time) {
        return System.currentTimeMillis() - lastMS > time;
    }

    public void setTime(long time) {
        lastMS = time;
    }

    public long getTime() {
        return System.currentTimeMillis() - lastMS;
    }
}
