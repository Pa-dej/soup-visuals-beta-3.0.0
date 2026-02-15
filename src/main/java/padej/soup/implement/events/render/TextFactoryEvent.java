package padej.soup.implement.events.render;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import padej.soup.api.event.events.Event;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Setter
@Getter
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TextFactoryEvent implements Event {
    String text;

    public void replaceText(String protect, String replaced) {
        if (text == null || text.isEmpty() || protect == null || replaced == null) return;

        if (text.equalsIgnoreCase(protect)) {
            text = replaced;
            return;
        }

        String pattern = "(?i)\\b" + Pattern.quote(protect) + "\\b";
        text = text.replaceAll(pattern, Matcher.quoteReplacement(replaced));

        text = text.replace("⏏" + protect, "⏏" + replaced);
        text = text.replace(protect + "§", replaced + "§");
    }
}
