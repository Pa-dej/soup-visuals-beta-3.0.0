package padej.soup.api.system.activity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ActivityData {
    private String date;
    private long totalPlayTime;
    private long loginTime;
    private long logoutTime;
    private int sessionsCount;

    public ActivityData(String date) {
        this.date = date;
        this.totalPlayTime = 0;
        this.loginTime = 0;
        this.logoutTime = 0;
        this.sessionsCount = 0;
    }

    public void addSession(long startTime, long endTime) {
        this.totalPlayTime += (endTime - startTime);
        this.sessionsCount++;
        this.logoutTime = endTime;
        if (this.loginTime == 0) {
            this.loginTime = startTime;
        }
    }
}